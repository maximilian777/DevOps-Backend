package kth.devops.messaging_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import java.util.Map;

@Component
public class ServiceClients {

    private final RestClient userClient;
    private final RestClient patientClient;
    private final RestClient practitionerClient;

    public ServiceClients(@Value("${services.user.url}") String userUrl,
                          @Value("${services.patient.url}") String patientUrl,
                          @Value("${services.practitioner.url}") String practitionerUrl) {
        this.userClient = RestClient.create(userUrl);
        this.patientClient = RestClient.create(patientUrl);
        this.practitionerClient = RestClient.create(practitionerUrl);
    }

    public AccountResponse getAccount(Long userId, String authorization) {
        return get(userClient, "/api/accounts/" + userId, AccountResponse.class, "User not found.", authorization);
    }

    public AccountResponse getCurrentAccount(String authorization) {
        return get(userClient, "/api/accounts/me", AccountResponse.class, "Authenticated account not found.", authorization);
    }

    public PatientResponse getPatient(Long userId, String authorization) {
        return get(patientClient, "/api/patients/by-user/" + userId, PatientResponse.class, "Patient profile not found.", authorization);
    }

    public Map getPractitioner(Long userId, String role, String authorization) {
        return get(practitionerClient, "/api/doctors/messaging-recipient/user/" + userId + "?role=" + role, Map.class, "Practitioner profile not found.", authorization);
    }

    private <T> T get(RestClient client, String path, Class<T> responseType, String notFoundMessage, String authorization) {
        try {
            return client.get().uri(path).header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(responseType);
        }
        catch (RestClientResponseException e) {
            throw new IllegalArgumentException(notFoundMessage);
        }
        catch (RestClientException e) {
            throw new IllegalArgumentException("Could not connect to a required service.");
        }
    }

    public record AccountResponse(Long userId, String username, String userRole) { }
    public record PatientResponse(Long id, String name, Long userId) { }
}
