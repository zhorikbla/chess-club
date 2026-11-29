package ru.mirea.chessclub.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        boolean mustChangePassword
) {
}
