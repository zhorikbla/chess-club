package ru.mirea.chessclub.dto;

public record ChangePasswordResponse(
        String accessToken,
        String tokenType,
        boolean mustChangePassword
) {
}
