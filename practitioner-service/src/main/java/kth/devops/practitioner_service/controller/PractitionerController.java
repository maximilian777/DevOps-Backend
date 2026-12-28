package kth.devops.practitioner_service.controller;

import kth.devops.practitioner_service.service.PractitionerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/doctors")
@CrossOrigin(origins = "http://localhost:5173")
public class PractitionerController {

    private final PractitionerService practitionerService;

    public PractitionerController(PractitionerService practitionerService) {
        this.practitionerService = practitionerService;
    }

    @GetMapping("/organizations")
    public List<Map<String, Object>> getOrganizations() {
        return practitionerService.getOrganizations();
    }

    @GetMapping("/locations")
    public List<Map<String, Object>> getLocations() {
        return practitionerService.getLocations();
    }

    @GetMapping("/search")
    public List<Map<String, Object>> searchPractitioners(@RequestParam(required = false) String name, @RequestParam String role) {
        return practitionerService.searchPractitioners(name, role);
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerPractitioner(@RequestBody(required = false) DoctorRegistrationRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body("Registration request cannot be empty");
        }

        try {
            String result = practitionerService.registerPractitioner(request.username(), request.password(), request.userRole(), request.practitionerName(), request.organizationId(), request.locationId());

            return ResponseEntity.ok(result);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/messaging-recipient/user/{userId}")
    public ResponseEntity<?> getMessagingRecipientByUserId(@PathVariable Long userId, @RequestParam String role) {
        try {
            return ResponseEntity.ok(practitionerService.getMessagingRecipientByUserId(userId, role));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/messaging-recipient/{role}/{profileId}")
    public ResponseEntity<?> getMessagingRecipient(@PathVariable String role, @PathVariable Long profileId) {
        try {
            return ResponseEntity.ok(practitionerService.getMessagingRecipient(role, profileId));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    public record DoctorRegistrationRequest(String username, String password, String userRole, String practitionerName, Long organizationId, Long locationId) {}
}
