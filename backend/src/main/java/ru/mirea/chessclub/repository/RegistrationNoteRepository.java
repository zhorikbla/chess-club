package ru.mirea.chessclub.repository;

import ru.mirea.chessclub.domain.RegistrationNoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationNoteRepository
        extends JpaRepository<RegistrationNoteEntity, Long> {

    List<RegistrationNoteEntity>
    findByRegistration_PublicIdOrderByPinnedDescCreatedAtDesc(
            UUID registrationId
    );

    Optional<RegistrationNoteEntity>
    findByPublicIdAndRegistration_PublicId(
            UUID noteId,
            UUID registrationId
    );
}
