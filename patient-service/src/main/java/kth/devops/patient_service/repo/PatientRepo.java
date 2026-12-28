package kth.devops.patient_service.repo;

import kth.devops.patient_service.entity.PatientEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.time.LocalDate;

public interface PatientRepo extends JpaRepository<PatientEntity, Long> {

    Optional<PatientEntity> findByUserId(Long userId);

    List<PatientEntity> findByNameContainingIgnoreCase(String name);

    @Query("SELECT p FROM PatientEntity p WHERE " +
            "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
            "(:gender IS NULL OR LOWER(p.gender) = LOWER(:gender)) AND " +
            "(:birthDate IS NULL OR p.dateOfBirth = :birthDate)")
    List<PatientEntity> searchPatients(
            @Param("name") String name,
            @Param("gender") String gender,
            @Param("birthDate") LocalDate birthDate
    );
}
