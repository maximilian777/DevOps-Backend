package kth.devops.messaging_service.repository;

import kth.devops.messaging_service.entity.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MessageRepository extends JpaRepository<MessageEntity, Long> {
    List<MessageEntity> findByConversationIdOrderBySentAtAsc(Long conversationId);
}
