package com.github.thomasandre84.api;

import com.github.thomasandre84.dto.UserDto;
import io.quarkus.security.Authenticated;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.vertx.http.runtime.security.FormAuthenticationMechanism;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Login erfolgt über die Form-Authentifizierung von Quarkus:
 * {@code POST /j_security_check} mit {@code j_username} und {@code j_password}
 * (application/x-www-form-urlencoded). Danach hält ein HttpOnly-Cookie die Sitzung.
 */
@Path(AuthResource.BASE_URL)
@Produces(MediaType.APPLICATION_JSON)
@Authenticated
public class AuthResource {
    static final String BASE_URL = "/auth";

    private final SecurityIdentity securityIdentity;

    @Inject
    public AuthResource(SecurityIdentity securityIdentity) {
        this.securityIdentity = securityIdentity;
    }

    @GET
    @Path("/me")
    public UserDto me() {
        return new UserDto(securityIdentity.getPrincipal().getName());
    }

    @POST
    @Path("/logout")
    public Response logout() {
        FormAuthenticationMechanism.logout(securityIdentity);
        return Response.noContent().build();
    }
}
