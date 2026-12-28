package kth.devops.user_service.controller;

import kth.devops.user_service.entity.UserEntity;
import kth.devops.user_service.entity.UserRole;
import kth.devops.user_service.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:5173")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<?> createAccount(@RequestBody(required = false) CreateAccountRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body("Registration request cannot be empty");
        }

        if (request.userRole() == UserRole.PATIENT) {
            return ResponseEntity.badRequest().body("Use the patient registration endpoint.");
        }

        try {
            UserEntity user = userService.createAccount(request.username(), request.password(), request.userRole());

            return ResponseEntity.status(HttpStatus.CREATED).body(new AccountResponse(user.getId(), user.getUsername(), user.getUserRole()));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{userId}")
    public ResponseEntity<?> getAccount(@PathVariable Long userId) {
        try {
            UserEntity user = userService.getAccount(userId);

            return ResponseEntity.ok(new AccountResponse(user.getId(), user.getUsername(), user.getUserRole()));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/patient")
    public ResponseEntity<?> createPatientAccount(@RequestBody(required = false) PatientRegistrationRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body("Registration request cannot be empty");
        }

        try {
            String response = userService.createPatientAccount(request.username(), request.password(), request.patientName(), request.gender(), request.birthDate());

            return ResponseEntity.ok(response);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) LoginRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body("Login request cannot be empty");
        }

        try {
            UserEntity user = userService.login(request.username(), request.password());
            Long patientId = null;

            if (user.getUserRole() == UserRole.PATIENT) {
                patientId = userService.getPatientId(user.getId());
            }

            return ResponseEntity.ok(new LoginResponse(user.getId(), user.getUsername(), user.getUserRole(), patientId));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    public record CreateAccountRequest(String username, String password, UserRole userRole) {}

    public record PatientRegistrationRequest(String username, String password, String patientName, String gender, String birthDate) {}

    public record LoginRequest(String username, String password) {}

    public record AccountResponse(Long userId, String username, UserRole userRole) {}

    public record LoginResponse(Long userId, String username, UserRole userRole, Long patientId) {}
}
