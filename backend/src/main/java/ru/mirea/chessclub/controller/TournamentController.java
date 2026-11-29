package ru.mirea.chessclub.controller;

import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.TournamentActiveRequest;
import ru.mirea.chessclub.dto.TournamentRequest;
import ru.mirea.chessclub.dto.TournamentResponse;
import ru.mirea.chessclub.service.TournamentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.UUID;

@RestController
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/tournaments")
public class TournamentController {

    private final TournamentService tournamentService;

    public TournamentController(TournamentService tournamentService) {
        this.tournamentService = tournamentService;
    }

    @GetMapping
    public Page<TournamentResponse> findAll(
            @PageableDefault(
                    size = 20,
                    sort = "startDate",
                    direction = Sort.Direction.ASC
            )
            Pageable pageable
    ) {
        return tournamentService.findAll(pageable);
    }

    @GetMapping("/{publicId}")
    public TournamentResponse findById(@PathVariable UUID publicId) {
        return tournamentService.findByPublicId(publicId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TournamentResponse create(
            @Valid @RequestBody TournamentRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return tournamentService.create(request, actor);
    }

    @PutMapping("/{publicId}")
    public TournamentResponse update(
            @PathVariable UUID publicId,
            @Valid @RequestBody TournamentRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return tournamentService.update(publicId, request, actor);
    }

    @PatchMapping("/{publicId}/active")
    public TournamentResponse setActive(
            @PathVariable UUID publicId,
            @Valid @RequestBody TournamentActiveRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return tournamentService.setActive(publicId, request, actor);
    }

}
