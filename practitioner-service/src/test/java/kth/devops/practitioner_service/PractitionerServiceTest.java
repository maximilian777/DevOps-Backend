package kth.devops.practitioner_service.service;

import kth.devops.practitioner_service.entity.DoctorEntity;
import kth.devops.practitioner_service.entity.StaffEntity;
import kth.devops.practitioner_service.entity.OrganizationEntity;
import kth.devops.practitioner_service.entity.LocationEntity;
import kth.devops.practitioner_service.entity.UserRole;

import kth.devops.practitioner_service.repo.DoctorRepo;
import kth.devops.practitioner_service.repo.StaffRepo;
import kth.devops.practitioner_service.repo.OrganizationRepo;
import kth.devops.practitioner_service.repo.LocationRepo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PractitionerServiceTest {

    @Mock
    private DoctorRepo doctorRepo;

    @Mock
    private StaffRepo staffRepo;

    @Mock
    private OrganizationRepo organizationRepo;

    @Mock
    private LocationRepo locationRepo;

    @Mock
    private UserServiceClient userServiceClient;

    @InjectMocks
    private PractitionerService practitionerService;

    @Test
    void getOrganizationsReturnsOrganizations() {
        OrganizationEntity organization = mock(OrganizationEntity.class);

        when(organization.getId()).thenReturn(1L);
        when(organization.getName()).thenReturn("KTH Hospital");
        when(organizationRepo.findAll()).thenReturn(List.of(organization));

        List<Map<String, Object>> result = practitionerService.getOrganizations();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).get("id"));
        assertEquals("KTH Hospital", result.get(0).get("name"));
    }

    @Test
    void getLocationsReturnsLocations() {
        LocationEntity location = mock(LocationEntity.class);

        when(location.getId()).thenReturn(1L);
        when(location.getName()).thenReturn("Stockholm");
        when(locationRepo.findAll()).thenReturn(List.of(location));

        List<Map<String, Object>> result = practitionerService.getLocations();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).get("id"));
        assertEquals("Stockholm", result.get(0).get("name"));
    }

    @Test
    void searchPractitionersReturnsDoctors() {
        DoctorEntity doctor = mock(DoctorEntity.class);

        when(doctor.getId()).thenReturn(1L);
        when(doctor.getName()).thenReturn("Arthur Atkins");
        when(doctorRepo.findByNameContainingIgnoreCase("Arthur")).thenReturn(List.of(doctor));

        List<Map<String, Object>> result = practitionerService.searchPractitioners(" Arthur ", " doctor ");

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).get("id"));
        assertEquals("Arthur Atkins", result.get(0).get("name"));
        assertEquals("DOCTOR", result.get(0).get("role"));

        verify(doctorRepo).findByNameContainingIgnoreCase("Arthur");
    }

    @Test
    void searchPractitionersReturnsStaff() {
        StaffEntity staff = mock(StaffEntity.class);

        when(staff.getId()).thenReturn(2L);
        when(staff.getName()).thenReturn("Anna Smith");
        when(staffRepo.findByNameContainingIgnoreCase("Anna")).thenReturn(List.of(staff));

        List<Map<String, Object>> result = practitionerService.searchPractitioners("Anna", "STAFF");

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).get("id"));
        assertEquals("Anna Smith", result.get(0).get("name"));
        assertEquals("STAFF", result.get(0).get("role"));

        verify(staffRepo).findByNameContainingIgnoreCase("Anna");
    }

    @Test
    void searchPractitionersRejectsInvalidRole() {
        try {
            practitionerService.searchPractitioners("Arthur", "PATIENT");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Role must be DOCTOR or STAFF", e.getMessage());
        }

        verifyNoInteractions(doctorRepo, staffRepo);
    }

    @Test
    void registerDoctorSuccessfully() {
        when(organizationRepo.existsById(1L)).thenReturn(true);
        when(locationRepo.existsById(2L)).thenReturn(true);

        UserServiceClient.AccountResponse account =
                new UserServiceClient.AccountResponse(10L, "arthur", UserRole.DOCTOR);

        when(userServiceClient.createAccount("arthur", "password", UserRole.DOCTOR)).thenReturn(account);

        String result = practitionerService.registerPractitioner(
                "arthur", "password", "DOCTOR", " Arthur Atkins ", 1L, 2L
        );

        assertEquals("Doctor/Staff account created", result);

        ArgumentCaptor<DoctorEntity> captor = ArgumentCaptor.forClass(DoctorEntity.class);
        verify(doctorRepo).save(captor.capture());

        assertEquals("Arthur Atkins", captor.getValue().getName());
        assertEquals(10L, captor.getValue().getUserId());
        assertEquals(1L, captor.getValue().getOrganizationId());
        assertEquals(2L, captor.getValue().getLocationId());

        verify(userServiceClient).createAccount("arthur", "password", UserRole.DOCTOR);
        verifyNoInteractions(staffRepo);
    }

    @Test
    void registerStaffSuccessfully() {
        when(organizationRepo.existsById(1L)).thenReturn(true);
        when(locationRepo.existsById(2L)).thenReturn(true);

        UserServiceClient.AccountResponse account =
                new UserServiceClient.AccountResponse(11L, "anna", UserRole.STAFF);

        when(userServiceClient.createAccount("anna", "password", UserRole.STAFF)).thenReturn(account);

        String result = practitionerService.registerPractitioner(
                "anna", "password", "STAFF", "Anna Smith", 1L, 2L
        );

        assertEquals("Doctor/Staff account created", result);

        ArgumentCaptor<StaffEntity> captor = ArgumentCaptor.forClass(StaffEntity.class);
        verify(staffRepo).save(captor.capture());

        assertEquals("Anna Smith", captor.getValue().getName());
        assertEquals(11L, captor.getValue().getUserId());
        assertEquals(1L, captor.getValue().getOrganizationId());
        assertEquals(2L, captor.getValue().getLocationId());

        verify(userServiceClient).createAccount("anna", "password", UserRole.STAFF);
        verifyNoInteractions(doctorRepo);
    }

    @Test
    void registerPractitionerRejectsBlankName() {
        try {
            practitionerService.registerPractitioner(
                    "arthur", "password", "DOCTOR", " ", 1L, 2L
            );
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Name cannot be empty", e.getMessage());
        }

        verifyNoInteractions(userServiceClient, doctorRepo, staffRepo);
    }

    @Test
    void registerPractitionerRejectsMissingOrganizationOrLocation() {
        try {
            practitionerService.registerPractitioner(
                    "arthur", "password", "DOCTOR", "Arthur Atkins", null, 2L
            );
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Please select an organization and location", e.getMessage());
        }

        verifyNoInteractions(organizationRepo, locationRepo, userServiceClient);
    }

    @Test
    void registerPractitionerRejectsUnknownOrganization() {
        when(organizationRepo.existsById(99L)).thenReturn(false);

        try {
            practitionerService.registerPractitioner(
                    "arthur", "password", "DOCTOR", "Arthur Atkins", 99L, 2L
            );
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Organization not found", e.getMessage());
        }

        verifyNoInteractions(locationRepo, userServiceClient);
    }

    @Test
    void registerPractitionerRejectsUnknownLocation() {
        when(organizationRepo.existsById(1L)).thenReturn(true);
        when(locationRepo.existsById(99L)).thenReturn(false);

        try {
            practitionerService.registerPractitioner(
                    "arthur", "password", "DOCTOR", "Arthur Atkins", 1L, 99L
            );
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Location not found", e.getMessage());
        }

        verifyNoInteractions(userServiceClient);
    }

    @Test
    void registerPractitionerRejectsInvalidRole() {
        when(organizationRepo.existsById(1L)).thenReturn(true);
        when(locationRepo.existsById(2L)).thenReturn(true);

        try {
            practitionerService.registerPractitioner(
                    "arthur", "password", "PATIENT", "Arthur Atkins", 1L, 2L
            );
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Role must be DOCTOR or STAFF", e.getMessage());
        }

        verifyNoInteractions(userServiceClient, doctorRepo, staffRepo);
    }

    @Test
    void registerPractitionerRejectsInvalidUserAccount() {
        when(organizationRepo.existsById(1L)).thenReturn(true);
        when(locationRepo.existsById(2L)).thenReturn(true);
        when(userServiceClient.createAccount("arthur", "password", UserRole.DOCTOR)).thenReturn(null);

        try {
            practitionerService.registerPractitioner(
                    "arthur", "password", "DOCTOR", "Arthur Atkins", 1L, 2L
            );
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("User Service returned an invalid account", e.getMessage());
        }

        verifyNoInteractions(doctorRepo, staffRepo);
    }

    @Test
    void getMessagingRecipientByUserIdReturnsDoctor() {
        DoctorEntity doctor = new DoctorEntity("Arthur Atkins", 10L, 1L, 2L);

        when(doctorRepo.findByUserId(10L)).thenReturn(Optional.of(doctor));

        Map<String, String> result = practitionerService.getMessagingRecipientByUserId(10L, "DOCTOR");

        assertEquals("10", result.get("userId"));
        assertEquals("Arthur Atkins", result.get("name"));
        assertEquals("DOCTOR", result.get("role"));
    }

    @Test
    void getMessagingRecipientByUserIdReturnsStaff() {
        StaffEntity staff = new StaffEntity("Anna Smith", 11L, 1L, 2L);

        when(staffRepo.findByUserId(11L)).thenReturn(Optional.of(staff));

        Map<String, String> result = practitionerService.getMessagingRecipientByUserId(11L, "STAFF");

        assertEquals("11", result.get("userId"));
        assertEquals("Anna Smith", result.get("name"));
        assertEquals("STAFF", result.get("role"));
    }

    @Test
    void getMessagingRecipientByUserIdRejectsUnknownDoctor() {
        when(doctorRepo.findByUserId(99L)).thenReturn(Optional.empty());

        try {
            practitionerService.getMessagingRecipientByUserId(99L, "DOCTOR");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Doctor not found", e.getMessage());
        }
    }

    @Test
    void getMessagingRecipientReturnsDoctorUserId() {
        DoctorEntity doctor = new DoctorEntity("Arthur Atkins", 10L, 1L, 2L);

        when(doctorRepo.findById(1L)).thenReturn(Optional.of(doctor));

        Map<String, String> result = practitionerService.getMessagingRecipient("DOCTOR", 1L);

        assertEquals("10", result.get("userId"));
    }

    @Test
    void getMessagingRecipientRejectsUnknownStaff() {
        when(staffRepo.findById(99L)).thenReturn(Optional.empty());

        try {
            practitionerService.getMessagingRecipient("STAFF", 99L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Staff member not found", e.getMessage());
        }
    }
}