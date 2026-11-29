package ru.mirea.chessclub.controller;

import ru.mirea.chessclub.dto.TournamentResponse;
import ru.mirea.chessclub.service.TournamentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/references")
public class ReferenceController {

    private final TournamentService tournamentService;

    public ReferenceController(TournamentService tournamentService) {
        this.tournamentService = tournamentService;
    }

    @GetMapping
    public Page<TournamentResponse> tournaments(
            @PageableDefault(size = 100, sort = "startDate",
                    direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return tournamentService.findAll(pageable);
    }
}
