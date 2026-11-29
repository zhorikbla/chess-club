package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.BulkTagAction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record BulkTagRequest(
        @NotEmpty
        @Size(max = 100)
        Set<UUID> registrationIds,

        @NotBlank
        @Size(max = 40)
        String tag,

        @NotNull
        BulkTagAction action
) {
}
