package kth.devops.messaging_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conversations")
public class ConversationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long patientUserId;

    @Column(nullable = false)
    private String patientName;

    @Column(nullable = false)
    private Long recipientUserId;

    @Column(nullable = false)
    private String recipientUsername;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected ConversationEntity() {
    }

    public ConversationEntity(Long patientUserId, String patientName, Long recipientUserId, String recipientUsername, String subject) {
        this.patientUserId = patientUserId;
        this.patientName = patientName;
        this.recipientUserId = recipientUserId;
        this.recipientUsername = recipientUsername;
        this.subject = subject;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getPatientUserId() { return patientUserId; }
    public String getPatientName() { return patientName; }
    public Long getRecipientUserId() { return recipientUserId; }
    public String getRecipientUsername() { return recipientUsername; }
    public String getSubject() { return subject; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
