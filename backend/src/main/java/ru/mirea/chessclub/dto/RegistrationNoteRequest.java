package ru.mirea.chessclub.dto;

import jakarta.validation.constraints.NotBlank;

public record RegistrationNoteRequest(
        @NotBlank String body,
        boolean pinned
) {
}
