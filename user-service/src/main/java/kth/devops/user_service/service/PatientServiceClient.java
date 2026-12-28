package kth.devops.user_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PatientServiceClient {

    private final RestClient restClient;

    public PatientServiceClient(@Value("${services.patient-service.url:http://localhost:8082}") String patientServiceUrl) {
        this.restClient = RestClient.builder().baseUrl(patientServiceUrl).build();
    }

    public Long createPatientProfile(String name, String gender, String birthDate, Long userId) {
        PatientResponse patient = restClient.post()
                .uri("/api/patients")
                .body(new CreatePatientRequest(name, gender, birthDate, userId))
                .retrieve()
                .body(PatientResponse.class);

        if (patient == null || patient.id() == null) {
            throw new IllegalStateException("Patient Service returned an invalid response");
        }

        return patient.id();
    }

    public Long getPatientId(Long userId) {
        PatientResponse patient = restClient.get()
                .uri("/api/patients/by-user/{userId}", userId)
                .retrieve()
                .body(PatientResponse.class);

        if (patient == null || patient.id() == null) {
            throw new IllegalStateException("Patient Service returned an invalid response");
        }

        return patient.id();
    }

    public record CreatePatientRequest(String name, String gender, String birthDate, Long userId) {}

    public record PatientResponse(Long id) {}
}
