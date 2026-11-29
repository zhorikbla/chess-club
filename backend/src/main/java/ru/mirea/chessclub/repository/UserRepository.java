package ru.mirea.chessclub.repository;

import ru.mirea.chessclub.domain.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByPublicId(UUID publicId);

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query(
            value = """
                    SELECT u FROM UserEntity u
                    WHERE (:search IS NULL
                           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
                      AND (:active IS NULL OR u.active = :active)
                    """,
            countQuery = """
                    SELECT COUNT(u) FROM UserEntity u
                    WHERE (:search IS NULL
                           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
                      AND (:active IS NULL OR u.active = :active)
                    """
    )
    Page<UserEntity> search(
            @Param("search") String search,
            @Param("active") Boolean active,
            Pageable pageable
    );
}
