package kth.devops.practitioner_service.repo;

import kth.devops.practitioner_service.entity.LocationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepo extends JpaRepository<LocationEntity, Long> {
}
