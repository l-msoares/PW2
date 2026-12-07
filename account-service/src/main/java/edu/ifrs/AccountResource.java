package edu.ifrs;

import edu.ifrs.client.IProductCatalog;
import edu.ifrs.model.*;
import io.quarkus.logging.Log;
import io.smallrye.jwt.build.Jwt;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

@Path("/pedidos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountResource {

    @Inject
    @RestClient
    IProductCatalog catalogService;

    @Inject
    IntegracaoService integracao;

    @Inject
    JsonWebToken token;

    @Inject
    UsuarioResource usuarios;

    @Inject
    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    @POST
    @RolesAllowed({"ADMIN", "CLIENTE"})
    @Transactional
    public Response criar(PedidoRequest request) {
        Log.info("Registrando um pedido");
        Usuario usuario = usuarios.buscarPorEmail(token.getName());
        if (usuario == null) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        if (request == null || request.itens() == null || request.itens().isEmpty()
                || request.metodo() == null || request.metodo().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        for (ItemRequest item : request.itens()) {
            if (item.produtoId() == null || item.quantidade() <= 0) {
                return Response.status(Response.Status.BAD_REQUEST).build();
            }
        }

        List<ItemPedido> itens = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        try {
            for (ItemRequest item : request.itens()) {
                Produto produto = integracao.consultarProduto(item.produtoId());
                catalogService.ajustarEstoque(tokenDoServico(), item.produtoId(),
                        new AjusteEstoqueRequest(-item.quantidade()));
                ItemPedido itemPedido = new ItemPedido();
                itemPedido.setProdutoId(item.produtoId());
                itemPedido.setQuantidade(item.quantidade());
                itemPedido.setPrecoUnitario(produto.preco());
                itens.add(itemPedido);
                total = total.add(produto.preco().multiply(BigDecimal.valueOf(item.quantidade())));
            }
        } catch (WebApplicationException e) {
            devolverEstoque(itens);
            return Response.status(e.getResponse().getStatus()).build();
        } catch (RuntimeException e) {
            Log.error("Falha ao acessar o catalog-service", e);
            devolverEstoque(itens);
            return Response.status(Response.Status.SERVICE_UNAVAILABLE).build();
        }

        Pedido pedido = new Pedido();
        pedido.setUsuarioId(usuario.id);
        pedido.setStatus("PENDENTE");
        pedido.setDataCriacao(LocalDate.now());
        pedido.setItens(itens);
        pedido.persist();
        for (ItemPedido item : itens) {
            item.setPedidoId(pedido.id);
        }

        Pagamento pagamento = integracao.pagar(pedido.id, total.toString(), request.metodo());
        String status = "PAGO";
        if (!"APROVADO".equals(pagamento.status())) {
            status = "PAGAMENTO_RECUSADO";
            if ("INDISPONIVEL".equals(pagamento.status())) {
                status = "PAGAMENTO_INDISPONIVEL";
            }
            devolverEstoque(itens);
        }
        pedido.setStatus(status);
        return Response.status(Response.Status.CREATED).entity(pedido).build();
    }

    @GET
    @RolesAllowed({"ADMIN", "CLIENTE"})
    @Transactional
    public List<Pedido> listar() {
        Usuario usuario = usuarios.buscarPorEmail(token.getName());
        List<Pedido> todos = Pedido.listAll();
        List<Pedido> visiveis = new ArrayList<>();
        for (Pedido pedido : todos) {
            if (podeVer(usuario, pedido)) {
                visiveis.add(pedido);
            }
        }
        return visiveis;
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"ADMIN", "CLIENTE"})
    @Transactional
    public Response buscarPorId(@PathParam("id") Long id) {
        Usuario usuario = usuarios.buscarPorEmail(token.getName());
        Pedido pedido = Pedido.findById(id);
        if (pedido == null || !podeVer(usuario, pedido)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(pedido).build();
    }

    private boolean podeVer(Usuario usuario, Pedido pedido) {
        if (token.getGroups().contains("ADMIN")) {
            return true;
        }
        return usuario != null && usuario.id.equals(pedido.getUsuarioId());
    }

    private void devolverEstoque(List<ItemPedido> itens) {
        for (ItemPedido item : itens) {
            try {
                catalogService.ajustarEstoque(tokenDoServico(), item.getProdutoId(),
                        new AjusteEstoqueRequest(item.getQuantidade()));
            } catch (RuntimeException e) {
                Log.error("Estoque nao devolvido do produto " + item.getProdutoId(), e);
            }
        }
    }

    private String tokenDoServico() {
        return "Bearer " + Jwt.issuer(issuer)
                .upn("account-service")
                .groups(new HashSet<>(Arrays.asList("ADMIN")))
                .sign();
    }
}
