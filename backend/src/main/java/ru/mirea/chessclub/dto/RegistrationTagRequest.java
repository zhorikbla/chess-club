package ru.mirea.chessclub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistrationTagRequest(
        @NotBlank
        @Size(max = 40)
        String tag
) {
}
