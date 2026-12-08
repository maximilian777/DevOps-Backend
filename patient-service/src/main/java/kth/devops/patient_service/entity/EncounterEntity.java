package kth.devops.patient_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "encounters")
public class EncounterEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "patient_id", nullable = false)
    private Long patientId;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "location_id", nullable = false)
    private Long locationId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "encounter_date", nullable = false)
    private LocalDateTime encounterDate;

    @Column(length = 1000)
    private String reason;

    protected EncounterEntity() {
    }

    public EncounterEntity(Long patientId, Long organizationId, Long locationId, Long createdByUserId, LocalDateTime encounterDate, String reason) {
        this.patientId = patientId;
        this.organizationId = organizationId;
        this.locationId = locationId;
        this.createdByUserId = createdByUserId;
        this.encounterDate = encounterDate;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Long getLocationId() {
        return locationId;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public LocalDateTime getEncounterDate() {
        return encounterDate;
    }

    public String getReason() {
        return reason;
    }
}
