package ru.mirea.chessclub.android.model;

import java.util.List;
import java.util.Set;

public final class ApiModels {
    private ApiModels() { }

    public static class LoginRequest {
        public String email;
        public String password;
        public String clientType = "NATIVE";
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class RefreshRequest { public String refreshToken; public RefreshRequest(String token) { refreshToken = token; } }
    public static class LogoutRequest { public String refreshToken; public LogoutRequest(String token) { refreshToken = token; } }
    public static class ChangePasswordRequest {
        public String oldPassword; public String newPassword;
        public ChangePasswordRequest(String oldValue, String newValue) { oldPassword = oldValue; newPassword = newValue; }
    }
    public static class ChangePasswordResponse { public String accessToken; public String tokenType; public boolean mustChangePassword; }
    public static class AuthResponse { public String accessToken; public String refreshToken; public String tokenType; public boolean mustChangePassword; }
    public static class CurrentUser {
        public String id; public String fullName; public String email; public String clubRole;
        public Set<String> accessRoles; public Integer rating; public boolean mustChangePassword;
        public boolean hasRole(String role) { return accessRoles != null && accessRoles.contains(role); }
    }
    public static class Page<T> {
        public List<T> content; public int number; public int size; public int totalPages;
        public long totalElements; public boolean first; public boolean last;
    }
    public static class Registration {
        public String id; public String code; public String playerId; public String playerName;
        public Integer playerRating; public String tournamentId; public String tournamentTitle;
        public String status; public String registeredAt; public String updatedAt;
        public boolean archived; public boolean ratingEligible; public Integer version; public Set<String> tags;
    }
    public static class Tournament {
        public String id; public String title; public String timeControl; public String startDate;
        public String endDate; public Integer maxParticipants; public Integer minRating;
        public Integer maxRating; public String status; public boolean active;
    }
    public static class Analytics {
        public long total; public long active; public long archived; public long ratingEligible;
        public Double averagePlayerRating; public List<Group> byStatus; public List<Group> byRatingEligibility;
        public List<TournamentGroup> byTournament;
    }
    public static class Group { public String name; public long count; }
    public static class TournamentGroup { public String tournamentId; public String title; public long count; }
    public static class Note {
        public String id; public String body; public String authorName; public boolean pinned;
        public String createdAt; public String updatedAt;
    }
    public static class AuditEvent {
        public Long id; public String eventType; public String entityType; public String entityId;
        public String actorName; public String actorEmail; public String description; public String occurredAt;
    }
    public static class User {
        public String id; public String fullName; public String email; public String role;
        public Set<String> accessRoles; public Integer rating; public String createdAt;
        public boolean active; public boolean mustChangePassword;
    }
    public static class TemporaryPassword { public String userId; public String temporaryPassword; public boolean mustChangePassword; }
    public static class CsvPreview { public int validRows; public int invalidRows; public List<CsvRow> rows; }
    public static class CsvApply { public int created; public int updated; public int skipped; public List<CsvRow> rows; }
    public static class CsvRow { public int row; public boolean valid; public String message; }
    public static class BulkResult { public int successCount; public int failureCount; public List<BulkItem> results; }
    public static class BulkItem { public String registrationId; public boolean success; public String message; }
}
