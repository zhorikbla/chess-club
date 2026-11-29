package ru.mirea.chessclub.dto;

import jakarta.validation.constraints.NotNull;

public record RegistrationArchiveRequest(
        @NotNull Boolean archived
) {
}
