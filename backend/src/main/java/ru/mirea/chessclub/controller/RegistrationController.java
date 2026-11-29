package ru.mirea.chessclub.controller;

import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.domain.RegistrationStatus;
import ru.mirea.chessclub.dto.RegistrationArchiveRequest;
import ru.mirea.chessclub.dto.BulkTagRequest;
import ru.mirea.chessclub.dto.BulkRegistrationRequest;
import ru.mirea.chessclub.domain.CsvImportMode;
import ru.mirea.chessclub.dto.CsvImportApplyResponse;
import ru.mirea.chessclub.dto.CsvImportPreviewResponse;
import ru.mirea.chessclub.dto.BulkTagResponse;
import ru.mirea.chessclub.dto.RegistrationCreateRequest;
import ru.mirea.chessclub.dto.RegistrationNoteRequest;
import ru.mirea.chessclub.dto.RegistrationNoteResponse;
import ru.mirea.chessclub.dto.RegistrationResponse;
import ru.mirea.chessclub.dto.RegistrationStatusRequest;
import ru.mirea.chessclub.dto.RegistrationTagRequest;
import ru.mirea.chessclub.dto.RegistrationUpdateRequest;
import ru.mirea.chessclub.service.RegistrationService;
import ru.mirea.chessclub.service.RegistrationCsvService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.UUID;
import java.util.List;
import java.util.Set;

