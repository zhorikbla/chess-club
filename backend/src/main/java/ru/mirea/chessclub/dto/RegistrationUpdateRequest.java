package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.RegistrationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

public record RegistrationUpdateRequest(
        UUID playerId,
        UUID tournamentId,
        @NotNull RegistrationStatus status,
        @NotNull @PositiveOrZero Integer version
) {
}
