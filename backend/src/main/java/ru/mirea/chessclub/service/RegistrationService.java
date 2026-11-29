package ru.mirea.chessclub.service;

import ru.mirea.chessclub.domain.ClubRole;
import ru.mirea.chessclub.domain.BulkTagAction;
import ru.mirea.chessclub.domain.BulkRegistrationAction;
import ru.mirea.chessclub.domain.RegistrationEntity;
import ru.mirea.chessclub.domain.RegistrationNoteEntity;
import ru.mirea.chessclub.domain.RegistrationStatus;
import ru.mirea.chessclub.domain.TournamentEntity;
import ru.mirea.chessclub.domain.TournamentStatus;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.RegistrationCreateRequest;
import ru.mirea.chessclub.dto.RegistrationArchiveRequest;
import ru.mirea.chessclub.dto.BulkTagRequest;
import ru.mirea.chessclub.dto.BulkTagResponse;
import ru.mirea.chessclub.dto.BulkTagResultItem;
import ru.mirea.chessclub.dto.RegistrationResponse;
import ru.mirea.chessclub.dto.RegistrationNoteRequest;
import ru.mirea.chessclub.dto.RegistrationNoteResponse;
import ru.mirea.chessclub.dto.RegistrationStatusRequest;
import ru.mirea.chessclub.dto.RegistrationTagRequest;
import ru.mirea.chessclub.dto.RegistrationUpdateRequest;
import ru.mirea.chessclub.dto.BulkRegistrationRequest;
import ru.mirea.chessclub.repository.RegistrationRepository;
import ru.mirea.chessclub.repository.RegistrationNoteRepository;
import ru.mirea.chessclub.repository.TournamentRepository;
import ru.mirea.chessclub.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RegistrationService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(
                    RegistrationStatus.PENDING,
                    RegistrationStatus.CONFIRMED
            );

    private final RegistrationRepository registrationRepository;
    private final RegistrationNoteRepository registrationNoteRepository;
    private final TournamentRepository tournamentRepository;
    private final UserRepository userRepository;
    private final AuditEventService auditEventService;

    public RegistrationService(
            RegistrationRepository registrationRepository,
            RegistrationNoteRepository registrationNoteRepository,
            TournamentRepository tournamentRepository,
            UserRepository userRepository,
            AuditEventService auditEventService
    ) {
        this.registrationRepository = registrationRepository;
        this.registrationNoteRepository = registrationNoteRepository;
        this.tournamentRepository = tournamentRepository;
        this.userRepository = userRepository;
        this.auditEventService = auditEventService;
    }

    @Transactional(readOnly = true)
    public Page<RegistrationResponse> findActive(Pageable pageable) {
        return registrationRepository
                .findByArchivedFalse(pageable)
                .map(RegistrationResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<RegistrationResponse> findForAdmin(
            RegistrationStatus status,
            Boolean archived,
            Boolean ratingEligible,
            UUID tournamentId,
            Integer minRating,
            Integer maxRating,
            String search,
            String tag,
            Pageable pageable
    ) {
        return registrationRepository.search(
                        null,
                        status,
                        archived,
                        ratingEligible,
                        tournamentId,
                        minRating,
                        maxRating,
                        normalizeSearch(search),
                        normalizeTag(tag),
                        pageable
                )
                .map(RegistrationResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<RegistrationResponse> findMine(
            UserEntity user,
            RegistrationStatus status,
            boolean includeArchived,
            Boolean ratingEligible,
            UUID tournamentId,
            Integer minRating,
            Integer maxRating,
            String search,
            String tag,
            Pageable pageable
    ) {
        Boolean archived = includeArchived ? null : false;
        return registrationRepository.search(
                        user.getId(),
                        status,
                        archived,
                        ratingEligible,
                        tournamentId,
                        minRating,
                        maxRating,
                        normalizeSearch(search),
                        normalizeTag(tag),
                        pageable
                )
                .map(RegistrationResponse::from);
    }

    @Transactional(readOnly = true)
    public RegistrationResponse findByPublicId(UUID publicId) {
        return RegistrationResponse.from(findRegistration(publicId));
    }

    @Transactional
    public RegistrationResponse update(
            UUID publicId,
            ru.mirea.chessclub.dto.RegistrationUpdateRequest request,
            UserEntity actor
    ) {
        RegistrationEntity registration = findRegistration(publicId);
        if (registration.isArchived()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Сначала восстановите заявку из архива"
            );
        }
        if (!registration.getVersion().equals(request.version())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Заявка уже изменена другим пользователем; обновите данные"
            );
        }
        UserEntity player = registration.getUser();
        if (request.playerId() != null) {
            player = userRepository.findByPublicId(request.playerId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Игрок не найден"
                    ));
        }
        TournamentEntity tournament = registration.getTournament();
        if (request.tournamentId() != null) {
            tournament = tournamentRepository.findByPublicId(request.tournamentId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Турнир не найден"
                    ));
        }
        boolean eligible = (tournament.getMinRating() == null
                    || player.getRating() >= tournament.getMinRating())
                && (tournament.getMaxRating() == null
                    || player.getRating() <= tournament.getMaxRating());
        if (!canTransition(registration.getStatus(), request.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Недопустимый переход статуса заявки"
            );
        }
        if (isActiveStatus(request.status())
                && registrationRepository.existsActiveDuplicate(
                        player.getId(), tournament.getId(), ACTIVE_STATUSES,
                        registration.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "У игрока уже есть активная заявка на этот турнир"
            );
        }
        registration.updateDetails(player, tournament, request.status(), eligible);
        RegistrationEntity saved = registrationRepository.save(registration);
        auditEventService.record(actor, "REGISTRATION_UPDATED", "REGISTRATION",
                saved.getPublicId(), "Обновлены данные заявки " + saved.getRegistrationCode());
        return RegistrationResponse.from(saved);
    }

    @Transactional
    public RegistrationResponse archive(UUID publicId, UserEntity actor) {
        return setArchived(publicId, new RegistrationArchiveRequest(true), actor);
    }

    @Transactional
    public RegistrationResponse restore(UUID publicId, UserEntity actor) {
        return setArchived(publicId, new RegistrationArchiveRequest(false), actor);
    }

    @Transactional
    public RegistrationResponse changeStatus(
            UUID publicId,
            RegistrationStatusRequest request,
            UserEntity actor
    ) {
        RegistrationEntity registration = findRegistration(publicId);
        if (registration.isArchived()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Сначала восстановите заявку из архива"
            );
        }

        RegistrationStatus current = registration.getStatus();
        RegistrationStatus next = request.status();
        if (!canTransition(current, next)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Недопустимый переход статуса заявки"
            );
        }

        if (isActiveStatus(next)
                && registrationRepository.existsActiveDuplicate(
                        registration.getUser().getId(),
                        registration.getTournament().getId(),
                        ACTIVE_STATUSES,
                        registration.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "У игрока уже есть активная заявка на этот турнир"
            );
        }

        if (current != next) {
            registration.changeStatus(next);
            auditEventService.record(
                    actor,
                    "REGISTRATION_STATUS_CHANGED",
                    "REGISTRATION",
                    registration.getPublicId(),
                    "Статус изменён с " + current + " на " + next
            );
        }
        return RegistrationResponse.from(
                registrationRepository.save(registration)
        );
    }

    @Transactional
    public RegistrationResponse setArchived(
            UUID publicId,
            RegistrationArchiveRequest request,
            UserEntity actor
    ) {
        RegistrationEntity registration = findRegistration(publicId);
        if (request.archived()
                && (registration.getStatus() == RegistrationStatus.PENDING
                    || registration.getStatus() == RegistrationStatus.CONFIRMED)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Перед архивацией завершите заявку: отклоните или отмените её"
            );
        }
        if (registration.isArchived() != request.archived()) {
            registration.setArchived(request.archived());
            auditEventService.record(
                    actor,
                    request.archived()
                            ? "REGISTRATION_ARCHIVED"
                            : "REGISTRATION_RESTORED",
                    "REGISTRATION",
                    registration.getPublicId(),
                    request.archived()
                            ? "Заявка перемещена в архив"
                            : "Заявка восстановлена из архива"
            );
        }
        return RegistrationResponse.from(
                registrationRepository.save(registration)
        );
    }

    @Transactional
    public void deleteArchived(UUID publicId, UserEntity actor) {
        RegistrationEntity registration = registrationRepository
                .findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Заявка не найдена"
                ));
        if (!registration.isArchived()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Физически удалить можно только заявку из архива"
            );
        }
        auditEventService.record(
                actor,
                "REGISTRATION_DELETED",
                "REGISTRATION",
                registration.getPublicId(),
                "Заявка окончательно удалена"
        );
        registrationRepository.delete(registration);
    }

    @Transactional
    public RegistrationResponse create(
            UserEntity player,
            RegistrationCreateRequest request
    ) {
        if (player.getRole() != ClubRole.PLAYER || !player.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Подать заявку может только активный игрок"
            );
        }

        TournamentEntity tournament = tournamentRepository
                .findByPublicId(request.tournamentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Турнир не найден"
                ));

        if (!tournament.isActive()
                || tournament.getStatus()
                        != TournamentStatus.REGISTRATION_OPEN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Регистрация на этот турнир закрыта"
            );
        }

        if (!tournament.getStartDate().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Турнир уже начался"
            );
        }

        int rating = player.getRating();

        boolean ratingEligible =
                (tournament.getMinRating() == null
                        || rating >= tournament.getMinRating())
                && (tournament.getMaxRating() == null
                        || rating <= tournament.getMaxRating());

        if (!ratingEligible) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Рейтинг игрока не подходит для турнира"
            );
        }

        boolean duplicate = registrationRepository
                .existsByUser_IdAndTournament_IdAndArchivedFalseAndStatusIn(
                        player.getId(),
                        tournament.getId(),
                        ACTIVE_STATUSES
                );

        if (duplicate) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Активная заявка на этот турнир уже существует"
            );
        }

        long activeCount = registrationRepository
                .countByTournament_IdAndArchivedFalseAndStatusIn(
                        tournament.getId(),
                        ACTIVE_STATUSES
                );

        if (activeCount >= tournament.getMaxParticipants()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "В турнире закончились места"
            );
        }

        RegistrationEntity registration = new RegistrationEntity(
                player,
                tournament,
                ratingEligible
        );

        RegistrationEntity saved = registrationRepository.save(registration);
        auditEventService.record(
                player,
                "REGISTRATION_CREATED",
                "REGISTRATION",
                saved.getPublicId(),
                "Создана заявка на турнир " + tournament.getTitle()
        );
        return RegistrationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RegistrationNoteResponse> findNotes(UUID registrationPublicId) {
        findRegistration(registrationPublicId);
        return registrationNoteRepository
                .findByRegistration_PublicIdOrderByPinnedDescCreatedAtDesc(
                        registrationPublicId
                )
                .stream()
                .map(RegistrationNoteResponse::from)
                .toList();
    }

    @Transactional
    public RegistrationNoteResponse createNote(
            UUID registrationPublicId,
            RegistrationNoteRequest request,
            UserEntity actor
    ) {
        RegistrationEntity registration = findRegistration(registrationPublicId);
        RegistrationNoteEntity note = new RegistrationNoteEntity(
                registration,
                actor,
                request.body().trim(),
                request.pinned()
        );
        RegistrationNoteEntity saved = registrationNoteRepository.save(note);
        auditEventService.record(
                actor,
                "REGISTRATION_NOTE_CREATED",
                "REGISTRATION_NOTE",
                saved.getPublicId(),
                "Добавлена заметка к заявке " + registration.getRegistrationCode()
        );
        return RegistrationNoteResponse.from(saved);
    }

    @Transactional
    public RegistrationNoteResponse updateNote(
            UUID registrationPublicId,
            UUID notePublicId,
            RegistrationNoteRequest request,
            UserEntity actor
    ) {
        RegistrationNoteEntity note = findNote(registrationPublicId, notePublicId);
        note.update(request.body().trim(), request.pinned());
        auditEventService.record(
                actor,
                "REGISTRATION_NOTE_UPDATED",
                "REGISTRATION_NOTE",
                note.getPublicId(),
                "Изменена заметка к заявке "
                        + note.getRegistration().getRegistrationCode()
        );
        return RegistrationNoteResponse.from(
                registrationNoteRepository.save(note)
        );
    }

    @Transactional
    public void deleteNote(
            UUID registrationPublicId,
            UUID notePublicId,
            UserEntity actor
    ) {
        RegistrationNoteEntity note = findNote(registrationPublicId, notePublicId);
        auditEventService.record(
                actor,
                "REGISTRATION_NOTE_DELETED",
                "REGISTRATION_NOTE",
                note.getPublicId(),
                "Удалена заметка к заявке "
                        + note.getRegistration().getRegistrationCode()
        );
        registrationNoteRepository.delete(note);
    }

    @Transactional
    public Set<String> addTag(
            UUID registrationPublicId,
            RegistrationTagRequest request,
            UserEntity actor
    ) {
        RegistrationEntity registration = findRegistration(registrationPublicId);
        String tag = normalizeTag(request.tag());
        if (registration.addTag(tag)) {
            registrationRepository.save(registration);
            auditEventService.record(
                    actor,
                    "REGISTRATION_TAG_ADDED",
                    "REGISTRATION",
                    registration.getPublicId(),
                    "Добавлен тег " + tag
            );
        }
        return registration.getTags();
    }

    @Transactional
    public Set<String> removeTag(
            UUID registrationPublicId,
            String rawTag,
            UserEntity actor
    ) {
        RegistrationEntity registration = findRegistration(registrationPublicId);
        String tag = normalizeTag(rawTag);
        if (registration.removeTag(tag)) {
            registrationRepository.save(registration);
            auditEventService.record(
                    actor,
                    "REGISTRATION_TAG_REMOVED",
                    "REGISTRATION",
                    registration.getPublicId(),
                    "Удалён тег " + tag
            );
        }
        return registration.getTags();
    }

    @Transactional
    public BulkTagResponse bulkUpdateTags(
            BulkTagRequest request,
            UserEntity actor
    ) {
        String tag = normalizeTag(request.tag());
        List<BulkTagResultItem> results = new ArrayList<>();
        int successCount = 0;

        for (UUID registrationId : request.registrationIds()) {
            try {
                RegistrationEntity registration = findRegistration(registrationId);
                boolean changed = request.action() == BulkTagAction.ADD
                        ? registration.addTag(tag)
                        : registration.removeTag(tag);

                if (changed) {
                    registrationRepository.save(registration);
                    auditEventService.record(
                            actor,
                            request.action() == BulkTagAction.ADD
                                    ? "REGISTRATION_TAG_ADDED"
                                    : "REGISTRATION_TAG_REMOVED",
                            "REGISTRATION",
                            registration.getPublicId(),
                            (request.action() == BulkTagAction.ADD
                                    ? "Добавлен тег "
                                    : "Удалён тег ") + tag
                    );
                }

                results.add(new BulkTagResultItem(
                        registrationId,
                        true,
                        changed ? "Тег обновлён" : "Изменений нет"
                ));
                successCount++;
            } catch (ResponseStatusException exception) {
                results.add(new BulkTagResultItem(
                        registrationId,
                        false,
                        exception.getReason()
                ));
            }
        }

        return new BulkTagResponse(
                successCount,
                results.size() - successCount,
                results
        );
    }

    @Transactional
    public BulkTagResponse bulkUpdate(
            BulkRegistrationRequest request,
            UserEntity actor
    ) {
        List<BulkTagResultItem> results = new ArrayList<>();
        int successCount = 0;
        for (UUID id : request.registrationIds()) {
            try {
                switch (request.action()) {
                    case ARCHIVE -> archive(id, actor);
                    case RESTORE -> restore(id, actor);
                    case CHANGE_STATUS -> {
                        if (request.status() == null) {
                            throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Для смены статуса укажите status"
                            );
                        }
                        changeStatus(id,
                                new RegistrationStatusRequest(request.status()), actor);
                    }
                    case ADD_TAG -> {
                        if (request.tag() == null || request.tag().isBlank()) {
                            throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Для добавления тега укажите tag"
                            );
                        }
                        addTag(id, new RegistrationTagRequest(request.tag()), actor);
                    }
                    case REMOVE_TAG -> {
                        if (request.tag() == null || request.tag().isBlank()) {
                            throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Для удаления тега укажите tag"
                            );
                        }
                        removeTag(id, request.tag(), actor);
                    }
                }
                results.add(new BulkTagResultItem(id, true, "Операция выполнена"));
                successCount++;
            } catch (ResponseStatusException exception) {
                results.add(new BulkTagResultItem(id, false, exception.getReason()));
            }
        }
        return new BulkTagResponse(successCount, results.size() - successCount, results);
    }

    private RegistrationEntity findRegistration(UUID publicId) {
        return registrationRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Заявка не найдена"
                ));
    }

    private boolean canTransition(RegistrationStatus current, RegistrationStatus next) {
        return current == next
                || (current == RegistrationStatus.PENDING
                && List.of(RegistrationStatus.CONFIRMED,
                        RegistrationStatus.REJECTED,
                        RegistrationStatus.CANCELLED).contains(next))
                || (current == RegistrationStatus.CONFIRMED
                && next == RegistrationStatus.CANCELLED);
    }

    private boolean isActiveStatus(RegistrationStatus status) {
        return status == RegistrationStatus.PENDING
                || status == RegistrationStatus.CONFIRMED;
    }

    private RegistrationNoteEntity findNote(
            UUID registrationPublicId,
            UUID notePublicId
    ) {
        return registrationNoteRepository
                .findByPublicIdAndRegistration_PublicId(
                        notePublicId,
                        registrationPublicId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Заметка не найдена для указанной заявки"
                ));
    }

    private String normalizeSearch(String search) {
        if (search == null || search.isBlank()) {
            return "";
        }
        return search.trim();
    }

    private String normalizeTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return null;
        }
        return tag.trim().toLowerCase(Locale.ROOT);
    }
}
