package ru.mirea.chessclub.service;

import ru.mirea.chessclub.domain.AccessRole;
import ru.mirea.chessclub.domain.ClubRole;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.AdminUserRequest;
import ru.mirea.chessclub.dto.AdminUserResponse;
import ru.mirea.chessclub.dto.TemporaryPasswordResponse;
import ru.mirea.chessclub.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AdminUserService {

    private static final char[] PASSWORD_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
                    .toCharArray();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventService auditEventService;
    private final SecureRandom secureRandom = new SecureRandom();

    public AdminUserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditEventService auditEventService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditEventService = auditEventService;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> search(
            String search,
            Boolean active,
            Pageable pageable
    ) {
        return userRepository.search(
                        normalize(search),
                        active,
                        pageable
                )
                .map(AdminUserResponse::from);
    }

    @Transactional(readOnly = true)
    public AdminUserResponse findByPublicId(UUID publicId) {
        return AdminUserResponse.from(findUser(publicId));
    }

    @Transactional
    public TemporaryPasswordResponse create(
            AdminUserRequest request,
            UserEntity actor
    ) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Пользователь с таким email уже существует"
            );
        }

        String temporaryPassword = generateTemporaryPassword();
        Set<AccessRole> accessRoles = Set.copyOf(request.accessRoles());
        UserEntity user = new UserEntity(
                request.fullName().trim(),
                email,
                clubRoleFor(accessRoles),
                request.rating(),
                passwordEncoder.encode(temporaryPassword),
                accessRoles
        );
        user.setActive(request.active());
        UserEntity saved = userRepository.save(user);

        auditEventService.record(
                actor,
                "USER_CREATED",
                "USER",
                saved.getPublicId(),
                "Создан пользователь " + saved.getEmail()
        );

        return new TemporaryPasswordResponse(
                saved.getPublicId(),
                temporaryPassword,
                saved.isMustChangePassword()
        );
    }

    @Transactional
    public AdminUserResponse update(
            UUID publicId,
            AdminUserRequest request,
            UserEntity actor
    ) {
        UserEntity user = findUser(publicId);
        String email = normalizeEmail(request.email());
        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Пользователь с таким email уже существует"
                    );
                });

        Set<AccessRole> accessRoles = Set.copyOf(request.accessRoles());
        user.updateByAdministrator(
                request.fullName().trim(),
                email,
                clubRoleFor(accessRoles),
                request.rating(),
                accessRoles,
                request.active()
        );

        auditEventService.record(
                actor,
                "USER_UPDATED",
                "USER",
                user.getPublicId(),
                "Изменены данные пользователя " + user.getEmail()
        );

        return AdminUserResponse.from(user);
    }

    @Transactional
    public TemporaryPasswordResponse resetPassword(
            UUID publicId,
            UserEntity actor
    ) {
        UserEntity user = findUser(publicId);
        String temporaryPassword = generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        user.resetLoginFailures();

        auditEventService.record(
                actor,
                "USER_PASSWORD_RESET",
                "USER",
                user.getPublicId(),
                "Установлен временный пароль"
        );

        return new TemporaryPasswordResponse(
                user.getPublicId(),
                temporaryPassword,
                true
        );
    }

    private UserEntity findUser(UUID publicId) {
        return userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Пользователь не найден"
                ));
    }

    private ClubRole clubRoleFor(Set<AccessRole> accessRoles) {
        return accessRoles.contains(AccessRole.ADMIN)
                ? ClubRole.ADMIN
                : ClubRole.PLAYER;
    }

    private String generateTemporaryPassword() {
        char[] password = new char[16];
        for (int index = 0; index < password.length; index++) {
            password[index] = PASSWORD_CHARACTERS[
                    secureRandom.nextInt(PASSWORD_CHARACTERS.length)
            ];
        }
        return new String(password);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.trim();
    }
}
