package ru.mirea.chessclub.dto;

import java.util.UUID;

public record TemporaryPasswordResponse(
        UUID userId,
        String temporaryPassword,
        boolean mustChangePassword
) {
}
