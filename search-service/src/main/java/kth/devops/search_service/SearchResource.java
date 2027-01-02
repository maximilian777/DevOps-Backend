
package kth.devops.search_service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import io.smallrye.mutiny.Uni;
import kth.devops.search_service.client.PatientClient;
import kth.devops.search_service.client.PractitionerClient;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.ArrayList;
import java.util.List;

@Path("/api/search")
@Produces(MediaType.APPLICATION_JSON)
public class SearchResource {

    @Inject
    @RestClient
    PatientClient patientClient;

    @Inject
    @RestClient
    PractitionerClient practitionerClient;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private record PatientEncounters(JsonNode patient, JsonNode encounters) {}

    @GET
    @Path("/patients")
    public Uni<String> searchPatients(@QueryParam("name") String name, @QueryParam("gender") String gender, @QueryParam("birthDate") String birthDate, @HeaderParam("Authorization") String authorization) {
        return patientClient.searchPatients(name, gender, birthDate, authorization);
    }

    @GET
    @Path("/doctors")
    public Uni<String> searchDoctors(@QueryParam("name") String name, @HeaderParam("Authorization") String authorization) {
        return practitionerClient.searchDoctors(name, "DOCTOR", authorization);
    }

    @GET
    @Path("/doctors/{doctorId}/patients")
    public Uni<String> getDoctorPatients(@PathParam("doctorId") Long doctorId, @HeaderParam("Authorization") String authorization) {
        return practitionerClient.getMessagingRecipient("DOCTOR", doctorId, authorization)
                .map(this::parseJson)
                .onItem().transformToUni(recipient -> {
                    long userId = getUserId(recipient);

                    return getPatientEncounters(authorization).map(patientEncounters -> {
                        ArrayNode matchingPatients = objectMapper.createArrayNode();

                        for (PatientEncounters patientEncounter : patientEncounters) {
                            if (hasEncounterCreatedBy(patientEncounter.encounters(), userId)) {
                                matchingPatients.add(patientEncounter.patient());
                            }
                        }

                        return toJson(matchingPatients);
                    });
                });
    }

    @GET
    @Path("/doctors/{doctorId}/encounters")
    public Uni<String> getDoctorEncountersByDate(@PathParam("doctorId") Long doctorId, @QueryParam("date") String date, @HeaderParam("Authorization") String authorization) {
        if (date == null || date.isBlank()) {
            return Uni.createFrom().item("[]");
        }

        String requestedDate = date.trim();

        return practitionerClient.getMessagingRecipient("DOCTOR", doctorId, authorization)
                .map(this::parseJson)
                .onItem().transformToUni(recipient -> {
                    long userId = getUserId(recipient);

                    return getPatientEncounters(authorization).map(patientEncounters -> {
                        ArrayNode matchingEncounters = objectMapper.createArrayNode();

                        for (PatientEncounters patientEncounter : patientEncounters) {
                            JsonNode encounters = patientEncounter.encounters();

                            if (encounters.isArray()) {
                                for (JsonNode encounter : encounters) {
                                    if (isCreatedBy(encounter, userId) && hasDate(encounter, requestedDate)) {
                                        matchingEncounters.add(encounter);
                                    }
                                }
                            }
                        }

                        return toJson(matchingEncounters);
                    });
                });
    }

    @GET
    @Path("/encounters")
    public Uni<String> searchEncountersByDate(@QueryParam("date") String date, @HeaderParam("Authorization") String authorization) {
        if (date == null || date.isBlank()) {
            return Uni.createFrom().item("[]");
        }

        String requestedDate = date.trim();

        return getPatientEncounters(authorization).map(patientEncounters -> {
            ArrayNode matchingEncounters = objectMapper.createArrayNode();

            for (PatientEncounters patientEncounter : patientEncounters) {
                JsonNode encounters = patientEncounter.encounters();

                if (encounters.isArray()) {
                    for (JsonNode encounter : encounters) {
                        if (hasDate(encounter, requestedDate)) {
                            matchingEncounters.add(encounter);
                        }
                    }
                }
            }

            return toJson(matchingEncounters);
        });
    }

