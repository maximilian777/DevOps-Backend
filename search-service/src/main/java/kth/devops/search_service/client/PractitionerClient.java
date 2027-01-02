package kth.devops.search_service.client;

import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/api/doctors")
@RegisterRestClient(configKey = "practitioner-api")
@Produces(MediaType.APPLICATION_JSON)
public interface PractitionerClient {

    @GET
    @Path("/search")
    Uni<String> searchDoctors(
            @QueryParam("name") String name,
            @QueryParam("role") String role,
            @HeaderParam("Authorization") String authorization
    );

    @GET
    @Path("/messaging-recipient/{role}/{profileId}")
    Uni<String> getMessagingRecipient(
            @PathParam("role") String role,
            @PathParam("profileId") Long profileId,
            @HeaderParam("Authorization") String authorization
    );
}
