package kth.devops.user_service.service;

import kth.devops.user_service.entity.UserEntity;
import kth.devops.user_service.entity.UserRole;
import kth.devops.user_service.repo.UserRepo;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class UserService {

    private final UserRepo userRepo;
    private final PatientServiceClient patientServiceClient;
    private final KeycloakAdminClient keycloakAdminClient;

    public UserService(UserRepo userRepo, PatientServiceClient patientServiceClient, KeycloakAdminClient keycloakAdminClient) {
        this.userRepo = userRepo;
        this.patientServiceClient = patientServiceClient;
        this.keycloakAdminClient = keycloakAdminClient;
    }

    public UserEntity createAccount(String username, String password, UserRole userRole) {
        return createAccountInternal(username, password, userRole, false);
    }

    public String createPatientAccount(String username, String password, String patientName, String gender, String birthDate) {
        if (patientName == null || patientName.isBlank() || gender == null || gender.isBlank() || birthDate == null || birthDate.isBlank()) {
            throw new IllegalArgumentException("Please fill in all patient fields");
        }

        UserEntity user = createAccountInternal(username, password, UserRole.PATIENT, true);
        try {
            patientServiceClient.createPatientProfile(patientName.trim(), gender, birthDate, user.getId());
            return "Patient account created successfully!";
        }
        catch (RestClientResponseException e) {
            userRepo.delete(user);
            keycloakAdminClient.deleteUser(user.getKeycloakId());
            String response = e.getResponseBodyAsString();
            throw new IllegalArgumentException(response.isBlank() ? "Could not create patient profile" : response);
        }
        catch (RestClientException e) {
            userRepo.delete(user);
            keycloakAdminClient.deleteUser(user.getKeycloakId());
            throw new IllegalArgumentException("Could not connect to Patient Service");
        }
        catch (RuntimeException e) {
            userRepo.delete(user);
            keycloakAdminClient.deleteUser(user.getKeycloakId());
            throw e;
        }
    }

    public UserEntity getAccount(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required");
        }
        return userRepo.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    public UserEntity getAccountByKeycloakId(String keycloakId) {
        if (keycloakId == null || keycloakId.isBlank()) {
            throw new IllegalArgumentException("Keycloak subject is required");
        }
        return userRepo.findByKeycloakId(keycloakId).orElseThrow(() -> new IllegalArgumentException("No application account is linked to this Keycloak user"));
    }

    public Long getPatientId(Long userId) {
        try {
            return patientServiceClient.getPatientId(userId);
        }
        catch (RestClientResponseException e) {
            throw new IllegalArgumentException("No patient profile found");
        }
        catch (RestClientException e) {
            throw new IllegalArgumentException("Could not connect to Patient Service");
        }
    }

    private UserEntity createAccountInternal(String username, String password, UserRole userRole, boolean allowPatient) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }
        if (userRole == null) {
            throw new IllegalArgumentException("User role is required");
        }
        if (userRole == UserRole.PATIENT && !allowPatient) {
            throw new IllegalArgumentException("Use the patient registration endpoint.");
        }

        String cleanUsername = username.trim();
        if (userRepo.existsByUsername(cleanUsername)) {
            throw new IllegalArgumentException("Username is already taken");
        }

        String keycloakId = keycloakAdminClient.createUser(cleanUsername, password, userRole.name());
        try {
            return userRepo.save(new UserEntity(cleanUsername, null, userRole, keycloakId));
        }
        catch (RuntimeException e) {
            keycloakAdminClient.deleteUser(keycloakId);
            throw e;
        }
    }
}
