package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.RegistrationStatus;
import jakarta.validation.constraints.NotNull;

public record RegistrationStatusRequest(
        @NotNull RegistrationStatus status
) {
}
