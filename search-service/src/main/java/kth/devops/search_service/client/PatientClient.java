package kth.devops.search_service.client;

import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/api/patients")
@RegisterRestClient(configKey = "patient-api")
@Produces(MediaType.APPLICATION_JSON)
public interface PatientClient {

    @GET
    @Path("/search")
    Uni<String> searchPatients(
            @QueryParam("name") String name,
            @QueryParam("gender") String gender,
            @QueryParam("birthDate") String birthDate,
            @HeaderParam("Authorization") String authorization
    );

    @GET
    Uni<String> getPatients(@HeaderParam("Authorization") String authorization);

    @GET
    @Path("/{id}/conditions")
    Uni<String> getConditions(@PathParam("id") Long patientId, @HeaderParam("Authorization") String authorization);

    @GET
    @Path("/{id}/encounters")
    Uni<String> getEncounters(@PathParam("id") Long patientId, @HeaderParam("Authorization") String authorization);
}
