package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.AccessRole;
import ru.mirea.chessclub.domain.ClubRole;

import java.util.Set;
import java.util.UUID;

public record CurrentUserResponse(
        UUID id,
        String fullName,
        String email,
        ClubRole clubRole,
        Set<AccessRole> accessRoles,
        Integer rating,
        boolean mustChangePassword
) {
}