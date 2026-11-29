package ru.mirea.chessclub.repository;

import ru.mirea.chessclub.domain.RegistrationEntity;
import ru.mirea.chessclub.domain.RegistrationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface RegistrationRepository
        extends JpaRepository<RegistrationEntity, Long> {

    boolean existsByTournament_Id(Long tournamentId);

    Page<RegistrationEntity> findByArchivedFalse(Pageable pageable);

    Optional<RegistrationEntity> findByPublicId(UUID publicId);

    Optional<RegistrationEntity> findByPublicIdAndArchivedFalse(UUID publicId);

    @Query(
            value = """
                    SELECT r FROM RegistrationEntity r
                    JOIN r.user u
                    JOIN r.tournament t
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:status IS NULL OR r.status = :status)
                      AND (:archived IS NULL OR r.archived = :archived)
                      AND (:ratingEligible IS NULL OR r.ratingEligible = :ratingEligible)
                      AND (:tournamentPublicId IS NULL OR t.publicId = :tournamentPublicId)
                      AND (:minRating IS NULL OR u.rating >= :minRating)
                      AND (:maxRating IS NULL OR u.rating <= :maxRating)
                      AND (:tag IS NULL OR :tag MEMBER OF r.tags)
                      AND (:search IS NULL
                           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(r.registrationCode) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(r) FROM RegistrationEntity r
                    JOIN r.user u
                    JOIN r.tournament t
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:status IS NULL OR r.status = :status)
                      AND (:archived IS NULL OR r.archived = :archived)
                      AND (:ratingEligible IS NULL OR r.ratingEligible = :ratingEligible)
                      AND (:tournamentPublicId IS NULL OR t.publicId = :tournamentPublicId)
                      AND (:minRating IS NULL OR u.rating >= :minRating)
                      AND (:maxRating IS NULL OR u.rating <= :maxRating)
                      AND (:tag IS NULL OR :tag MEMBER OF r.tags)
                      AND (:search IS NULL
                           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(r.registrationCode) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<RegistrationEntity> search(
            @Param("userId") Long userId,
            @Param("status") RegistrationStatus status,
            @Param("archived") Boolean archived,
            @Param("ratingEligible") Boolean ratingEligible,
            @Param("tournamentPublicId") UUID tournamentPublicId,
            @Param("minRating") Integer minRating,
            @Param("maxRating") Integer maxRating,
            @Param("search") String search,
            @Param("tag") String tag,
            Pageable pageable
    );

    boolean existsByUser_IdAndTournament_IdAndArchivedFalseAndStatusIn(
            Long userId,
            Long tournamentId,
            Collection<RegistrationStatus> statuses
    );

    long countByTournament_IdAndArchivedFalseAndStatusIn(
            Long tournamentId,
            Collection<RegistrationStatus> statuses
    );

    Optional<RegistrationEntity> findByRegistrationCodeIgnoreCase(String code);

    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM RegistrationEntity r "
            + "WHERE r.user.id = :userId AND r.tournament.id = :tournamentId "
            + "AND r.archived = false AND r.status IN :statuses "
            + "AND (:excludedId IS NULL OR r.id <> :excludedId)")
    boolean existsActiveDuplicate(
            @Param("userId") Long userId,
            @Param("tournamentId") Long tournamentId,
            @Param("statuses") java.util.Collection<RegistrationStatus> statuses,
            @Param("excludedId") Long excludedId
    );

    long countByArchivedFalse();

    long countByArchivedTrue();

    long countByRatingEligibleTrue();

    @Query("SELECT AVG(u.rating) FROM RegistrationEntity r JOIN r.user u WHERE r.archived = false")
    Double averageActivePlayerRating();

    @Query("SELECT t.publicId, t.title, COUNT(r) FROM RegistrationEntity r JOIN r.tournament t GROUP BY t.publicId, t.title ORDER BY t.title")
    java.util.List<Object[]> countGroupedByTournament();

    @Query("SELECT r.status, COUNT(r) FROM RegistrationEntity r GROUP BY r.status ORDER BY r.status")
    java.util.List<Object[]> countGroupedByStatus();

    @Query("SELECT r.ratingEligible, COUNT(r) FROM RegistrationEntity r GROUP BY r.ratingEligible ORDER BY r.ratingEligible")
    java.util.List<Object[]> countGroupedByRatingEligibility();
}
