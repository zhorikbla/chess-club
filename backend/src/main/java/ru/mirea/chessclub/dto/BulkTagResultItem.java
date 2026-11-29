package ru.mirea.chessclub.dto;

import java.util.UUID;

public record BulkTagResultItem(
        UUID registrationId,
        boolean success,
        String message
) {
}
