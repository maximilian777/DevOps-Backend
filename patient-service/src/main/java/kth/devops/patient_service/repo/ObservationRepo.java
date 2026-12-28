package kth.devops.patient_service.repo;

import kth.devops.patient_service.entity.ObservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObservationRepo extends JpaRepository<ObservationEntity, Long> {

    List<ObservationEntity> findByPatientId(Long patientId);
}
