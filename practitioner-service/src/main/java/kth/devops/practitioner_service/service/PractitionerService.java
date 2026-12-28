package kth.devops.practitioner_service.service;

import kth.devops.practitioner_service.entity.DoctorEntity;
import kth.devops.practitioner_service.entity.StaffEntity;
import kth.devops.practitioner_service.entity.UserRole;
import kth.devops.practitioner_service.repo.DoctorRepo;
import kth.devops.practitioner_service.repo.StaffRepo;
import kth.devops.practitioner_service.repo.OrganizationRepo;
import kth.devops.practitioner_service.repo.LocationRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class PractitionerService {

    private final DoctorRepo doctorRepo;
    private final StaffRepo staffRepo;
    private final OrganizationRepo organizationRepo;
    private final LocationRepo locationRepo;
    private final UserServiceClient userServiceClient;

    public PractitionerService(DoctorRepo doctorRepo, StaffRepo staffRepo, OrganizationRepo organizationRepo, LocationRepo locationRepo, UserServiceClient userServiceClient) {
        this.doctorRepo = doctorRepo;
        this.staffRepo = staffRepo;
        this.organizationRepo = organizationRepo;
        this.locationRepo = locationRepo;
        this.userServiceClient = userServiceClient;
    }

    public List<Map<String, Object>> getOrganizations() {
        List<Map<String, Object>> organizations = new ArrayList<>();

        for (var organization : organizationRepo.findAll()) {
            organizations.add(Map.of(
                    "id", organization.getId(),
                    "name", organization.getName()));
        }

        return organizations;
    }

    public List<Map<String, Object>> getLocations() {
        List<Map<String, Object>> locations = new ArrayList<>();

        for (var location : locationRepo.findAll()) {
            locations.add(Map.of(
                    "id", location.getId(),
                    "name", location.getName()));
        }

        return locations;
    }

    public List<Map<String, Object>> searchPractitioners(String name, String role) {
        String searchName = name == null ? "" : name.trim();
        String searchRole = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);

        if (searchRole.equals("DOCTOR")) {
            List<Map<String, Object>> results = new ArrayList<>();

            for (DoctorEntity doctor : doctorRepo.findByNameContainingIgnoreCase(searchName)) {
                results.add(Map.of(
                        "id", doctor.getId(),
                        "name", doctor.getName(),
                        "role", "DOCTOR"));
            }

            return results;
        }

        if (searchRole.equals("STAFF")) {
            List<Map<String, Object>> results = new ArrayList<>();

            for (StaffEntity staff : staffRepo.findByNameContainingIgnoreCase(searchName)) {
                results.add(Map.of(
                        "id", staff.getId(),
                        "name", staff.getName(),
                        "role", "STAFF"));
            }

            return results;
        }

        throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
    }

    @Transactional
    public String registerPractitioner(String username, String password, String role, String practitionerName, Long organizationId, Long locationId) {
        if (practitionerName == null || practitionerName.isBlank()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }

        if (organizationId == null || locationId == null) {
            throw new IllegalArgumentException("Please select an organization and location");
        }

        if (!organizationRepo.existsById(organizationId)) {
            throw new IllegalArgumentException("Organization not found");
        }

        if (!locationRepo.existsById(locationId)) {
            throw new IllegalArgumentException("Location not found");
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
        }

        UserRole userRole;

        try {
            userRole = UserRole.valueOf(role.trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
        }

        if (userRole != UserRole.DOCTOR && userRole != UserRole.STAFF) {
            throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
        }

        UserServiceClient.AccountResponse account =
                userServiceClient.createAccount(username, password, userRole);

        if (account == null || account.userId() == null) {
            throw new IllegalArgumentException("User Service returned an invalid account");
        }

        String name = practitionerName.trim();

        if (userRole == UserRole.DOCTOR) {
            doctorRepo.save(new DoctorEntity(
                    name,
                    account.userId(),
                    organizationId,
                    locationId));
        } else {
            staffRepo.save(new StaffEntity(
                    name,
                    account.userId(),
                    organizationId,
                    locationId));
        }

        return "Doctor/Staff account created";
    }

    public Map<String, String> getMessagingRecipientByUserId(Long userId, String role) {
        if (userId == null) {
            throw new IllegalArgumentException("Invalid user ID");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
        }

        String searchRole = role.trim().toUpperCase(Locale.ROOT);

        if (searchRole.equals("DOCTOR")) {
            DoctorEntity doctor = doctorRepo.findByUserId(userId).orElseThrow(() -> new IllegalArgumentException("Doctor not found"));
            return Map.of("userId", doctor.getUserId().toString(), "name", doctor.getName(), "role", "DOCTOR");
        }

        if (searchRole.equals("STAFF")) {
            StaffEntity staff = staffRepo.findByUserId(userId).orElseThrow(() -> new IllegalArgumentException("Staff member not found"));
            return Map.of("userId", staff.getUserId().toString(), "name", staff.getName(), "role", "STAFF");
        }

        throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
    }

    public Map<String, String> getMessagingRecipient(String role, Long profileId) {
        if (profileId == null) {
            throw new IllegalArgumentException("Invalid practitioner ID");
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
        }

        String searchRole = role.trim().toUpperCase(Locale.ROOT);

        if (searchRole.equals("DOCTOR")) {
            Optional<DoctorEntity> result = doctorRepo.findById(profileId);

            if (result.isEmpty()) {
                throw new IllegalArgumentException("Doctor not found");
            }

            return Map.of("userId", result.get().getUserId().toString());
        }

        if (searchRole.equals("STAFF")) {
            Optional<StaffEntity> result = staffRepo.findById(profileId);

            if (result.isEmpty()) {
                throw new IllegalArgumentException("Staff member not found");
            }

            return Map.of("userId", result.get().getUserId().toString());
        }

        throw new IllegalArgumentException("Role must be DOCTOR or STAFF");
    }
}
