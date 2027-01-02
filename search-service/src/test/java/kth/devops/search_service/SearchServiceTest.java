package kth.devops.search_service;

import io.smallrye.mutiny.Uni;
import kth.devops.search_service.client.PatientClient;
import kth.devops.search_service.client.PractitionerClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SearchServiceTest {

    private SearchResource searchResource;
    private FakePatientClient patientClient;
    private FakePractitionerClient practitionerClient;

    @BeforeEach
    void setUp() {
        searchResource = new SearchResource();

        patientClient = new FakePatientClient();
        practitionerClient = new FakePractitionerClient();

        searchResource.patientClient = patientClient;
        searchResource.practitionerClient = practitionerClient;
    }

    @Test
    void searchPatientsPassesSearchParameters() {
        patientClient.searchPatientsResponse = "[{\"id\":1,\"name\":\"James Johnson\"}]";

        String result = searchResource.searchPatients(
                "James", "male", "1990-01-01", "Bearer token"
        ).await().indefinitely();

        assertEquals("[{\"id\":1,\"name\":\"James Johnson\"}]", result);
        assertEquals("James", patientClient.receivedName);
        assertEquals("male", patientClient.receivedGender);
        assertEquals("1990-01-01", patientClient.receivedBirthDate);
        assertEquals("Bearer token", patientClient.receivedAuthorization);
    }

    @Test
    void searchDoctorsPassesDoctorRole() {
        practitionerClient.searchDoctorsResponse = "[{\"id\":1,\"name\":\"Arthur Atkins\"}]";

        String result = searchResource.searchDoctors("Arthur", "Bearer token")
                .await().indefinitely();

        assertEquals("[{\"id\":1,\"name\":\"Arthur Atkins\"}]", result);
        assertEquals("Arthur", practitionerClient.receivedName);
        assertEquals("DOCTOR", practitionerClient.receivedRole);
        assertEquals("Bearer token", practitionerClient.receivedAuthorization);
    }

    @Test
    void searchPatientsByConditionReturnsMatchingPatients() {
        patientClient.patientsResponse =
                "[{\"id\":1,\"name\":\"James\"},{\"id\":2,\"name\":\"Anna\"}]";

        patientClient.conditionsByPatient.put(
                1L, "[{\"name\":\"Hypertension\"}]"
        );

        patientClient.conditionsByPatient.put(
                2L, "[{\"name\":\"Diabetes\"}]"
        );

        String result = searchResource.searchPatientsByCondition(
                " Hypertension ", "Bearer token"
        ).await().indefinitely();

        assertEquals("[{\"id\":1,\"name\":\"James\"}]", result);
        assertEquals(2, patientClient.getConditionsCalls);
    }

    @Test
    void searchPatientsByConditionReturnsEmptyWhenConditionIsMissing() {
        String result = searchResource.searchPatientsByCondition(
                " ", "Bearer token"
        ).await().indefinitely();

        assertEquals("[]", result);
        assertEquals(0, patientClient.getPatientsCalls);
    }

    @Test
    void searchEncountersByDateReturnsMatchingEncounters() {
        patientClient.patientsResponse = "[{\"id\":1}]";

        patientClient.encountersByPatient.put(
                1L,
                "[{\"id\":10,\"encounterDate\":\"2026-12-01T10:00:00\"}," +
                        "{\"id\":11,\"encounterDate\":\"2026-12-02T10:00:00\"}]"
        );

        String result = searchResource.searchEncountersByDate(
                "2026-12-01", "Bearer token"
        ).await().indefinitely();

        assertEquals(
                "[{\"id\":10,\"encounterDate\":\"2026-12-01T10:00:00\"}]",
                result
        );
    }

    @Test
    void getDoctorPatientsReturnsOnlyPatientsSeenByDoctor() {
        practitionerClient.recipientResponse = "{\"userId\":100}";

        patientClient.patientsResponse =
                "[{\"id\":1,\"name\":\"James\"},{\"id\":2,\"name\":\"Anna\"}]";

        patientClient.encountersByPatient.put(
                1L, "[{\"createdByUserId\":100}]"
        );

        patientClient.encountersByPatient.put(
                2L, "[{\"createdByUserId\":200}]"
        );

        String result = searchResource.getDoctorPatients(
                5L, "Bearer token"
        ).await().indefinitely();

        assertEquals("[{\"id\":1,\"name\":\"James\"}]", result);
        assertEquals("DOCTOR", practitionerClient.receivedRole);
        assertEquals(5L, practitionerClient.receivedProfileId);
        assertEquals(2, patientClient.getEncountersCalls);
    }

    @Test
    void getDoctorEncountersByDateFiltersByDoctorAndDate() {
        practitionerClient.recipientResponse = "{\"userId\":100}";

        patientClient.patientsResponse = "[{\"id\":1},{\"id\":2}]";

        patientClient.encountersByPatient.put(
                1L,
                "[{\"id\":10,\"createdByUserId\":100,\"encounterDate\":\"2026-12-01T10:00:00\"}," +
                        "{\"id\":11,\"createdByUserId\":200,\"encounterDate\":\"2026-12-01T11:00:00\"}," +
                        "{\"id\":12,\"createdByUserId\":100,\"encounterDate\":\"2026-12-02T10:00:00\"}]"
        );

        patientClient.encountersByPatient.put(
                2L,
                "[{\"id\":20,\"createdByUserId\":100,\"encounterDate\":\"2026-12-01T12:00:00\"}]"
        );

        String result = searchResource.getDoctorEncountersByDate(
                5L, "2026-12-01", "Bearer token"
        ).await().indefinitely();

        assertEquals(
                "[{\"id\":10,\"createdByUserId\":100,\"encounterDate\":\"2026-12-01T10:00:00\"}," +
                        "{\"id\":20,\"createdByUserId\":100,\"encounterDate\":\"2026-12-01T12:00:00\"}]",
                result
        );
    }

    @Test
    void getDoctorEncountersByDateReturnsEmptyWhenDateIsMissing() {
        String result = searchResource.getDoctorEncountersByDate(
                5L, " ", "Bearer token"
        ).await().indefinitely();

        assertEquals("[]", result);
        assertEquals(0, practitionerClient.getRecipientCalls);
        assertEquals(0, patientClient.getPatientsCalls);
    }

    @Test
    void getDoctorPatientsRejectsRecipientWithoutUserId() {
        practitionerClient.recipientResponse = "{}";

        try {
            searchResource.getDoctorPatients(
                    5L, "Bearer token"
            ).await().indefinitely();

            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Messaging recipient has no userId", e.getMessage());
        }
    }

    private static class FakePatientClient implements PatientClient {

        private String searchPatientsResponse = "[]";
        private String patientsResponse = "[]";

        private String receivedName;
        private String receivedGender;
        private String receivedBirthDate;
        private String receivedAuthorization;

        private int getPatientsCalls;
        private int getConditionsCalls;
        private int getEncountersCalls;

        private Map<Long, String> conditionsByPatient = new HashMap<>();
        private Map<Long, String> encountersByPatient = new HashMap<>();

        @Override
        public Uni<String> searchPatients(
                String name, String gender, String birthDate, String authorization
        ) {
            receivedName = name;
            receivedGender = gender;
            receivedBirthDate = birthDate;
            receivedAuthorization = authorization;

            return Uni.createFrom().item(searchPatientsResponse);
        }

        @Override
        public Uni<String> getPatients(String authorization) {
            getPatientsCalls++;
            receivedAuthorization = authorization;

            return Uni.createFrom().item(patientsResponse);
        }

        @Override
        public Uni<String> getConditions(Long patientId, String authorization) {
            getConditionsCalls++;

            String response = conditionsByPatient.getOrDefault(patientId, "[]");

            return Uni.createFrom().item(response);
        }

        @Override
        public Uni<String> getEncounters(Long patientId, String authorization) {
            getEncountersCalls++;

            String response = encountersByPatient.getOrDefault(patientId, "[]");

            return Uni.createFrom().item(response);
        }
    }

    private static class FakePractitionerClient implements PractitionerClient {

        private String searchDoctorsResponse = "[]";
        private String recipientResponse = "{}";

        private String receivedName;
        private String receivedRole;
        private String receivedAuthorization;

        private Long receivedProfileId;
        private int getRecipientCalls;

        @Override
        public Uni<String> searchDoctors(
                String name, String role, String authorization
        ) {
            receivedName = name;
            receivedRole = role;
            receivedAuthorization = authorization;

            return Uni.createFrom().item(searchDoctorsResponse);
        }

        @Override
        public Uni<String> getMessagingRecipient(
                String role, Long profileId, String authorization
        ) {
            getRecipientCalls++;

            receivedRole = role;
            receivedProfileId = profileId;
            receivedAuthorization = authorization;

            return Uni.createFrom().item(recipientResponse);
        }
    }
}