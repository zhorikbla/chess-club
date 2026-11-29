package ru.mirea.chessclub.service;

import ru.mirea.chessclub.domain.CsvImportMode;
import ru.mirea.chessclub.domain.RegistrationEntity;
import ru.mirea.chessclub.domain.RegistrationStatus;
import ru.mirea.chessclub.domain.TournamentEntity;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.CsvImportApplyResponse;
import ru.mirea.chessclub.dto.CsvImportPreviewResponse;
import ru.mirea.chessclub.dto.CsvImportRowResult;
import ru.mirea.chessclub.dto.RegistrationResponse;
import ru.mirea.chessclub.repository.RegistrationRepository;
import ru.mirea.chessclub.repository.TournamentRepository;
import ru.mirea.chessclub.repository.UserRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RegistrationCsvService {

    private static final List<String> HEADERS = List.of(
            "registrationCode", "playerId", "tournamentId", "status", "archived",
            "ratingEligible", "registeredAt", "updatedAt", "tags"
    );

    private final RegistrationRepository registrations;
    private final UserRepository users;
    private final TournamentRepository tournaments;
    private final RegistrationService registrationService;
    private final AuditEventService audit;

    public RegistrationCsvService(
            RegistrationRepository registrations,
            UserRepository users,
            TournamentRepository tournaments,
            RegistrationService registrationService,
            AuditEventService audit
    ) {
        this.registrations = registrations;
        this.users = users;
        this.tournaments = tournaments;
        this.registrationService = registrationService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public String exportFiltered(
            RegistrationStatus status,
            Boolean archived,
            Boolean ratingEligible,
            UUID tournamentId,
            Integer minRating,
            Integer maxRating,
            String search,
            String tag
    ) {
        StringWriter output = new StringWriter();
        try (CSVPrinter printer = new CSVPrinter(output,
                CSVFormat.DEFAULT.builder().setHeader(HEADERS.toArray(String[]::new)).build())) {
            int pageNumber = 0;
            Page<RegistrationResponse> page;
            do {
                page = registrationService.findForAdmin(
                        status, archived, ratingEligible, tournamentId,
                        minRating, maxRating, search, tag,
                        PageRequest.of(pageNumber++, 500,
                                Sort.by(Sort.Order.desc("registeredAt")))
                );
                for (RegistrationResponse row : page.getContent()) {
                    printer.printRecord(
                            row.code(), row.playerId(), row.tournamentId(),
                            row.status(), row.archived(), row.ratingEligible(),
                            row.registeredAt(), row.updatedAt(), String.join("|", row.tags())
                    );
                }
            } while (page.hasNext());
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось сформировать CSV", exception);
        }
        return "\uFEFF" + output;
    }

    @Transactional(readOnly = true)
    public CsvImportPreviewResponse preview(byte[] bytes, CsvImportMode mode) {
        ParsedBatch batch = parse(bytes, mode);
        return new CsvImportPreviewResponse(
                batch.rows().size(),
                batch.results().size() - batch.rows().size(),
                batch.results()
        );
    }

    @Transactional
    public CsvImportApplyResponse apply(
            byte[] bytes,
            CsvImportMode mode,
            UserEntity actor
    ) {
        ParsedBatch batch = parse(bytes, mode);
        int created = 0;
        int updated = 0;
        List<CsvImportRowResult> results = new ArrayList<>(batch.results().stream()
                .filter(result -> !result.valid()).toList());

        for (ImportRow row : batch.rows()) {
            RegistrationEntity registration = registrations
                    .findByRegistrationCodeIgnoreCase(row.code()).orElse(null);
            boolean isNew = registration == null;
            if (isNew) {
                registration = new RegistrationEntity(
                        row.player(), row.tournament(), row.ratingEligible()
                );
                registration.setImportedCode(row.code());
            }
            registration.updateImportedDetails(
                    row.player(), row.tournament(), row.status(), row.archived(),
                    row.ratingEligible(), row.tags()
            );
            RegistrationEntity saved = registrations.save(registration);
            audit.record(actor,
                    isNew ? "REGISTRATION_CSV_CREATED" : "REGISTRATION_CSV_UPDATED",
                    "REGISTRATION", saved.getPublicId(),
                    "Импортирована заявка " + saved.getRegistrationCode());
            if (isNew) created++; else updated++;
            results.add(new CsvImportRowResult(row.number(), true,
                    isNew ? "Создано" : "Обновлено"));
        }
        results.sort(java.util.Comparator.comparingInt(CsvImportRowResult::row));
        return new CsvImportApplyResponse(created, updated,
                (int) results.stream().filter(item -> !item.valid()).count(), results);
    }

    private ParsedBatch parse(byte[] bytes, CsvImportMode mode) {
        if (bytes == null || bytes.length == 0 || bytes.length > 5_000_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "CSV пустой или превышает лимит 5 МБ");
        }
        List<ImportRow> rows = new ArrayList<>();
        List<CsvImportRowResult> results = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();
        Set<String> activePairs = new HashSet<>();
        try (CSVParser parser = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).build()
                .parse(new StringReader(new String(bytes, StandardCharsets.UTF_8)
                        .replaceFirst("^\\uFEFF", "")))) {
            if (!parser.getHeaderMap().keySet().containsAll(HEADERS)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "CSV должен содержать столбцы: " + String.join(", ", HEADERS));
            }
            for (CSVRecord record : parser) {
                int rowNumber = Math.toIntExact(record.getRecordNumber()) + 1;
                try {
                    String code = record.get("registrationCode").trim();
                    if (code.isBlank() || code.length() > 30) {
                        throw new IllegalArgumentException("Некорректный registrationCode");
                    }
                    if (!seenCodes.add(code.toLowerCase(Locale.ROOT))) {
                        throw new IllegalArgumentException("Код повторяется в CSV");
                    }
                    RegistrationEntity existing = registrations
                            .findByRegistrationCodeIgnoreCase(code).orElse(null);
                    if (existing != null && mode == CsvImportMode.NEW_ONLY) {
                        throw new IllegalArgumentException("Такой код уже существует");
                    }
                    UUID playerId = UUID.fromString(record.get("playerId").trim());
                    UUID tournamentId = UUID.fromString(record.get("tournamentId").trim());
                    UserEntity player = users.findByPublicId(playerId).orElseThrow(
                            () -> new IllegalArgumentException("Игрок не найден"));
                    TournamentEntity tournament = tournaments.findByPublicId(tournamentId)
                            .orElseThrow(() -> new IllegalArgumentException("Турнир не найден"));
                    RegistrationStatus status = RegistrationStatus.valueOf(
                            record.get("status").trim().toUpperCase(Locale.ROOT));
                    String archivedValue = record.get("archived").trim();
                    if (!archivedValue.equalsIgnoreCase("true")
                            && !archivedValue.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException("archived должен быть true или false");
                    }
                    String eligibleValue = record.get("ratingEligible").trim();
                    if (!eligibleValue.equalsIgnoreCase("true")
                            && !eligibleValue.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException("ratingEligible должен быть true или false");
                    }
                    boolean archived = Boolean.parseBoolean(archivedValue);
                    Set<String> tags = new HashSet<>();
                    String rawTags = record.get("tags").trim();
                    if (!rawTags.isBlank()) {
                        for (String rawTag : rawTags.split("\\|")) {
                            String tag = rawTag.trim().toLowerCase(Locale.ROOT);
                            if (!tag.isBlank() && tag.length() <= 40) tags.add(tag);
                        }
                    }
                    boolean eligible = (tournament.getMinRating() == null
                            || player.getRating() >= tournament.getMinRating())
                            && (tournament.getMaxRating() == null
                            || player.getRating() <= tournament.getMaxRating());
                    if (!archived && (status == RegistrationStatus.PENDING
                            || status == RegistrationStatus.CONFIRMED)) {
                        String pair = player.getId() + ":" + tournament.getId();
                        if (!activePairs.add(pair)) {
                            throw new IllegalArgumentException(
                                    "В CSV уже есть активная заявка этого игрока на турнир");
                        }
                        if (registrations.existsActiveDuplicate(
                                player.getId(), tournament.getId(),
                                List.of(RegistrationStatus.PENDING,
                                        RegistrationStatus.CONFIRMED),
                                existing == null ? null : existing.getId())) {
                            throw new IllegalArgumentException(
                                    "У игрока уже есть активная заявка на этот турнир");
                        }
                    }
                    rows.add(new ImportRow(rowNumber, code, player, tournament,
                            status, archived, eligible, tags));
                    results.add(new CsvImportRowResult(rowNumber, true, "Строка корректна"));
                } catch (RuntimeException exception) {
                    results.add(new CsvImportRowResult(rowNumber, false,
                            exception.getMessage() == null ? "Некорректная строка" : exception.getMessage()));
                }
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Не удалось прочитать CSV файл");
        }
        return new ParsedBatch(rows, results);
    }

    private record ImportRow(
            int number, String code, UserEntity player, TournamentEntity tournament,
            RegistrationStatus status, boolean archived, boolean ratingEligible,
            Set<String> tags
    ) { }

    private record ParsedBatch(
            List<ImportRow> rows,
            List<CsvImportRowResult> results
    ) { }
}
