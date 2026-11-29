package ru.mirea.chessclub.repository;

import ru.mirea.chessclub.domain.TournamentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TournamentRepository
        extends JpaRepository<TournamentEntity, Long> {

    Optional<TournamentEntity> findByPublicId(UUID publicId);

    List<TournamentEntity> findByActiveTrue();
}
