package kth.devops.patient_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "observations")
public class ObservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "encounter_id")
    private Long encounterId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    protected ObservationEntity() {
    }

    public ObservationEntity(Long patientId, Long encounterId, Long createdByUserId, String content) {
        this.patientId = patientId;
        this.encounterId = encounterId;
        this.createdByUserId = createdByUserId;
        this.content = content;
        this.recordedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public Long getEncounterId() { return encounterId; }
    public Long getCreatedByUserId() { return createdByUserId; }
    public String getContent() { return content; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
}