    @GET
    @Path("/patients/by-condition")
    public Uni<String> searchPatientsByCondition(@QueryParam("condition") String condition, @HeaderParam("Authorization") String authorization) {
        if (condition == null || condition.isBlank()) {
            return Uni.createFrom().item("[]");
        }

        String requestedCondition = condition.trim();

        return patientClient.getPatients(authorization)
                .map(this::parseJson)
                .onItem().transformToUni(patients -> {
                    List<JsonNode> patientList = new ArrayList<>();
                    List<Uni<JsonNode>> conditionRequests = new ArrayList<>();

                    for (JsonNode patient : patients) {
                        JsonNode id = patient.get("id");

                        if (id != null && !id.isNull()) {
                            patientList.add(patient);
                            conditionRequests.add(patientClient.getConditions(id.asLong(), authorization).map(this::parseJson));
                        }
                    }

                    if (conditionRequests.isEmpty()) {
                        return Uni.createFrom().item("[]");
                    }

                    return Uni.combine().all().unis(conditionRequests).with(results -> {
                        ArrayNode matchingPatients = objectMapper.createArrayNode();

                        for (int i = 0; i < results.size(); i++) {
                            JsonNode conditions = (JsonNode) results.get(i);

                            if (hasCondition(conditions, requestedCondition)) {
                                matchingPatients.add(patientList.get(i));
                            }
                        }

                        return toJson(matchingPatients);
                    });
                });
    }

    private Uni<List<PatientEncounters>> getPatientEncounters(String authorization) {
        return patientClient.getPatients(authorization)
                .map(this::parseJson)
                .onItem().transformToUni(patients -> {
                    List<JsonNode> patientList = new ArrayList<>();
                    List<Uni<JsonNode>> encounterRequests = new ArrayList<>();

                    for (JsonNode patient : patients) {
                        JsonNode id = patient.get("id");

                        if (id != null && !id.isNull()) {
                            patientList.add(patient);
                            encounterRequests.add(patientClient.getEncounters(id.asLong(), authorization).map(this::parseJson));
                        }
                    }

                    if (encounterRequests.isEmpty()) {
                        return Uni.createFrom().item(new ArrayList<PatientEncounters>());
                    }

                    return Uni.combine().all().unis(encounterRequests).with(results -> {
                        List<PatientEncounters> patientEncounters = new ArrayList<>();

                        for (int i = 0; i < results.size(); i++) {
                            patientEncounters.add(new PatientEncounters(patientList.get(i), (JsonNode) results.get(i)));
                        }

                        return patientEncounters;
                    });
                });
    }

    private boolean hasEncounterCreatedBy(JsonNode encounters, long userId) {
        if (!encounters.isArray()) {
            return false;
        }

        for (JsonNode encounter : encounters) {
            if (isCreatedBy(encounter, userId)) {
                return true;
            }
        }

        return false;
    }

    private boolean isCreatedBy(JsonNode encounter, long userId) {
        JsonNode createdByUserId = encounter.get("createdByUserId");
        return createdByUserId != null && !createdByUserId.isNull() && createdByUserId.asLong() == userId;
    }

    private boolean hasDate(JsonNode encounter, String requestedDate) {
        JsonNode encounterDate = encounter.get("encounterDate");

        return encounterDate != null
                && encounterDate.asText().length() >= 10
                && encounterDate.asText().substring(0, 10).equals(requestedDate);
    }

    private boolean hasCondition(JsonNode conditions, String requestedCondition) {
        if (!conditions.isArray()) {
            return false;
        }

        for (JsonNode condition : conditions) {
            JsonNode name = condition.get("name");

            if (name != null && name.asText().equalsIgnoreCase(requestedCondition)) {
                return true;
            }
        }

        return false;
    }

    private long getUserId(JsonNode recipient) {
        JsonNode userId = recipient.get("userId");

        if (userId == null || userId.isNull()) {
            throw new IllegalArgumentException("Messaging recipient has no userId");
        }

        return userId.asLong();
    }

    private JsonNode parseJson(String json) {
        try {
            return objectMapper.readTree(json);
        }
        catch (Exception e) {
            throw new IllegalArgumentException("Could not read service response", e);
        }
    }

    private String toJson(JsonNode json) {
        try {
            return objectMapper.writeValueAsString(json);
        }
        catch (Exception e) {
            throw new IllegalArgumentException("Could not convert search results to JSON", e);
        }
    }
}
