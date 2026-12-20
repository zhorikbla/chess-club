package ru.mirea.chessclub.android.net;

import java.util.List;
import java.util.Map;
import java.util.Set;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;
import retrofit2.http.Streaming;
import ru.mirea.chessclub.android.model.ApiModels;

public interface ClubApi {
    @POST("auth/login") Call<ApiModels.AuthResponse> login(@Body ApiModels.LoginRequest request);
    @POST("auth/refresh") Call<ApiModels.AuthResponse> refresh(@Body ApiModels.RefreshRequest request);
    @POST("auth/logout") Call<Void> logout(@Body ApiModels.LogoutRequest request);
    @GET("auth/me") Call<ApiModels.CurrentUser> me();
    @POST("auth/change-password") Call<ApiModels.ChangePasswordResponse> changePassword(@Body ApiModels.ChangePasswordRequest request);

    @GET("registrations") Call<ApiModels.Page<ApiModels.Registration>> registrations(@QueryMap Map<String, String> filters);
    @GET("registrations/mine") Call<ApiModels.Page<ApiModels.Registration>> myRegistrations(@QueryMap Map<String, String> filters);
    @GET("registrations/{id}") Call<ApiModels.Registration> registration(@Path("id") String id);
    @POST("registrations") Call<ApiModels.Registration> createRegistration(@Body Map<String, Object> body);
    @PUT("registrations/{id}") Call<ApiModels.Registration> updateRegistration(@Path("id") String id, @Body Map<String, Object> body);
    @PATCH("registrations/{id}/status") Call<ApiModels.Registration> changeStatus(@Path("id") String id, @Body Map<String, Object> body);
    @PATCH("registrations/{id}/archive") Call<ApiModels.Registration> setArchived(@Path("id") String id, @Body Map<String, Object> body);
    @DELETE("registrations/{id}") Call<ApiModels.Registration> archive(@Path("id") String id);
    @POST("registrations/{id}/restore") Call<ApiModels.Registration> restore(@Path("id") String id);
    @DELETE("registrations/{id}/permanent") Call<Void> deleteArchived(@Path("id") String id);
    @GET("registrations/{id}/notes") Call<List<ApiModels.Note>> notes(@Path("id") String id);
    @POST("registrations/{id}/notes") Call<ApiModels.Note> addNote(@Path("id") String id, @Body Map<String, Object> body);
    @PUT("registrations/{id}/notes/{noteId}") Call<ApiModels.Note> updateNote(@Path("id") String id, @Path("noteId") String noteId, @Body Map<String, Object> body);
    @DELETE("registrations/{id}/notes/{noteId}") Call<Void> deleteNote(@Path("id") String id, @Path("noteId") String noteId);
    @POST("registrations/{id}/tags") Call<Set<String>> addTag(@Path("id") String id, @Body Map<String, Object> body);
    @DELETE("registrations/{id}/tags/{tag}") Call<Set<String>> removeTag(@Path("id") String id, @Path("tag") String tag);
    @POST("registrations/bulk") Call<ApiModels.BulkResult> bulk(@Body Map<String, Object> body);
    @POST("registrations/bulk/tags") Call<ApiModels.BulkResult> bulkTags(@Body Map<String, Object> body);
    @Multipart @POST("registrations/import/preview") Call<ApiModels.CsvPreview> previewCsv(@Part MultipartBody.Part file, @Part("mode") RequestBody mode);
    @Multipart @POST("registrations/import/apply") Call<ApiModels.CsvApply> applyCsv(@Part MultipartBody.Part file, @Part("mode") RequestBody mode);
    @Streaming @GET("registrations/export") Call<ResponseBody> exportCsv(@QueryMap Map<String, String> filters);

    @GET("tournaments") Call<ApiModels.Page<ApiModels.Tournament>> tournaments(@QueryMap Map<String, String> query);
    @GET("references") Call<ApiModels.Page<ApiModels.Tournament>> references(@QueryMap Map<String, String> query);
    @POST("tournaments") Call<ApiModels.Tournament> createTournament(@Body Map<String, Object> body);
    @PUT("tournaments/{id}") Call<ApiModels.Tournament> updateTournament(@Path("id") String id, @Body Map<String, Object> body);
    @PATCH("tournaments/{id}/active") Call<ApiModels.Tournament> setTournamentActive(@Path("id") String id, @Body Map<String, Object> body);
    @GET("analytics/summary") Call<ApiModels.Analytics> analytics();
    @GET("admin/users") Call<ApiModels.Page<ApiModels.User>> users(@QueryMap Map<String, String> filters);
    @POST("admin/users") Call<ApiModels.TemporaryPassword> createUser(@Body Map<String, Object> body);
    @PUT("admin/users/{id}") Call<ApiModels.User> updateUser(@Path("id") String id, @Body Map<String, Object> body);
    @POST("admin/users/{id}/reset-password") Call<ApiModels.TemporaryPassword> resetPassword(@Path("id") String id);
    @GET("admin/audit") Call<ApiModels.Page<ApiModels.AuditEvent>> audit(@QueryMap Map<String, String> filters);
}
