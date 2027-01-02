package kth.devops.user_service.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = true)
    private String password;

    @Column(name = "keycloak_id", unique = true)
    private String keycloakId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole userRole;

    public UserEntity() { }

    public UserEntity(String username, String password, UserRole userRole, String keycloakId) {
        this.username = username;
        this.password = password;
        this.userRole = userRole;
        this.keycloakId = keycloakId;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getKeycloakId() { return keycloakId; }
    public UserRole getUserRole() { return userRole; }
    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
    public void setKeycloakId(String keycloakId) { this.keycloakId = keycloakId; }
    public void setUserRole(UserRole userRole) { this.userRole = userRole; }
}
