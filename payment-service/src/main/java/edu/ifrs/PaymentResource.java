package edu.ifrs;

import edu.ifrs.model.Pagamento;
import io.quarkus.logging.Log;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Path("/pagamentos")
@Produces(MediaType.APPLICATION_JSON)
@Transactional
public class PaymentResource {

    @Inject
    @ConfigProperty(name = "app.pagamento.limite")
    BigDecimal limite;

    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @RolesAllowed({"ADMIN", "CLIENTE"})
    public Response processar(
            @FormParam("pedidoId") Long pedidoId,
            @FormParam("valor") String valor,
            @FormParam("metodo") String metodo) {
        Log.info("Processando pagamento do pedido " + pedidoId);
        if (valor == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        BigDecimal total;
        try {
            total = new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        String status = total.compareTo(limite) <= 0 ? "APROVADO" : "RECUSADO";

        Pagamento pagamento = new Pagamento();
        pagamento.setPedidoId(pedidoId);
        pagamento.setValor(total);
        pagamento.setMetodo(metodo);
        pagamento.setStatus(status);
        pagamento.setDataProcessamento(LocalDateTime.now());
        pagamento.persist();
        return Response.status(Response.Status.CREATED).entity(pagamento).build();
    }

    @GET
    @Path("/{id}")
    public Response buscarPorId(@PathParam("id") Long id) {
        Pagamento pagamento = Pagamento.findById(id);
        if (pagamento == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(pagamento).build();
    }

    @GET
    @Path("/pedidos/{pedidoId}")
    public Response buscarPorPedido(@PathParam("pedidoId") Long pedidoId) {
        List<Pagamento> todos = Pagamento.listAll();
        for (Pagamento pagamento : todos) {
            if (pedidoId.equals(pagamento.getPedidoId())) {
                return Response.ok(pagamento).build();
            }
        }
        return Response.status(Response.Status.NOT_FOUND).build();
    }
}