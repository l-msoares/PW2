package edu.ifrs.client;

import edu.ifrs.model.Pagamento;
import io.quarkus.oidc.token.propagation.common.AccessToken;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(baseUri = "http://localhost:9082")
@AccessToken
public interface IPayment {
    @POST
    @Path("/pagamentos")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.APPLICATION_JSON)
    Pagamento processar(
            @FormParam("pedidoId") Long pedidoId,
            @FormParam("valor") String valor,
            @FormParam("metodo") String metodo);

}


