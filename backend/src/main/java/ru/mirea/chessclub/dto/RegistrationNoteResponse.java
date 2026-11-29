package ru.mirea.chessclub.dto;

import ru.mirea.chessclub.domain.RegistrationNoteEntity;

import java.time.OffsetDateTime;
import java.util.UUID;

public record RegistrationNoteResponse(
        UUID id,
        String body,
        String authorName,
        boolean pinned,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static RegistrationNoteResponse from(RegistrationNoteEntity note) {
        return new RegistrationNoteResponse(
                note.getPublicId(),
                note.getBody(),
                note.getAuthor().getFullName(),
                note.isPinned(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
