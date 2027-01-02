package kth.devops.user_service.service;

import kth.devops.user_service.entity.UserEntity;
import kth.devops.user_service.entity.UserRole;
import kth.devops.user_service.repo.UserRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepo userRepo;

    @Mock
    private PatientServiceClient patientServiceClient;

    @Mock
    private KeycloakAdminClient keycloakAdminClient;

    @InjectMocks
    private UserService userService;

    @Test
    void createAccountSuccessfully() {
        UserEntity savedUser = new UserEntity("arthur", null, UserRole.DOCTOR, "keycloak-123");

        when(userRepo.existsByUsername("arthur")).thenReturn(false);
        when(keycloakAdminClient.createUser("arthur", "password", "DOCTOR")).thenReturn("keycloak-123");
        when(userRepo.save(any(UserEntity.class))).thenReturn(savedUser);

        UserEntity result = userService.createAccount(" arthur ", "password", UserRole.DOCTOR);

        assertSame(savedUser, result);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepo).save(captor.capture());

        assertEquals("arthur", captor.getValue().getUsername());
        assertEquals(UserRole.DOCTOR, captor.getValue().getUserRole());
        assertEquals("keycloak-123", captor.getValue().getKeycloakId());
    }

    @Test
    void createAccountRejectsBlankUsername() {
        try {
            userService.createAccount(" ", "password", UserRole.DOCTOR);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Username is required", e.getMessage());
        }

        verifyNoInteractions(userRepo, patientServiceClient, keycloakAdminClient);
    }

    @Test
    void createAccountRejectsBlankPassword() {
        try {
            userService.createAccount("arthur", " ", UserRole.DOCTOR);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Password is required", e.getMessage());
        }

        verifyNoInteractions(userRepo, patientServiceClient, keycloakAdminClient);
    }

    @Test
    void createAccountRejectsPatientRole() {
        try {
            userService.createAccount("arthur", "password", UserRole.PATIENT);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Use the patient registration endpoint.", e.getMessage());
        }

        verifyNoInteractions(userRepo, patientServiceClient, keycloakAdminClient);
    }

    @Test
    void createAccountRejectsExistingUsername() {
        when(userRepo.existsByUsername("arthur")).thenReturn(true);

        try {
            userService.createAccount("arthur", "password", UserRole.DOCTOR);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Username is already taken", e.getMessage());
        }

        verify(userRepo).existsByUsername("arthur");
        verifyNoInteractions(patientServiceClient, keycloakAdminClient);
    }

    @Test
    void createAccountDeletesKeycloakUserWhenSavingFails() {
        when(userRepo.existsByUsername("arthur")).thenReturn(false);
        when(keycloakAdminClient.createUser("arthur", "password", "DOCTOR")).thenReturn("keycloak-123");
        when(userRepo.save(any(UserEntity.class))).thenThrow(new RuntimeException("Database error"));

        try {
            userService.createAccount("arthur", "password", UserRole.DOCTOR);
            fail("Expected RuntimeException");
        }
        catch (RuntimeException e) {
            assertEquals("Database error", e.getMessage());
        }

        verify(keycloakAdminClient).deleteUser("keycloak-123");
    }

    @Test
    void getAccountReturnsExistingUser() {
        UserEntity user = new UserEntity("arthur", null, UserRole.DOCTOR, "keycloak-123");

        when(userRepo.findById(1L)).thenReturn(Optional.of(user));

        UserEntity result = userService.getAccount(1L);

        assertSame(user, result);
        verify(userRepo).findById(1L);
    }

    @Test
    void getAccountRejectsNullId() {
        try {
            userService.getAccount(null);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("User ID is required", e.getMessage());
        }

        verifyNoInteractions(userRepo);
    }

    @Test
    void getAccountRejectsUnknownUser() {
        when(userRepo.findById(99L)).thenReturn(Optional.empty());

        try {
            userService.getAccount(99L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("User not found", e.getMessage());
        }

        verify(userRepo).findById(99L);
    }

    @Test
    void getAccountByKeycloakIdReturnsExistingUser() {
        UserEntity user = new UserEntity("arthur", null, UserRole.DOCTOR, "keycloak-123");

        when(userRepo.findByKeycloakId("keycloak-123")).thenReturn(Optional.of(user));

        UserEntity result = userService.getAccountByKeycloakId("keycloak-123");

        assertSame(user, result);
    }

    @Test
    void getAccountByKeycloakIdRejectsUnknownUser() {
        when(userRepo.findByKeycloakId("unknown")).thenReturn(Optional.empty());

        try {
            userService.getAccountByKeycloakId("unknown");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("No application account is linked to this Keycloak user", e.getMessage());
        }
    }
}