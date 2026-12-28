
package kth.devops.patient_service.controller;

import kth.devops.patient_service.entity.PatientEntity;
import kth.devops.patient_service.entity.ConditionEntity;
import kth.devops.patient_service.entity.ObservationEntity;
import kth.devops.patient_service.entity.EncounterEntity;
import kth.devops.patient_service.service.PatientService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "http://localhost:5173")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping
    public List<PatientEntity> getPatients() {
        return patientService.getPatients();
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchPatients(@RequestParam(required = false) String name, @RequestParam(required = false) String gender, @RequestParam(required = false) String birthDate) {
        try {
            return ResponseEntity.ok(patientService.searchPatients(name, gender, birthDate));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<PatientEntity> getPatientByUserId(@PathVariable Long userId) {
        try {
            return ResponseEntity.ok(patientService.getPatientByUserId(userId));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientEntity> getPatientById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(patientService.getPatientById(id));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<?> createPatient(@RequestBody CreatePatientRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("Request body is required");
            }

            PatientEntity patient = patientService.createPatient(request.name(), request.gender(), request.birthDate(), request.userId());

            return ResponseEntity.status(HttpStatus.CREATED).body(patient);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/{id}/conditions")
    public ResponseEntity<?> addCondition(@PathVariable Long id, @RequestBody CreateConditionRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("Request body is required");
            }

            ConditionEntity condition = patientService.addCondition(id, request.encounterId(), request.diagnosedByUserId(), request.name(), request.description(), request.status());

            return ResponseEntity.status(HttpStatus.CREATED).body(condition);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{id}/conditions")
    public ResponseEntity<?> getConditions(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(patientService.getConditions(id));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/observations")
    public ResponseEntity<?> addObservation(@PathVariable Long id, @RequestBody CreateObservationRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("Request body is required");
            }

            ObservationEntity observation = patientService.addObservation(id, request.encounterId(), request.createdByUserId(), request.content());

            return ResponseEntity.status(HttpStatus.CREATED).body(observation);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{id}/observations")
    public ResponseEntity<?> getObservations(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(patientService.getObservations(id));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/encounters")
    public ResponseEntity<?> addEncounter(@PathVariable Long id, @RequestBody CreateEncounterRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("Request body is required");
            }

            EncounterEntity encounter = patientService.addEncounter(id, request.organizationId(), request.locationId(), request.createdByUserId(), request.encounterDate(), request.reason());

            return ResponseEntity.status(HttpStatus.CREATED).body(encounter);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{id}/encounters")
    public ResponseEntity<?> getEncounters(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(patientService.getEncounters(id));
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    public record CreatePatientRequest(String name, String gender, String birthDate, Long userId) { }

    public record CreateConditionRequest(Long encounterId, Long diagnosedByUserId, String name, String description, String status) { }

    public record CreateObservationRequest(Long encounterId, Long createdByUserId, String content) { }

    public record CreateEncounterRequest(Long organizationId, Long locationId, Long createdByUserId, LocalDateTime encounterDate, String reason) { }
}
