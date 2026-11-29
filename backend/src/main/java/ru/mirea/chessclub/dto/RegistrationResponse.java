package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.RegistrationEntity;
import ru.mirea.chessclub.domain.RegistrationStatus;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record RegistrationResponse(
        UUID id,
        String code,
        UUID playerId,
        String playerName,
        Integer playerRating,
        UUID tournamentId,
        String tournamentTitle,
        RegistrationStatus status,
        LocalDateTime registeredAt,
        OffsetDateTime updatedAt,
        boolean archived,
        boolean ratingEligible,
        Integer version,
        Set<String> tags
) {
    public static RegistrationResponse from(
            RegistrationEntity registration
    ) {
        return new RegistrationResponse(
                registration.getPublicId(),
                registration.getRegistrationCode(),
                registration.getUser().getPublicId(),
                registration.getUser().getFullName(),
                registration.getUser().getRating(),
                registration.getTournament().getPublicId(),
                registration.getTournament().getTitle(),
                registration.getStatus(),
                registration.getRegisteredAt(),
                registration.getUpdatedAt(),
                registration.isArchived(),
                registration.isRatingEligible(),
                registration.getVersion(),
                registration.getTags()
        );
    }
}
