package ru.mirea.chessclub.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RegistrationCreateRequest(
        @NotNull UUID tournamentId
) {
}