package edu.ifrs;

import edu.ifrs.model.Usuario;
import edu.ifrs.model.UsuarioRequest;
import edu.ifrs.model.UsuarioResponse;
import io.quarkus.runtime.StartupEvent;
import io.smallrye.jwt.build.Jwt;
import jakarta.annotation.security.PermitAll;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.Claims;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;

@ApplicationScoped
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Transactional
public class UsuarioResource {
    @Inject
    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    void criarAdmin(@Observes StartupEvent event) {
        if (buscarPorEmail("admin@vinil.com") == null) {
            salvar("Admin", "admin@vinil.com", "admin123", "ADMIN");
        }
    }

    @POST
    @Path("/auth/login")
    @PermitAll
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_PLAIN)
    public Response login(@FormParam("email") String email, @FormParam("senha") String senha) {
        Usuario usuario = buscarPorEmail(email);
        if (usuario == null || senha == null || !usuario.getSenhaHash().equals(gerarHash(senha))) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        String token = Jwt.issuer(issuer)
                .upn(usuario.getEmail())
                .groups(new HashSet<>(Arrays.asList(usuario.getRole())))
                .claim(Claims.full_name, usuario.getNome())
                .sign();
        return Response.ok(token).build();
    }

    @POST
    @Path("/usuarios")
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    public Response cadastrar(UsuarioRequest request) {
        if (request.nome() == null || request.email() == null || request.senha() == null) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        if (buscarPorEmail(request.email()) != null) {
            return Response.status(Response.Status.CONFLICT).build();
        }
        Usuario usuario = salvar(request.nome(), request.email(), request.senha(), "CLIENTE");
        return Response.status(Response.Status.CREATED).entity(paraResposta(usuario)).build();
    }

    @GET
    @Path("/usuarios")
    @RolesAllowed("ADMIN")
    public List<UsuarioResponse> listar() {
        List<UsuarioResponse> resposta = new ArrayList<>();
        List<Usuario> todos = Usuario.listAll();
        for (Usuario usuario : todos) {
            resposta.add(paraResposta(usuario));
        }
        return resposta;
    }

    private Usuario salvar(String nome, String email, String senha, String role) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenhaHash(gerarHash(senha));
        usuario.setRole(role);
        usuario.persist();
        return usuario;
    }

    public Usuario buscarPorEmail(String email) {
        List<Usuario> todos = Usuario.listAll();
        for (Usuario usuario : todos) {
            if (usuario.getEmail().equals(email)) {
                return usuario;
            }
        }
        return null;
    }

    private UsuarioResponse paraResposta(Usuario usuario) {
        return new UsuarioResponse(usuario.id, usuario.getNome(), usuario.getEmail(), usuario.getRole());
    }

    private String gerarHash(String senha) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(senha.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
