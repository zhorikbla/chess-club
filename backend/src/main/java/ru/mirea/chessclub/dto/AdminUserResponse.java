package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.AccessRole;
import ru.mirea.chessclub.domain.ClubRole;
import ru.mirea.chessclub.domain.UserEntity;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String fullName,
        String email,
        ClubRole role,
        Set<AccessRole> accessRoles,
        Integer rating,
        LocalDateTime createdAt,
        boolean active,
        boolean mustChangePassword
) {
    public static AdminUserResponse from(UserEntity user) {
        return new AdminUserResponse(
                user.getPublicId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getAccessRoles(),
                user.getRating(),
                user.getCreatedAt(),
                user.isActive(),
                user.isMustChangePassword()
        );
    }
}
