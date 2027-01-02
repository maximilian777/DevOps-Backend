package kth.devops.user_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Component
public class PatientServiceClient {

    private final RestClient restClient;
    private final KeycloakAdminClient keycloakAdminClient;

    public PatientServiceClient(@Value("${services.patient-service.url:http://localhost:8082}") String patientServiceUrl, KeycloakAdminClient keycloakAdminClient) {
        this.restClient = RestClient.builder().baseUrl(patientServiceUrl).build();
        this.keycloakAdminClient = keycloakAdminClient;
    }

    public void createPatientProfile(String name, String gender, String birthDate, Long userId) {
        restClient.post()
                .uri("/api/patients")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + keycloakAdminClient.getServiceToken())
                .body(Map.of("name", name, "gender", gender, "birthDate", birthDate, "userId", userId))
                .retrieve()
                .toBodilessEntity();
    }

    public Long getPatientId(Long userId) {
        Map response = restClient.get()
                .uri("/api/patients/by-user/{userId}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + keycloakAdminClient.getServiceToken())
                .retrieve()
                .body(Map.class);
        Object id = response == null ? null : response.get("id");
        if (!(id instanceof Number number)) {
            throw new IllegalArgumentException("No patient profile found");
        }
        return number.longValue();
    }
}
