
package kth.devops.patient_service.service;

import kth.devops.patient_service.entity.PatientEntity;
import kth.devops.patient_service.entity.ConditionEntity;
import kth.devops.patient_service.entity.ObservationEntity;
import kth.devops.patient_service.entity.EncounterEntity;

import kth.devops.patient_service.repo.PatientRepo;
import kth.devops.patient_service.repo.ConditionRepo;
import kth.devops.patient_service.repo.ObservationRepo;
import kth.devops.patient_service.repo.EncounterRepo;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class PatientService {

    private final PatientRepo patientRepo;
    private final ConditionRepo conditionRepo;
    private final ObservationRepo observationRepo;
    private final EncounterRepo encounterRepo;

    public PatientService(PatientRepo patientRepo, ConditionRepo conditionRepo, ObservationRepo observationRepo, EncounterRepo encounterRepo) {
        this.patientRepo = patientRepo;
        this.conditionRepo = conditionRepo;
        this.observationRepo = observationRepo;
        this.encounterRepo = encounterRepo;
    }

    public PatientEntity createPatient(String name, String gender, String birthDate, Long userId) {
        if (name == null || name.isBlank() || gender == null || gender.isBlank() || birthDate == null || birthDate.isBlank() || userId == null) {
            throw new IllegalArgumentException("Please fill in all fields");
        }

        String normalizedName = name.trim();
        String normalizedGender = gender.trim().toLowerCase(Locale.ROOT);

        if (!normalizedGender.equals("male") && !normalizedGender.equals("female")) {
            throw new IllegalArgumentException("Invalid sex");
        }

        LocalDate parsedBirthDate;

        try {
            parsedBirthDate = LocalDate.parse(birthDate);
        }
        catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date of birth. Use YYYY-MM-DD");
        }

        if (patientRepo.findByUserId(userId).isPresent()) {
            throw new IllegalArgumentException("A patient profile already exists for this user");
        }

        PatientEntity patient = new PatientEntity(normalizedName, normalizedGender, parsedBirthDate, userId);

        return patientRepo.save(patient);
    }

    public List<PatientEntity> getPatients() {
        return patientRepo.findAll();
    }

    public PatientEntity getPatientById(Long id) {
        Optional<PatientEntity> patient = patientRepo.findById(id);

        if (patient.isEmpty()) {
            throw new IllegalArgumentException("Patient not found");
        }

        return patient.get();
    }

    public PatientEntity getPatientByUserId(Long userId) {
        Optional<PatientEntity> patient = patientRepo.findByUserId(userId);

        if (patient.isEmpty()) {
            throw new IllegalArgumentException("Patient profile not found");
        }

        return patient.get();
    }

    public List<PatientEntity> searchPatients(String name, String gender, String birthDate) {
        String searchName = null;
        String searchGender = null;

        if (name != null && !name.isBlank()) {
            searchName = name.trim();
        }

        if (gender != null && !gender.isBlank()) {
            searchGender = gender.trim().toLowerCase(Locale.ROOT);
        }

        LocalDate searchBirthDate = null;

        if (birthDate != null && !birthDate.isBlank()) {
            try {
                searchBirthDate = LocalDate.parse(birthDate);
            }
            catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Invalid date of birth. Use YYYY-MM-DD");
            }
        }

        if (searchGender != null && !searchGender.equals("male") && !searchGender.equals("female")) {
            throw new IllegalArgumentException("Gender must be male or female");
        }

        return patientRepo.searchPatients(searchName, searchGender, searchBirthDate);
    }

    public ConditionEntity addCondition(Long patientId, Long encounterId, Long diagnosedByUserId, String name, String description, String status) {
        getPatientById(patientId);

        if (diagnosedByUserId == null) {
            throw new IllegalArgumentException("Diagnosing user is required");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Condition name cannot be empty");
        }

        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Condition status is required");
        }

        if (encounterId != null) {
            validateEncounter(patientId, encounterId);
        }

        ConditionEntity condition = new ConditionEntity(patientId, encounterId, diagnosedByUserId, name.trim(), description, status.trim());

        return conditionRepo.save(condition);
    }

    public List<ConditionEntity> getConditions(Long patientId) {
        getPatientById(patientId);
        return conditionRepo.findByPatientId(patientId);
    }

    public ObservationEntity addObservation(Long patientId, Long encounterId, Long createdByUserId, String content) {
        getPatientById(patientId);

        if (createdByUserId == null) {
            throw new IllegalArgumentException("Creating user is required");
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Observation content cannot be empty");
        }

        if (encounterId != null) {
            validateEncounter(patientId, encounterId);
        }

        ObservationEntity observation = new ObservationEntity(patientId, encounterId, createdByUserId, content.trim());

        return observationRepo.save(observation);
    }

    public List<ObservationEntity> getObservations(Long patientId) {
        getPatientById(patientId);
        return observationRepo.findByPatientId(patientId);
    }

    public EncounterEntity addEncounter(Long patientId, Long organizationId, Long locationId, Long createdByUserId, LocalDateTime encounterDate, String reason) {
        getPatientById(patientId);

        if (organizationId == null || locationId == null || createdByUserId == null || encounterDate == null) {
            throw new IllegalArgumentException("Please fill in all required fields");
        }

        EncounterEntity encounter = new EncounterEntity(patientId, organizationId, locationId, createdByUserId, encounterDate, reason);

        return encounterRepo.save(encounter);
    }

    public List<EncounterEntity> getEncounters(Long patientId) {
        getPatientById(patientId);
        return encounterRepo.findByPatientId(patientId);
    }

    private void validateEncounter(Long patientId, Long encounterId) {
        Optional<EncounterEntity> encounter = encounterRepo.findById(encounterId);

        if (encounter.isEmpty() || !encounter.get().getPatientId().equals(patientId)) {
            throw new IllegalArgumentException("Encounter not found for this patient");
        }
    }
}
