package ru.mirea.chessclub.dto;

import java.util.UUID;

public record AnalyticsTournamentGroup(UUID tournamentId, String title, long count) {
}
