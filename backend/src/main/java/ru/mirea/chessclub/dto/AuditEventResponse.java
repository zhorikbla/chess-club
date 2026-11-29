package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.AuditEventEntity;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditEventResponse(
        Long id,
        String eventType,
        String entityType,
        UUID entityId,
        String actorName,
        String actorEmail,
        UUID correlationId,
        String description,
        OffsetDateTime occurredAt
) {
    public static AuditEventResponse from(AuditEventEntity event) {
        return new AuditEventResponse(
                event.getId(),
                event.getEventType(),
                event.getEntityType(),
                event.getEntityPublicId(),
                event.getUser() == null ? null : event.getUser().getFullName(),
                event.getUser() == null ? null : event.getUser().getEmail(),
                event.getCorrelationId(),
                event.getDescription(),
                event.getOccurredAt()
        );
    }
}
