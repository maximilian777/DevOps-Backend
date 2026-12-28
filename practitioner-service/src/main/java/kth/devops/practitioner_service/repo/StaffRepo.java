package kth.devops.practitioner_service.repo;

import kth.devops.practitioner_service.entity.StaffEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffRepo extends JpaRepository<StaffEntity, Long> {
    List<StaffEntity> findByNameContainingIgnoreCase(String name);
    Optional<StaffEntity> findByUserId(Long userId);
}
