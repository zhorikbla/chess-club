package ru.mirea.chessclub.repository;

import ru.mirea.chessclub.domain.AuditEventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditEventRepository
        extends JpaRepository<AuditEventEntity, Long> {

    @Query(
            value = """
                    SELECT e FROM AuditEventEntity e
                    LEFT JOIN e.user actor
                    WHERE (:eventType IS NULL OR e.eventType = :eventType)
                      AND (:entityType IS NULL OR e.entityType = :entityType)
                      AND (:search IS NULL
                           OR LOWER(e.eventType) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(e.entityType) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(e.description, ''))
                                LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(actor.fullName, ''))
                                LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(actor.email, ''))
                                LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(e) FROM AuditEventEntity e
                    LEFT JOIN e.user actor
                    WHERE (:eventType IS NULL OR e.eventType = :eventType)
                      AND (:entityType IS NULL OR e.entityType = :entityType)
                      AND (:search IS NULL
                           OR LOWER(e.eventType) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(e.entityType) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(e.description, ''))
                                LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(actor.fullName, ''))
                                LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(actor.email, ''))
                                LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<AuditEventEntity> search(
            @Param("eventType") String eventType,
            @Param("entityType") String entityType,
            @Param("search") String search,
            Pageable pageable
    );
}
