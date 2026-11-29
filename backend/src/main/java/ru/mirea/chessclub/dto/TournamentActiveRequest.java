package ru.mirea.chessclub.dto;

import jakarta.validation.constraints.NotNull;

public record TournamentActiveRequest(
        @NotNull Boolean active
) {
}
