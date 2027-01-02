package kth.devops.user_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import java.util.List;
import java.util.Map;

@Component
public class KeycloakAdminClient {

    private final RestClient keycloakClient;
    private final RestClient tokenClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAdminClient(
            @Value("${keycloak.internal-url:http://localhost:8180}") String keycloakUrl,
            @Value("${keycloak.realm:devops}") String realm,
            @Value("${keycloak.admin.client-id:devops-user-service}") String clientId,
            @Value("${keycloak.admin.client-secret:devops-user-service-local-secret}") String clientSecret) {
        this.keycloakClient = RestClient.create(keycloakUrl);
        this.tokenClient = RestClient.create(keycloakUrl);
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public String createUser(String username, String password, String role) {
        String token = getServiceToken();
        Map<String, Object> user = Map.of(
                "username", username,
                "enabled", true,
                "credentials", List.of(Map.of("type", "password", "value", password, "temporary", false))
        );

        try {
            var response = keycloakClient.post()
                    .uri("/admin/realms/{realm}/users", realm)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(token))
                    .body(user)
                    .retrieve()
                    .toBodilessEntity();

            String location = response.getHeaders().getLocation() == null ? null : response.getHeaders().getLocation().toString();
            if (location == null || !location.contains("/users/")) {
                throw new IllegalStateException("Keycloak did not return the new user ID");
            }

            String keycloakId = location.substring(location.lastIndexOf('/') + 1);
            assignRealmRole(token, keycloakId, role);
            return keycloakId;
        }
        catch (RestClientResponseException e) {
            throw new IllegalArgumentException("Keycloak account creation failed: " + e.getResponseBodyAsString());
        }
    }

    public String getServiceToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        Map response = tokenClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("access_token") == null) {
            throw new IllegalStateException("Could not obtain a Keycloak service token");
        }
        return response.get("access_token").toString();
    }

    public void deleteUser(String keycloakId) {
        String token = getServiceToken();
        keycloakClient.delete()
                .uri("/admin/realms/{realm}/users/{id}", realm, keycloakId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity();
    }

    private void assignRealmRole(String token, String userId, String role) {
        Map roleRepresentation = keycloakClient.get()
                .uri("/admin/realms/{realm}/roles/{role}", realm, role)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(Map.class);

        keycloakClient.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> headers.setBearerAuth(token))
                .body(List.of(roleRepresentation))
                .retrieve()
                .toBodilessEntity();
    }
}
