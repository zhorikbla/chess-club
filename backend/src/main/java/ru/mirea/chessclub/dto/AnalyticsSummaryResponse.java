package ru.mirea.chessclub.dto;

import java.util.List;

public record AnalyticsSummaryResponse(
        long total,
        long active,
        long archived,
        long ratingEligible,
        Double averagePlayerRating,
        List<AnalyticsTournamentGroup> byTournament,
        List<AnalyticsGroup> byStatus,
        List<AnalyticsGroup> byRatingEligibility
) {
}
