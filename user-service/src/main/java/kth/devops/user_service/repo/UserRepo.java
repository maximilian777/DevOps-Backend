package kth.devops.user_service.repo;

import kth.devops.user_service.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepo extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUsername(String username);
    Optional<UserEntity> findByKeycloakId(String keycloakId);
    boolean existsByUsername(String username);
}
