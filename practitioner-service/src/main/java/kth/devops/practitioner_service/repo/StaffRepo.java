package kth.devops.practitioner_service.repo;

import kth.devops.practitioner_service.entity.StaffEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffRepo extends JpaRepository<StaffEntity, Long> {
    List<StaffEntity> findByNameContainingIgnoreCase(String name);
}
