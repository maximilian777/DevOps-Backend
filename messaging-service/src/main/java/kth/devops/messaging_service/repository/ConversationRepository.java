package kth.devops.messaging_service.repository;

import kth.devops.messaging_service.entity.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConversationRepository extends JpaRepository<ConversationEntity, Long> {
    List<ConversationEntity> findByPatientUserIdOrderByCreatedAtDesc(Long patientUserId);
    List<ConversationEntity> findByRecipientUserIdOrderByCreatedAtDesc(Long recipientUserId);
}
