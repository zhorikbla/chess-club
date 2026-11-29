package ru.mirea.chessclub.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "registrations")
public class RegistrationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true)
    private UUID publicId;

    @Column(name = "registration_code", nullable = false, unique = true, length = 30)
    private String registrationCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private TournamentEntity tournament;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "is_archived", nullable = false)
    private boolean archived;

    @Column(name = "rating_eligible", nullable = false)
    private boolean ratingEligible;

    @Version
    @Column(nullable = false)
    private Integer version;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "registration_tags",
            joinColumns = @JoinColumn(name = "registration_id")
    )
    @Column(name = "tag", nullable = false, length = 40)
    private Set<String> tags = new HashSet<>();

    protected RegistrationEntity() {
        // Конструктор для JPA.
    }

    public RegistrationEntity(
            UserEntity user,
            TournamentEntity tournament,
            boolean ratingEligible
    ) {
        this.user = user;
        this.tournament = tournament;
        this.status = RegistrationStatus.PENDING;
        this.ratingEligible = ratingEligible;
        this.archived = false;
    }

    @PrePersist
    private void beforeInsert() {
        if (publicId == null) {
            publicId = UUID.randomUUID();
        }
        if (registrationCode == null) {
            registrationCode = "REG-" + publicId.toString()
                    .substring(0, 8)
                    .toUpperCase();
        }
        if (registeredAt == null) {
            registeredAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = OffsetDateTime.now();
        }
    }

    @PreUpdate
    private void beforeUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getRegistrationCode() {
        return registrationCode;
    }

    public UserEntity getUser() {
        return user;
    }

    public TournamentEntity getTournament() {
        return tournament;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public boolean isArchived() {
        return archived;
    }

    public boolean isRatingEligible() {
        return ratingEligible;
    }

    public Integer getVersion() {
        return version;
    }

    public Set<String> getTags() {
        return Set.copyOf(tags);
    }

    public void updateDetails(
            UserEntity user,
            TournamentEntity tournament,
            RegistrationStatus status,
            boolean ratingEligible
    ) {
        this.user = user;
        this.tournament = tournament;
        this.status = status;
        this.ratingEligible = ratingEligible;
    }

    public void setImportedCode(String registrationCode) {
        this.registrationCode = registrationCode;
    }

    public void updateImportedDetails(
            UserEntity user,
            TournamentEntity tournament,
            RegistrationStatus status,
            boolean archived,
            boolean ratingEligible,
            Set<String> importedTags
    ) {
        this.user = user;
        this.tournament = tournament;
        this.status = status;
        this.archived = archived;
        this.ratingEligible = ratingEligible;
        this.tags.clear();
        this.tags.addAll(importedTags);
    }

    public boolean addTag(String tag) {
        boolean changed = tags.add(tag);
        if (changed) updatedAt = OffsetDateTime.now();
        return changed;
    }

    public boolean removeTag(String tag) {
        boolean changed = tags.remove(tag);
        if (changed) updatedAt = OffsetDateTime.now();
        return changed;
    }

    public void changeStatus(RegistrationStatus status) {
        this.status = status;
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }
}
