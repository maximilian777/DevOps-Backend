package kth.devops.patient_service.service;

import kth.devops.patient_service.entity.PatientEntity;
import kth.devops.patient_service.repo.PatientRepo;
import kth.devops.patient_service.repo.ConditionRepo;
import kth.devops.patient_service.repo.ObservationRepo;
import kth.devops.patient_service.repo.EncounterRepo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepo patientRepo;

    @Mock
    private ConditionRepo conditionRepo;

    @Mock
    private ObservationRepo observationRepo;

    @Mock
    private EncounterRepo encounterRepo;

    @InjectMocks
    private PatientService patientService;

    @Test
    void createPatientSuccessfully() {
        PatientEntity patient = new PatientEntity("James Johnson", "male", LocalDate.of(1990, 1, 1), 5L);

        when(patientRepo.findByUserId(5L)).thenReturn(Optional.empty());
        when(patientRepo.save(any(PatientEntity.class))).thenReturn(patient);

        PatientEntity result = patientService.createPatient(" James Johnson ", " MALE ", "1990-01-01", 5L);

        assertSame(patient, result);

        ArgumentCaptor<PatientEntity> captor = ArgumentCaptor.forClass(PatientEntity.class);
        verify(patientRepo).save(captor.capture());

        assertEquals("James Johnson", captor.getValue().getName());
        assertEquals("male", captor.getValue().getGender());
        assertEquals(LocalDate.of(1990, 1, 1), captor.getValue().getDateOfBirth());
        assertEquals(5L, captor.getValue().getUserId());
    }

    @Test
    void createPatientRejectsMissingFields() {
        try {
            patientService.createPatient(null, "male", "1990-01-01", 5L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Please fill in all fields", e.getMessage());
        }

        verifyNoInteractions(patientRepo, conditionRepo, observationRepo, encounterRepo);
    }

    @Test
    void createPatientRejectsInvalidGender() {
        try {
            patientService.createPatient("James Johnson", "other", "1990-01-01", 5L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Invalid sex", e.getMessage());
        }

        verifyNoInteractions(patientRepo);
    }

    @Test
    void createPatientRejectsInvalidBirthDate() {
        try {
            patientService.createPatient("James Johnson", "male", "01-01-1990", 5L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Invalid date of birth. Use YYYY-MM-DD", e.getMessage());
        }

        verifyNoInteractions(patientRepo);
    }

    @Test
    void createPatientRejectsExistingProfile() {
        PatientEntity existingPatient = new PatientEntity("James Johnson", "male", LocalDate.of(1990, 1, 1), 5L);

        when(patientRepo.findByUserId(5L)).thenReturn(Optional.of(existingPatient));

        try {
            patientService.createPatient("James Johnson", "male", "1990-01-01", 5L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("A patient profile already exists for this user", e.getMessage());
        }

        verify(patientRepo, never()).save(any(PatientEntity.class));
    }

    @Test
    void getPatientsReturnsAllPatients() {
        List<PatientEntity> patients = new ArrayList<>();
        patients.add(new PatientEntity("James Johnson", "male", LocalDate.of(1990, 1, 1), 5L));
        patients.add(new PatientEntity("Anna Smith", "female", LocalDate.of(1995, 5, 10), 6L));

        when(patientRepo.findAll()).thenReturn(patients);

        List<PatientEntity> result = patientService.getPatients();

        assertEquals(2, result.size());
        assertEquals("James Johnson", result.get(0).getName());
        assertEquals("Anna Smith", result.get(1).getName());
    }

    @Test
    void getPatientByIdReturnsExistingPatient() {
        PatientEntity patient = new PatientEntity("James Johnson", "male", LocalDate.of(1990, 1, 1), 5L);

        when(patientRepo.findById(1L)).thenReturn(Optional.of(patient));

        PatientEntity result = patientService.getPatientById(1L);

        assertSame(patient, result);
        verify(patientRepo).findById(1L);
    }

    @Test
    void getPatientByIdRejectsUnknownPatient() {
        when(patientRepo.findById(99L)).thenReturn(Optional.empty());

        try {
            patientService.getPatientById(99L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Patient not found", e.getMessage());
        }
    }

    @Test
    void getPatientByUserIdReturnsExistingPatient() {
        PatientEntity patient = new PatientEntity("James Johnson", "male", LocalDate.of(1990, 1, 1), 5L);

        when(patientRepo.findByUserId(5L)).thenReturn(Optional.of(patient));

        PatientEntity result = patientService.getPatientByUserId(5L);

        assertSame(patient, result);
    }

    @Test
    void getPatientByUserIdRejectsUnknownPatient() {
        when(patientRepo.findByUserId(99L)).thenReturn(Optional.empty());

        try {
            patientService.getPatientByUserId(99L);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Patient profile not found", e.getMessage());
        }
    }

    @Test
    void searchPatientsNormalizesSearchFields() {
        List<PatientEntity> patients = new ArrayList<>();
        patients.add(new PatientEntity("James Johnson", "male", LocalDate.of(1990, 1, 1), 5L));

        when(patientRepo.searchPatients("James", "male", LocalDate.of(1990, 1, 1))).thenReturn(patients);

        List<PatientEntity> result = patientService.searchPatients(" James ", " MALE ", "1990-01-01");

        assertEquals(1, result.size());
        assertEquals("James Johnson", result.get(0).getName());

        verify(patientRepo).searchPatients("James", "male", LocalDate.of(1990, 1, 1));
    }

    @Test
    void searchPatientsRejectsInvalidGender() {
        try {
            patientService.searchPatients("James", "other", null);
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Gender must be male or female", e.getMessage());
        }

        verifyNoInteractions(patientRepo);
    }

    @Test
    void searchPatientsRejectsInvalidBirthDate() {
        try {
            patientService.searchPatients("James", null, "invalid-date");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Invalid date of birth. Use YYYY-MM-DD", e.getMessage());
        }

        verifyNoInteractions(patientRepo);
    }
}