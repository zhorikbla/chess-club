package ru.mirea.chessclub.controller;

import ru.mirea.chessclub.domain.UserEntity;
import ru.mirea.chessclub.dto.AdminUserRequest;
import ru.mirea.chessclub.dto.AdminUserResponse;
import ru.mirea.chessclub.dto.TemporaryPasswordResponse;
import ru.mirea.chessclub.service.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.UUID;

@RestController
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public Page<AdminUserResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {
        return adminUserService.search(search, active, pageable);
    }

    @GetMapping("/{publicId}")
    public AdminUserResponse findById(@PathVariable UUID publicId) {
        return adminUserService.findByPublicId(publicId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TemporaryPasswordResponse create(
            @Valid @RequestBody AdminUserRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return adminUserService.create(request, actor);
    }

    @PutMapping("/{publicId}")
    public AdminUserResponse update(
            @PathVariable UUID publicId,
            @Valid @RequestBody AdminUserRequest request,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return adminUserService.update(publicId, request, actor);
    }

    @PostMapping("/{publicId}/reset-password")
    public TemporaryPasswordResponse resetPassword(
            @PathVariable UUID publicId,
            @AuthenticationPrincipal UserEntity actor
    ) {
        return adminUserService.resetPassword(publicId, actor);
    }
}
