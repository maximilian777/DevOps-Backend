package kth.devops.patient_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conditions")
public class ConditionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "encounter_id")
    private Long encounterId;

    @Column(name = "diagnosed_by_user_id", nullable = false)
    private Long diagnosedByUserId;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String status;

    @Column(name = "diagnosed_at", nullable = false)
    private LocalDateTime diagnosedAt;

    protected ConditionEntity() {
    }

    public ConditionEntity(Long patientId, Long encounterId, Long diagnosedByUserId, String name, String description, String status) {
        this.patientId = patientId;
        this.encounterId = encounterId;
        this.diagnosedByUserId = diagnosedByUserId;
        this.name = name;
        this.description = description;
        this.status = status;
        this.diagnosedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public Long getEncounterId() { return encounterId; }
    public Long getDiagnosedByUserId() { return diagnosedByUserId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public LocalDateTime getDiagnosedAt() { return diagnosedAt; }
}
