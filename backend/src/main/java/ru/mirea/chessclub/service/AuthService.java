package ru.mirea.chessclub.service;

import ru.mirea.chessclub.domain.RefreshSessionEntity;
import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.AuthResponse;
import ru.mirea.chessclub.dto.ChangePasswordRequest;
import ru.mirea.chessclub.dto.ChangePasswordResponse;
import ru.mirea.chessclub.dto.CurrentUserResponse;
import ru.mirea.chessclub.dto.LoginRequest;
import ru.mirea.chessclub.repository.RefreshSessionRepository;
import ru.mirea.chessclub.repository.UserRepository;
import ru.mirea.chessclub.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshSessionRepository refreshSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditEventService auditEventService;
    private final int refreshDays;
    private final SecureRandom secureRandom = new SecureRandom();

    private static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
    private static final long LOGIN_LOCK_MINUTES = 15;
    public AuthService(
            UserRepository userRepository,
            RefreshSessionRepository refreshSessionRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditEventService auditEventService,
            @Value("${app.jwt.refresh-days}") int refreshDays
    ) {
        this.userRepository = userRepository;
        this.refreshSessionRepository = refreshSessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditEventService = auditEventService;
        this.refreshDays = refreshDays;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse login(LoginRequest request) {
        Optional<UserEntity> userResult = userRepository
                .findByEmailIgnoreCase(request.email().trim());
        if (userResult.isEmpty()) {
            auditEventService.record(
                    null,
                    "LOGIN_FAILED",
                    "USER",
                    null,
                    "Неуспешная попытка входа"
            );
            throw invalidCredentials();
        }
        UserEntity user = userResult.get();

        if (!user.isActive() || user.getPasswordHash() == null) {
            auditEventService.record(
                    user,
                    "LOGIN_FAILED",
                    "USER",
                    user.getPublicId(),
                    "Неуспешная попытка входа"
            );
            throw invalidCredentials();
        }

        OffsetDateTime now = OffsetDateTime.now();
        user.clearExpiredLoginLock(now);

        if (user.isLoginLocked(now)) {
            auditEventService.record(
                    user,
                    "LOGIN_FAILED",
                    "USER",
                    user.getPublicId(),
                    "Попытка входа во время блокировки"
            );
            throw invalidCredentials();
        }

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            user.recordFailedLogin(
                    now,
                    MAX_FAILED_LOGIN_ATTEMPTS,
                    LOGIN_LOCK_MINUTES
            );
            auditEventService.record(
                    user,
                    "LOGIN_FAILED",
                    "USER",
                    user.getPublicId(),
                    "Неуспешная попытка входа"
            );
            throw invalidCredentials();
        }

        user.resetLoginFailures();

        String refreshToken = createRefreshSession(user);
        String accessToken = jwtService.createAccessToken(user);
        auditEventService.record(
                user,
                "LOGIN_SUCCEEDED",
                "USER",
                user.getPublicId(),
                "Успешный вход"
        );

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                user.isMustChangePassword()
        );
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(UserEntity user) {
        return new CurrentUserResponse(
                user.getPublicId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getAccessRoles(),
                user.getRating(),
                user.isMustChangePassword()
        );
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        String oldHash = hashToken(rawRefreshToken);
        RefreshSessionEntity session = refreshSessionRepository
                .findByTokenHashForUpdate(oldHash)
                .orElseThrow(this::invalidCredentials);

        OffsetDateTime now = OffsetDateTime.now();
        UserEntity user = session.getUser();

        if (session.getRevokedAt() != null
                || !session.getExpiresAt().isAfter(now)
                || !user.isActive()) {
            throw invalidCredentials();
        }

        String newRefreshToken = generateRefreshToken();
        session.rotate(
                hashToken(newRefreshToken),
                now.plusDays(refreshDays)
        );

        String accessToken = jwtService.createAccessToken(user);

        return new AuthResponse(
                accessToken,
                newRefreshToken,
                "Bearer",
                user.isMustChangePassword()
        );
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String tokenHash = hashToken(rawRefreshToken);

        refreshSessionRepository.findByTokenHash(tokenHash)
                .filter(session -> session.getRevokedAt() == null)
                .ifPresent(session -> {
                    session.revoke(OffsetDateTime.now());
                    UserEntity user = session.getUser();
                    auditEventService.record(
                            user,
                            "LOGOUT",
                            "USER",
                            user.getPublicId(),
                            "Завершение сеанса"
                    );
                });
    }

    @Transactional
    public ChangePasswordResponse changePassword(
            UserEntity authenticatedUser,
            ChangePasswordRequest request
    ) {
        UserEntity user = userRepository
                .findById(authenticatedUser.getId())
                .orElseThrow(this::invalidCredentials);

        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(
                        request.oldPassword(),
                        user.getPasswordHash()
                )) {
            throw invalidCredentials();
        }

        if (passwordEncoder.matches(
                request.newPassword(),
                user.getPasswordHash()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Новый пароль должен отличаться от старого"
            );
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        auditEventService.record(
                user,
                "PASSWORD_CHANGED",
                "USER",
                user.getPublicId(),
                "Пароль изменён"
        );

        return new ChangePasswordResponse(
                jwtService.createAccessToken(user),
                "Bearer",
                false
        );
    }

    private String createRefreshSession(UserEntity user) {
        String rawToken = generateRefreshToken();
        RefreshSessionEntity session = new RefreshSessionEntity(
                user,
                hashToken(rawToken),
                OffsetDateTime.now().plusDays(refreshDays)
        );
        refreshSessionRepository.save(session);
        return rawToken;
    }

    private String generateRefreshToken() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    exception
            );
        }
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Неверные учётные данные или refresh-токен"
        );
    }
}