@RestController
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;
    private final RegistrationCsvService csvService;

    public RegistrationController(
            RegistrationService registrationService,
            RegistrationCsvService csvService
    ) {
        this.registrationService = registrationService;
        this.csvService = csvService;
    }

    @GetMapping
    public Page<RegistrationResponse> getRegistrations(
            @RequestParam(required = false) RegistrationStatus status,
            @RequestParam(required = false) Boolean archived,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) UUID tournamentId,
            @RequestParam(required = false) Boolean ratingEligible,
            @RequestParam(required = false) Integer minRating,
            @RequestParam(required = false) Integer maxRating,
            @PageableDefault(
                    size = 20,
                    sort = "registeredAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {
        validateFilters(minRating, maxRating, pageable);
        return registrationService.findForAdmin(
                status,
                archived,
                ratingEligible,
                tournamentId,
                minRating,
                maxRating,
                search,
                tag,
                pageable
        );
    }

    @GetMapping("/mine")
    public Page<RegistrationResponse> getMyRegistrations(
            @AuthenticationPrincipal UserEntity currentUser,
            @RequestParam(required = false) RegistrationStatus status,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) UUID tournamentId,
            @RequestParam(required = false) Boolean ratingEligible,
            @RequestParam(required = false) Integer minRating,
            @RequestParam(required = false) Integer maxRating,
            @PageableDefault(
                    size = 20,
                    sort = "registeredAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {
        validateFilters(minRating, maxRating, pageable);
        return registrationService.findMine(
                currentUser,
                status,
                includeArchived,
                ratingEligible,
                tournamentId,
                minRating,
                maxRating,
                search,
                tag,
                pageable
        );
    }

    @GetMapping("/{publicId}")
    public RegistrationResponse getRegistration(@PathVariable UUID publicId) {
        return registrationService.findByPublicId(publicId);
    }

    @PutMapping("/{publicId}")
    public RegistrationResponse updateRegistration(
            @PathVariable UUID publicId,
            @Valid @RequestBody RegistrationUpdateRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.update(publicId, request, actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse createRegistration(
            @Valid @RequestBody RegistrationCreateRequest request,
            @AuthenticationPrincipal UserEntity currentUser
    ) {
        return registrationService.create(currentUser, request);
    }

    @PatchMapping("/{publicId}/status")
    public RegistrationResponse changeStatus(
            @PathVariable UUID publicId,
            @Valid @RequestBody RegistrationStatusRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.changeStatus(publicId, request, actor);
    }

    @PatchMapping("/{publicId}/archive")
    public RegistrationResponse setArchived(
            @PathVariable UUID publicId,
            @Valid @RequestBody RegistrationArchiveRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.setArchived(publicId, request, actor);
    }

    @DeleteMapping("/{publicId}")
    public RegistrationResponse archive(
            @PathVariable UUID publicId,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.archive(publicId, actor);
    }

    @PostMapping("/{publicId}/restore")
    public RegistrationResponse restore(
            @PathVariable UUID publicId,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.restore(publicId, actor);
    }

    @DeleteMapping("/{publicId}/permanent")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void permanentlyDelete(
            @PathVariable UUID publicId,
            @AuthenticationPrincipal UserEntity actor
    ) {
        registrationService.deleteArchived(publicId, actor);
    }

    @GetMapping("/{publicId}/notes")
    public List<RegistrationNoteResponse> getNotes(
            @PathVariable UUID publicId
    ) {
        return registrationService.findNotes(publicId);
    }

    @PostMapping("/{publicId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationNoteResponse createNote(
            @PathVariable UUID publicId,
            @Valid @RequestBody RegistrationNoteRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.createNote(publicId, request, actor);
    }

    @PutMapping("/{publicId}/notes/{noteId}")
    public RegistrationNoteResponse updateNote(
            @PathVariable UUID publicId,
            @PathVariable UUID noteId,
            @Valid @RequestBody RegistrationNoteRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.updateNote(
                publicId,
                noteId,
                request,
                actor
        );
    }

    @DeleteMapping("/{publicId}/notes/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(
            @PathVariable UUID publicId,
            @PathVariable UUID noteId,
            @AuthenticationPrincipal UserEntity actor
    ) {
        registrationService.deleteNote(publicId, noteId, actor);
    }

    @PostMapping("/{publicId}/tags")
    public Set<String> addTag(
            @PathVariable UUID publicId,
            @Valid @RequestBody RegistrationTagRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.addTag(publicId, request, actor);
    }

    @DeleteMapping("/{publicId}/tags/{tag}")
    public Set<String> removeTag(
            @PathVariable UUID publicId,
            @PathVariable String tag,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.removeTag(publicId, tag, actor);
    }

    @PostMapping("/bulk/tags")
    public BulkTagResponse bulkUpdateTags(
            @Valid @RequestBody BulkTagRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.bulkUpdateTags(request, actor);
    }

    @PostMapping("/bulk")
    public BulkTagResponse bulkUpdate(
            @Valid @RequestBody BulkRegistrationRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return registrationService.bulkUpdate(request, actor);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) RegistrationStatus status,
            @RequestParam(required = false) Boolean archived,
            @RequestParam(required = false) Boolean ratingEligible,
            @RequestParam(required = false) UUID tournamentId,
            @RequestParam(required = false) Integer minRating,
            @RequestParam(required = false) Integer maxRating,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tag
    ) {
        validateRatingRange(minRating, maxRating);
        String csv = csvService.exportFiltered(status, archived, ratingEligible,
                tournamentId, minRating, maxRating, search, tag);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=registrations.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportPreviewResponse previewCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam CsvImportMode mode
    ) {
        return csvService.preview(readCsv(file), mode);
    }

    @PostMapping(value = "/import/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportApplyResponse applyCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam CsvImportMode mode,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return csvService.apply(readCsv(file), mode, actor);
    }

    private byte[] readCsv(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 5_000_000) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "CSV пустой или превышает лимит 5 МБ");
        }
        try {
            return file.getBytes();
        } catch (java.io.IOException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Не удалось прочитать CSV файл");
        }
    }

    private void validateFilters(Integer minRating, Integer maxRating, Pageable pageable) {
        validateRatingRange(minRating, maxRating);
        Set<String> allowedSorts = Set.of(
                "registeredAt", "updatedAt", "status", "registrationCode",
                "user.rating", "tournament.title"
        );
        if (pageable.getSort().stream().anyMatch(order -> !allowedSorts.contains(order.getProperty()))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Недопустимое поле сортировки");
        }
    }

    private void validateRatingRange(Integer minRating, Integer maxRating) {
        if ((minRating != null && (minRating < 0 || minRating > 3500))
                || (maxRating != null && (maxRating < 0 || maxRating > 3500))
                || (minRating != null && maxRating != null && minRating > maxRating)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Рейтинг должен быть от 0 до 3500, минимум не больше максимума");
        }
    }
}
