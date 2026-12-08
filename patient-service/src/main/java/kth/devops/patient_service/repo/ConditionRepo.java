package kth.devops.patient_service.repo;

import kth.devops.patient_service.entity.ConditionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConditionRepo extends JpaRepository<ConditionEntity, Long> {

    List<ConditionEntity> findByPatientId(Long patientId);

    List<ConditionEntity> findByNameContainingIgnoreCase(String name);
}
