
package kth.devops.practitioner_service.service;

import kth.devops.practitioner_service.entity.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class UserServiceClient {

    private final RestClient restClient;

    public UserServiceClient(@Value("${services.user-service.url:http://localhost:8081}") String userServiceUrl) {
        this.restClient = RestClient.builder().baseUrl(userServiceUrl).build();
    }

    public AccountResponse createAccount(String username, String password, UserRole userRole) {
        AccountResponse account = restClient.post()
                .uri("/api/accounts")
                .body(new CreateAccountRequest(username, password, userRole))
                .retrieve()
                .body(AccountResponse.class);

        if (account == null || account.userId() == null) {
            throw new IllegalStateException("User Service returned an invalid account");
        }

        return account;
    }

    public record CreateAccountRequest(String username, String password, UserRole userRole) {}

    public record AccountResponse(Long userId, String username, UserRole userRole) {}
}
