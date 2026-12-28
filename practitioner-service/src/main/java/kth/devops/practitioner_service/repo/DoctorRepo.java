package kth.devops.practitioner_service.repo;

import kth.devops.practitioner_service.entity.DoctorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepo extends JpaRepository<DoctorEntity, Long> {
    List<DoctorEntity> findByNameContainingIgnoreCase(String name);
    Optional<DoctorEntity> findByUserId(Long userId);
}
