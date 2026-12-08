package kth.devops.practitioner_service.repo;

import kth.devops.practitioner_service.entity.OrganizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepo extends JpaRepository<OrganizationEntity, Long> {
}
