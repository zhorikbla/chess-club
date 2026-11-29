package ru.mirea.chessclub.service;

import ru.mirea.chessclub.domain.TournamentEntity;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.TournamentActiveRequest;
import ru.mirea.chessclub.dto.TournamentRequest;
import ru.mirea.chessclub.dto.TournamentResponse;
import ru.mirea.chessclub.repository.TournamentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final AuditEventService auditEventService;

    public TournamentService(
            TournamentRepository tournamentRepository,
            AuditEventService auditEventService
    ) {
        this.tournamentRepository = tournamentRepository;
        this.auditEventService = auditEventService;
    }

    @Transactional(readOnly = true)
    public Page<TournamentResponse> findAll(Pageable pageable) {
        return tournamentRepository.findAll(pageable)
                .map(TournamentResponse::from);
    }

    @Transactional(readOnly = true)
    public TournamentResponse findByPublicId(UUID publicId) {
        return TournamentResponse.from(findTournament(publicId));
    }

    @Transactional
    public TournamentResponse create(
            TournamentRequest request,
            UserEntity actor
    ) {
        validate(request);

        TournamentEntity tournament = new TournamentEntity(
                request.title().trim(),
                request.timeControl(),
                request.startDate(),
                request.endDate(),
                request.maxParticipants(),
                request.minRating(),
                request.maxRating(),
                request.status()
        );

        TournamentEntity saved = tournamentRepository.save(tournament);
        auditEventService.record(
                actor,
                "TOURNAMENT_CREATED",
                "TOURNAMENT",
                saved.getPublicId(),
                "Создан турнир " + saved.getTitle()
        );
        return TournamentResponse.from(saved);
    }

    @Transactional
    public TournamentResponse update(
            UUID publicId,
            TournamentRequest request,
            UserEntity actor
    ) {
        validate(request);
        TournamentEntity tournament = findTournament(publicId);
        tournament.updateDetails(
                request.title().trim(),
                request.timeControl(),
                request.startDate(),
                request.endDate(),
                request.maxParticipants(),
                request.minRating(),
                request.maxRating(),
                request.status()
        );

        auditEventService.record(
                actor,
                "TOURNAMENT_UPDATED",
                "TOURNAMENT",
                tournament.getPublicId(),
                "Изменены данные турнира " + tournament.getTitle()
        );

        return TournamentResponse.from(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse setActive(
            UUID publicId,
            TournamentActiveRequest request,
            UserEntity actor
    ) {
        TournamentEntity tournament = findTournament(publicId);
        boolean wasActive = tournament.isActive();
        tournament.setActive(request.active());
        if (wasActive != request.active()) {
            auditEventService.record(
                    actor,
                    request.active()
                            ? "TOURNAMENT_ENABLED"
                            : "TOURNAMENT_DISABLED",
                    "TOURNAMENT",
                    tournament.getPublicId(),
                    request.active()
                            ? "Турнир включён"
                            : "Турнир отключён"
            );
        }
        return TournamentResponse.from(tournamentRepository.save(tournament));
    }

    private TournamentEntity findTournament(UUID publicId) {
        return tournamentRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Турнир не найден"
                ));
    }

    private void validate(TournamentRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Дата окончания не может быть раньше даты начала"
            );
        }

        if (request.minRating() != null
                && request.maxRating() != null
                && request.minRating() > request.maxRating()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Минимальный рейтинг не может превышать максимальный"
            );
        }
    }
}
