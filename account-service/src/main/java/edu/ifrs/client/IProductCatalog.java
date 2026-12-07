package edu.ifrs.client;

import edu.ifrs.model.AjusteEstoqueRequest;
import edu.ifrs.model.Produto;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(baseUri = "http://localhost:9080/produtos")
public interface IProductCatalog {
    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    Produto buscarPorId(@PathParam("id") Long id);

    @PATCH
    @Path("/{id}/estoque")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    Produto ajustarEstoque(@HeaderParam("Authorization") String authorization,
            @PathParam("id") Long id, AjusteEstoqueRequest request);
}
