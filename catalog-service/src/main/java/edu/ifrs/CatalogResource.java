package edu.ifrs;

import edu.ifrs.model.AjusteEstoqueRequest;
import edu.ifrs.model.Produto;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.logging.Log;
import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

@Path("/produtos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Transactional
public class CatalogResource {

    @Inject
    MeterRegistry registry;

    @POST
    @RolesAllowed("ADMIN")
    public Response criar(Produto produto) {
        if (invalido(produto)) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        produto.id = null;
        produto.persist();
        return Response.status(Response.Status.CREATED).entity(produto).build();
    }

    @GET
    public List<Produto> listar() {
        registry.counter("produtos.consultas.total", "tipo", "geral").increment();
        Log.info("Listando produtos");
        return Produto.listAll();
    }

    @GET
    @Path("/{id}")
    public Response buscarPorId(@PathParam("id") Long id) {
        Produto produto = Produto.findById(id);
        if (produto == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(produto).build();
    }

    @GET
    @Path("/busca")
    @Counted(value = "produtos.buscas.execucoes", description = "Total de buscas por nome")
    public List<Produto> buscarPorNome(@QueryParam("nome") String nome) {
        List<Produto> todos = Produto.listAll();
        List<Produto> encontrados = new ArrayList<>();
        for (Produto produto : todos) {
            if (nome == null || produto.getTitulo().toLowerCase().contains(nome.toLowerCase())) {
                encontrados.add(produto);
            }
        }
        return encontrados;
    }

    @PATCH
    @Path("/{id}/estoque")
    @RolesAllowed("ADMIN")
    public Response ajustarEstoque(@PathParam("id") Long id, AjusteEstoqueRequest request) {
        Log.info("Ajustando estoque do produto " + id);
        if (request == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        Produto produto = Produto.findById(id);
        if (produto == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        int novoEstoque = produto.getQuantidadeEstoque() + request.quantidade();
        if (novoEstoque < 0) {
            return Response.status(Response.Status.CONFLICT).build();
        }
        produto.setQuantidadeEstoque(novoEstoque);
        return Response.ok(produto).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response editar(@PathParam("id") Long id, Produto dados) {
        if (invalido(dados)) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        Produto produto = Produto.findById(id);
        if (produto == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        produto.setTitulo(dados.getTitulo());
        produto.setArtista(dados.getArtista());
        produto.setAno(dados.getAno());
        produto.setPreco(dados.getPreco());
        return Response.ok(produto).build();
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response remover(@PathParam("id") Long id) {
        if (!Produto.deleteById(id)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.noContent().build();
    }

    private boolean invalido(Produto produto) {
        return produto == null
                || produto.getTitulo() == null || produto.getTitulo().isBlank()
                || produto.getArtista() == null || produto.getArtista().isBlank()
                || produto.getPreco() == null || produto.getPreco().signum() <= 0
                || produto.getQuantidadeEstoque() < 0;
    }
}
