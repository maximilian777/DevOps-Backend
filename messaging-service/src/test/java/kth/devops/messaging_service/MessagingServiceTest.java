package kth.devops.messaging_service.service;

import kth.devops.messaging_service.entity.ConversationEntity;
import kth.devops.messaging_service.entity.MessageEntity;
import kth.devops.messaging_service.repository.ConversationRepository;
import kth.devops.messaging_service.repository.MessageRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessagingServiceTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private ServiceClients serviceClients;

    @InjectMocks
    private MessagingService messagingService;

    @Test
    void createConversationSuccessfully() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(2L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(2L, "doctor1", "DOCTOR"));

        when(serviceClients.getPatient(1L, "Bearer token"))
                .thenReturn(new ServiceClients.PatientResponse(10L, "James Johnson", 1L));

        ConversationEntity savedConversation = mock(ConversationEntity.class);
        when(savedConversation.getId()).thenReturn(20L);
        when(conversationRepository.save(any(ConversationEntity.class))).thenReturn(savedConversation);

        Long result = messagingService.createConversation(
                1L, 2L, " Appointment ", " I need an appointment ", "Bearer token"
        );

        assertEquals(20L, result);

        ArgumentCaptor<ConversationEntity> conversationCaptor =
                ArgumentCaptor.forClass(ConversationEntity.class);

        verify(conversationRepository).save(conversationCaptor.capture());

        assertEquals("James Johnson", conversationCaptor.getValue().getPatientName());
        assertEquals("doctor1", conversationCaptor.getValue().getRecipientUsername());
        assertEquals("Appointment", conversationCaptor.getValue().getSubject());

        ArgumentCaptor<MessageEntity> messageCaptor =
                ArgumentCaptor.forClass(MessageEntity.class);

        verify(messageRepository).save(messageCaptor.capture());

        assertEquals(20L, messageCaptor.getValue().getConversationId());
        assertEquals(1L, messageCaptor.getValue().getSenderId());
        assertEquals("patient1", messageCaptor.getValue().getSenderUsername());
        assertEquals("I need an appointment", messageCaptor.getValue().getContent());
    }

    @Test
    void createConversationRejectsMissingUserIds() {
        try {
            messagingService.createConversation(null, 2L, "Subject", "Message", "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("User IDs are required.", e.getMessage());
        }

        verifyNoInteractions(serviceClients, conversationRepository, messageRepository);
    }

    @Test
    void createConversationRejectsDifferentAuthenticatedUser() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(99L, "other", "PATIENT"));

        try {
            messagingService.createConversation(1L, 2L, "Subject", "Message", "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("The requested user does not match the authenticated account.", e.getMessage());
        }

        verify(serviceClients, never()).getAccount(1L, "Bearer token");
        verifyNoInteractions(conversationRepository, messageRepository);
    }

    @Test
    void createConversationRejectsEmptySubjectOrMessage() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        try {
            messagingService.createConversation(1L, 2L, " ", "Message", "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Subject and message are required.", e.getMessage());
        }

        verify(serviceClients, never()).getAccount(any(Long.class), anyString());
        verifyNoInteractions(conversationRepository, messageRepository);
    }

    @Test
    void createConversationRejectsNonPatientSender() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "doctor1", "DOCTOR"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "doctor1", "DOCTOR"));

        when(serviceClients.getAccount(2L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(2L, "doctor2", "DOCTOR"));

        try {
            messagingService.createConversation(1L, 2L, "Subject", "Message", "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Only patients can start conversations.", e.getMessage());
        }

        verifyNoInteractions(conversationRepository, messageRepository);
    }

    @Test
    void createConversationRejectsPatientAsRecipient() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(2L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(2L, "patient2", "PATIENT"));

        try {
            messagingService.createConversation(1L, 2L, "Subject", "Message", "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Recipient must be a doctor or staff member.", e.getMessage());
        }

        verifyNoInteractions(conversationRepository, messageRepository);
    }

    @Test
    void getConversationsReturnsPatientConversations() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        ConversationEntity conversation = mock(ConversationEntity.class);

        when(conversation.getId()).thenReturn(20L);
        when(conversation.getSubject()).thenReturn("Appointment");
        when(conversation.getCreatedAt()).thenReturn(LocalDateTime.now());
        when(conversation.getPatientName()).thenReturn("James Johnson");
        when(conversation.getPatientUserId()).thenReturn(1L);
        when(conversation.getRecipientUserId()).thenReturn(2L);
        when(conversation.getRecipientUsername()).thenReturn("doctor1");

        when(conversationRepository.findByPatientUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(conversation));

        List<Map<String, Object>> result =
                messagingService.getConversations(1L, "Bearer token");

        assertEquals(1, result.size());
        assertEquals("Appointment", result.get(0).get("subject"));
        assertEquals("James Johnson", result.get(0).get("patientName"));
        assertEquals(20L, result.get(0).get("id"));

        verify(conversationRepository).findByPatientUserIdOrderByCreatedAtDesc(1L);
        verify(conversationRepository, never()).findByRecipientUserIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void getConversationsReturnsDoctorConversations() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(2L, "doctor1", "DOCTOR"));

        when(serviceClients.getAccount(2L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(2L, "doctor1", "DOCTOR"));

        when(conversationRepository.findByRecipientUserIdOrderByCreatedAtDesc(2L))
                .thenReturn(List.of());

        List<Map<String, Object>> result =
                messagingService.getConversations(2L, "Bearer token");

        assertTrue(result.isEmpty());

        verify(conversationRepository).findByRecipientUserIdOrderByCreatedAtDesc(2L);
        verify(conversationRepository, never()).findByPatientUserIdOrderByCreatedAtDesc(2L);
    }

    @Test
    void getConversationsRejectsInvalidRole() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "user1", "ADMIN"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "user1", "ADMIN"));

        try {
            messagingService.getConversations(1L, "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Invalid user role.", e.getMessage());
        }

        verifyNoInteractions(conversationRepository);
    }

    @Test
    void getMessagesReturnsConversationMessages() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        ConversationEntity conversation = mock(ConversationEntity.class);

        when(conversation.getPatientUserId()).thenReturn(1L);
        when(conversation.getRecipientUserId()).thenReturn(2L);

        when(conversationRepository.findById(20L)).thenReturn(Optional.of(conversation));

        MessageEntity message = mock(MessageEntity.class);

        when(message.getId()).thenReturn(30L);
        when(message.getSenderId()).thenReturn(1L);
        when(message.getSenderUsername()).thenReturn("patient1");
        when(message.getContent()).thenReturn("Hello doctor");
        when(message.getSentAt()).thenReturn(LocalDateTime.now());

        when(messageRepository.findByConversationIdOrderBySentAtAsc(20L))
                .thenReturn(List.of(message));

        List<Map<String, Object>> result =
                messagingService.getMessages(1L, 20L, "Bearer token");

        assertEquals(1, result.size());
        assertEquals("Hello doctor", result.get(0).get("content"));
        assertEquals("patient1", result.get(0).get("senderUsername"));
        assertEquals(30L, result.get(0).get("id"));
    }

    @Test
    void getMessagesRejectsUnauthorizedUser() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(99L, "other", "PATIENT"));

        try {
            messagingService.getMessages(1L, 20L, "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("The requested user does not match the authenticated account.", e.getMessage());
        }

        verifyNoInteractions(messageRepository, conversationRepository);
    }

    @Test
    void sendMessageSuccessfully() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        when(serviceClients.getAccount(1L, "Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        ConversationEntity conversation = mock(ConversationEntity.class);

        when(conversation.getPatientUserId()).thenReturn(1L);
        when(conversation.getRecipientUserId()).thenReturn(2L);

        when(conversationRepository.findById(20L)).thenReturn(Optional.of(conversation));

        messagingService.sendMessage(1L, 20L, " Hello doctor ", "Bearer token");

        ArgumentCaptor<MessageEntity> captor =
                ArgumentCaptor.forClass(MessageEntity.class);

        verify(messageRepository).save(captor.capture());

        assertEquals(20L, captor.getValue().getConversationId());
        assertEquals(1L, captor.getValue().getSenderId());
        assertEquals("patient1", captor.getValue().getSenderUsername());
        assertEquals("Hello doctor", captor.getValue().getContent());
    }

    @Test
    void sendMessageRejectsEmptyContent() {
        when(serviceClients.getCurrentAccount("Bearer token"))
                .thenReturn(new ServiceClients.AccountResponse(1L, "patient1", "PATIENT"));

        try {
            messagingService.sendMessage(1L, 20L, " ", "Bearer token");
            fail("Expected IllegalArgumentException");
        }
        catch (IllegalArgumentException e) {
            assertEquals("Message cannot be empty.", e.getMessage());
        }

        verify(serviceClients, never()).getAccount(1L, "Bearer token");
        verifyNoInteractions(messageRepository, conversationRepository);
    }
}