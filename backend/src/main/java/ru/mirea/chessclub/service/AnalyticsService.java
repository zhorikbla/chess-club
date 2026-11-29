package ru.mirea.chessclub.service;

import ru.mirea.chessclub.dto.AnalyticsGroup;
import ru.mirea.chessclub.dto.AnalyticsSummaryResponse;
import ru.mirea.chessclub.dto.AnalyticsTournamentGroup;
import ru.mirea.chessclub.repository.RegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnalyticsService {

    private final RegistrationRepository registrations;

    public AnalyticsService(RegistrationRepository registrations) {
        this.registrations = registrations;
    }

    @Transactional(readOnly = true)
    public AnalyticsSummaryResponse summary() {
        return new AnalyticsSummaryResponse(
                registrations.count(),
                registrations.countByArchivedFalse(),
                registrations.countByArchivedTrue(),
                registrations.countByRatingEligibleTrue(),
                registrations.averageActivePlayerRating(),
                tournaments(registrations.countGroupedByTournament()),
                groups(registrations.countGroupedByStatus()),
                groups(registrations.countGroupedByRatingEligibility())
        );
    }

    private List<AnalyticsGroup> groups(List<Object[]> rows) {
        return rows.stream()
                .map(row -> new AnalyticsGroup(
                        String.valueOf(row[0]),
                        ((Number) row[1]).longValue()
                ))
                .toList();
    }

    private List<AnalyticsTournamentGroup> tournaments(List<Object[]> rows) {
        return rows.stream()
                .map(row -> new AnalyticsTournamentGroup(
                        (java.util.UUID) row[0],
                        (String) row[1],
                        ((Number) row[2]).longValue()
                ))
                .toList();
    }
}
