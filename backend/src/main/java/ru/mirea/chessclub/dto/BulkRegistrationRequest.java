package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.BulkRegistrationAction;
import ru.mirea.chessclub.domain.RegistrationStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record BulkRegistrationRequest(
        @NotEmpty @Size(max = 100) Set<UUID> registrationIds,
        @NotNull BulkRegistrationAction action,
        RegistrationStatus status,
        @Size(max = 40) String tag
) {
}
