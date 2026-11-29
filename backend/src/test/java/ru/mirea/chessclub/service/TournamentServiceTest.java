package ru.mirea.chessclub.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.mirea.chessclub.domain.TimeControl;
import ru.mirea.chessclub.domain.TournamentStatus;
import ru.mirea.chessclub.dto.TournamentRequest;
import ru.mirea.chessclub.repository.TournamentRepository;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TournamentServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private AuditEventService auditEventService;

    @InjectMocks
    private TournamentService tournamentService;

    @Test
    void createRejectsEndDateBeforeStartDate() {
        LocalDate startDate = LocalDate.of(2027, 5, 10);
        TournamentRequest request = new TournamentRequest(
                "Весенний блиц",
                TimeControl.BLITZ,
                startDate,
                startDate.minusDays(1),
                16,
                null,
                null,
                TournamentStatus.REGISTRATION_OPEN
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> tournamentService.create(request, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(tournamentRepository, auditEventService);
    }
}
