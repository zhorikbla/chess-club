package ru.mirea.chessclub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
public class AuditEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    @Column(name = "entity_type", nullable = false, length = 40)
    private String entityType;

    @Column(name = "entity_public_id")
    private UUID entityPublicId;

    @Column(name = "correlation_id", nullable = false)
    private UUID correlationId;

    @Column(length = 500)
    private String description;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    protected AuditEventEntity() {
        // JPA requires a no-argument constructor.
    }

    public AuditEventEntity(
            UserEntity user,
            String eventType,
            String entityType,
            UUID entityPublicId,
            UUID correlationId,
            String description
    ) {
        this.user = user;
        this.eventType = eventType;
        this.entityType = entityType;
        this.entityPublicId = entityPublicId;
        this.correlationId = correlationId;
        this.description = description;
    }

    @PrePersist
    private void beforeInsert() {
        if (occurredAt == null) {
            occurredAt = OffsetDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getEventType() {
        return eventType;
    }

    public String getEntityType() {
        return entityType;
    }

    public UUID getEntityPublicId() {
        return entityPublicId;
    }

    public UUID getCorrelationId() {
        return correlationId;
    }

    public String getDescription() {
        return description;
    }

    public OffsetDateTime getOccurredAt() {
        return occurredAt;
    }
}
