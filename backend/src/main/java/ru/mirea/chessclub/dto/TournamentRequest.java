package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.TimeControl;
import ru.mirea.chessclub.domain.TournamentStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TournamentRequest(
        @NotBlank
        @Size(max = 150)
        String title,

        @NotNull
        TimeControl timeControl,

        @NotNull
        LocalDate startDate,

        @NotNull
        LocalDate endDate,

        @NotNull
        @Min(2)
        @Max(500)
        Integer maxParticipants,

        @Min(0)
        @Max(3500)
        Integer minRating,

        @Min(0)
        @Max(3500)
        Integer maxRating,

        @NotNull
        TournamentStatus status
) {
}
