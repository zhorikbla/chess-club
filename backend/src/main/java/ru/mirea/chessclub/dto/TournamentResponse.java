package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.TimeControl;
import ru.mirea.chessclub.domain.TournamentEntity;
import ru.mirea.chessclub.domain.TournamentStatus;

import java.time.LocalDate;
import java.util.UUID;

public record TournamentResponse(
        UUID id,
        String title,
        TimeControl timeControl,
        LocalDate startDate,
        LocalDate endDate,
        Integer maxParticipants,
        Integer minRating,
        Integer maxRating,
        TournamentStatus status,
        boolean active
) {
    public static TournamentResponse from(TournamentEntity tournament) {
        return new TournamentResponse(
                tournament.getPublicId(),
                tournament.getTitle(),
                tournament.getTimeControl(),
                tournament.getStartDate(),
                tournament.getEndDate(),
                tournament.getMaxParticipants(),
                tournament.getMinRating(),
                tournament.getMaxRating(),
                tournament.getStatus(),
                tournament.isActive()
        );
    }
}
