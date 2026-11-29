package ru.mirea.chessclub.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import ru.mirea.chessclub.domain.AccessRole;
import ru.mirea.chessclub.domain.ClubRole;
import ru.mirea.chessclub.domain.RegistrationEntity;
import ru.mirea.chessclub.domain.RegistrationStatus;
import ru.mirea.chessclub.domain.TimeControl;
import ru.mirea.chessclub.domain.TournamentEntity;
import ru.mirea.chessclub.domain.TournamentStatus;
import ru.mirea.chessclub.domain.UserEntity;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@ActiveProfiles("test")
class RegistrationRepositorySearchTest {

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TournamentRepository tournamentRepository;

    @Test
    void searchFiltersByPlayerNameAndStatus() {
        UserEntity player = userRepository.saveAndFlush(new UserEntity(
                "Иван Петров",
                "ivan.petrov@example.org",
                ClubRole.PLAYER,
                1450,
                "test-password-hash",
                Set.of(AccessRole.VIEWER)
        ));
        TournamentEntity tournament = tournamentRepository.saveAndFlush(
                new TournamentEntity(
                        "Открытый блиц",
                        TimeControl.BLITZ,
                        LocalDate.of(2027, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        16,
                        null,
                        null,
                        TournamentStatus.REGISTRATION_OPEN
                )
        );
        registrationRepository.saveAndFlush(
                new RegistrationEntity(player, tournament, true)
        );

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "registeredAt")
        );
        Page<RegistrationEntity> results = registrationRepository.search(
                null,
                RegistrationStatus.PENDING,
                false,
                true,
                null,
                null,
                null,
                "иван",
                null,
                pageable
        );

        assertEquals(1, results.getTotalElements());
        assertEquals("Иван Петров", results.getContent().getFirst().getUser().getFullName());

        Page<RegistrationEntity> resultsWithoutSearchText =
                registrationRepository.search(
                        null,
                        RegistrationStatus.PENDING,
                        false,
                        true,
                        null,
                        null,
                        null,
                        "",
                        null,
                        pageable
                );

        assertEquals(1, resultsWithoutSearchText.getTotalElements());
    }
}
