package kth.devops.practitioner_service.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "doctors")
public class DoctorEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private Long organizationId;

    @Column(nullable = false)
    private Long locationId;

    public DoctorEntity() {
    }

    public DoctorEntity(String name, Long userId, Long organizationId, Long locationId) {
        this.name = name;
        this.userId = userId;
        this.organizationId = organizationId;
        this.locationId = locationId;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Long getUserId() { return userId; }
    public Long getOrganizationId() { return organizationId; }
    public Long getLocationId() { return locationId; }

    public void setName(String name) { this.name = name; }
    public void setUserId(Long userId) { this.userId = userId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }
    public void setLocationId(Long locationId) { this.locationId = locationId; }
}
