package ru.mirea.chessclub.controller;

import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.AuthResponse;
import ru.mirea.chessclub.dto.ChangePasswordRequest;
import ru.mirea.chessclub.dto.CurrentUserResponse;
import ru.mirea.chessclub.dto.LoginRequest;
import ru.mirea.chessclub.dto.LogoutRequest;
import ru.mirea.chessclub.dto.RefreshRequest;
import ru.mirea.chessclub.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.refreshToken());
    }

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(
            @AuthenticationPrincipal UserEntity currentUser
    ) {
        return authService.getCurrentUser(currentUser);
    }

    @PostMapping("/change-password")
    public ru.mirea.chessclub.dto.ChangePasswordResponse changePassword(
            @AuthenticationPrincipal UserEntity currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        return authService.changePassword(currentUser, request);
    }
}
