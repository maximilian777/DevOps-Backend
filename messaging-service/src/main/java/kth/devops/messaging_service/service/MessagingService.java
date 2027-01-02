package kth.devops.messaging_service.service;

import kth.devops.messaging_service.entity.ConversationEntity;
import kth.devops.messaging_service.entity.MessageEntity;
import kth.devops.messaging_service.repository.ConversationRepository;
import kth.devops.messaging_service.repository.MessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MessagingService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ServiceClients serviceClients;

    public MessagingService(ConversationRepository conversationRepository, MessageRepository messageRepository, ServiceClients serviceClients) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.serviceClients = serviceClients;
    }

    @Transactional
    public Long createConversation(Long patientUserId, Long recipientUserId, String subject, String content, String authorization) {
        if (patientUserId == null || recipientUserId == null) {
            throw new IllegalArgumentException("User IDs are required.");
        }
        requireCurrentUser(patientUserId, authorization);
        if (subject == null || subject.isBlank() || content == null || content.isBlank()) {
            throw new IllegalArgumentException("Subject and message are required.");
        }

        ServiceClients.AccountResponse patientAccount = serviceClients.getAccount(patientUserId, authorization);
        ServiceClients.AccountResponse recipientAccount = serviceClients.getAccount(recipientUserId, authorization);

        if (!"PATIENT".equals(patientAccount.userRole())) {
            throw new IllegalArgumentException("Only patients can start conversations.");
        }
        if (!"DOCTOR".equals(recipientAccount.userRole()) && !"STAFF".equals(recipientAccount.userRole())) {
            throw new IllegalArgumentException("Recipient must be a doctor or staff member.");
        }

        ServiceClients.PatientResponse patient = serviceClients.getPatient(patientUserId, authorization);
        serviceClients.getPractitioner(recipientUserId, recipientAccount.userRole(), authorization);

        ConversationEntity conversation = conversationRepository.save(new ConversationEntity(patientUserId, patient.name(), recipientUserId, recipientAccount.username(), subject.trim()));
        messageRepository.save(new MessageEntity(conversation.getId(), patientUserId, patientAccount.username(), content.trim()));
        return conversation.getId();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getConversations(Long userId, String authorization) {
        requireCurrentUser(userId, authorization);
        ServiceClients.AccountResponse account = serviceClients.getAccount(userId, authorization);
        List<ConversationEntity> conversations;

        if ("PATIENT".equals(account.userRole())) {
            conversations = conversationRepository.findByPatientUserIdOrderByCreatedAtDesc(userId);
        }
        else if ("DOCTOR".equals(account.userRole()) || "STAFF".equals(account.userRole())) {
            conversations = conversationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId);
        }
        else {
            throw new IllegalArgumentException("Invalid user role.");
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (ConversationEntity conversation : conversations) {
            result.add(Map.of(
                    "id", conversation.getId(),
                    "subject", conversation.getSubject(),
                    "createdAt", conversation.getCreatedAt(),
                    "patientName", conversation.getPatientName(),
                    "patientUserId", conversation.getPatientUserId(),
                    "recipientUserId", conversation.getRecipientUserId(),
                    "recipientUsername", conversation.getRecipientUsername()));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMessages(Long userId, Long conversationId, String authorization) {
        requireCurrentUser(userId, authorization);
        serviceClients.getAccount(userId, authorization);
        ConversationEntity conversation = getConversation(conversationId);
        checkAccess(userId, conversation);

        List<Map<String, Object>> result = new ArrayList<>();
        for (MessageEntity message : messageRepository.findByConversationIdOrderBySentAtAsc(conversationId)) {
            result.add(Map.of(
                    "id", message.getId(),
                    "senderId", message.getSenderId(),
                    "senderUsername", message.getSenderUsername(),
                    "content", message.getContent(),
                    "sentAt", message.getSentAt()));
        }
        return result;
    }

    @Transactional
    public void sendMessage(Long userId, Long conversationId, String content, String authorization) {
        requireCurrentUser(userId, authorization);
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }

        ServiceClients.AccountResponse sender = serviceClients.getAccount(userId, authorization);
        ConversationEntity conversation = getConversation(conversationId);
        checkAccess(userId, conversation);
        messageRepository.save(new MessageEntity(conversationId, userId, sender.username(), content.trim()));
    }

    private void requireCurrentUser(Long requestedUserId, String authorization) {
        ServiceClients.AccountResponse authenticatedAccount = serviceClients.getCurrentAccount(authorization);
        if (authenticatedAccount.userId() == null || !authenticatedAccount.userId().equals(requestedUserId)) {
            throw new IllegalArgumentException("The requested user does not match the authenticated account.");
        }
    }

    private ConversationEntity getConversation(Long conversationId) {
        if (conversationId == null) {
            throw new IllegalArgumentException("Conversation ID is required.");
        }
        return conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found."));
    }

    private void checkAccess(Long userId, ConversationEntity conversation) {
        boolean isPatient = conversation.getPatientUserId().equals(userId);
        boolean isRecipient = conversation.getRecipientUserId().equals(userId);
        if (!isPatient && !isRecipient) {
            throw new IllegalArgumentException("You do not have access to this conversation.");
        }
    }
}
