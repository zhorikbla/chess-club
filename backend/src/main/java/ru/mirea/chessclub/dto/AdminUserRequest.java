package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.AccessRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AdminUserRequest(
        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotNull
        @Min(0)
        @Max(3500)
        Integer rating,

        @NotEmpty
        Set<AccessRole> accessRoles,

        @NotNull
        Boolean active
) {
}
