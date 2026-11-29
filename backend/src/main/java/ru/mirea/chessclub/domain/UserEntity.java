package ru.mirea.chessclub.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClubRole role;

    @Column(nullable = false)
    private Integer rating;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private OffsetDateTime lockedUntil;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Column(name = "role", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Set<AccessRole> accessRoles = new HashSet<>();

    protected UserEntity() {
        // Пустой конструктор нужен JPA.
    }

    public UserEntity(
            String fullName,
            String email,
            ClubRole role,
            int rating,
            String passwordHash,
            Set<AccessRole> accessRoles
    ) {
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.rating = rating;
        this.passwordHash = passwordHash;
        this.active = true;
        this.mustChangePassword = true;
        this.accessRoles.addAll(accessRoles);
    }

    @PrePersist
    private void beforeInsert() {
        if (publicId == null) {
            publicId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public ClubRole getRole() {
        return role;
    }

    public Integer getRating() {
        return rating;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public Set<AccessRole> getAccessRoles() {
        return Set.copyOf(accessRoles);
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public void updateByAdministrator(
            String fullName,
            String email,
            ClubRole role,
            int rating,
            Set<AccessRole> accessRoles,
            boolean active
    ) {
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.rating = rating;
        this.accessRoles.clear();
        this.accessRoles.addAll(accessRoles);
        this.active = active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isLoginLocked(OffsetDateTime now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public void clearExpiredLoginLock(OffsetDateTime now) {
        if (lockedUntil != null && !lockedUntil.isAfter(now)) {
            failedLoginAttempts = 0;
            lockedUntil = null;
        }
    }

    public void recordFailedLogin(
            OffsetDateTime now,
            int maxAttempts,
            long lockMinutes
    ) {
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plusMinutes(lockMinutes);
        }
    }

    public void resetLoginFailures() {
        failedLoginAttempts = 0;
        lockedUntil = null;
    }
}
