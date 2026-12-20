package ru.mirea.chessclub.android.net;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import okhttp3.Authenticator;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.mirea.chessclub.android.BuildConfig;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.security.SessionManager;

public final class ApiProvider {
    private static ClubApi api;
    private static final Gson GSON = new GsonBuilder().create();
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private ApiProvider() { }

    public static synchronized ClubApi api(Context context) {
        if (api == null) {
            SessionManager.initialize(context);
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request original = chain.request();
                        String token = SessionManager.accessToken();
                        Request.Builder builder = original.newBuilder()
                                .header("X-Correlation-ID", java.util.UUID.randomUUID().toString());
                        if (token != null && !original.url().encodedPath().endsWith("/auth/login")
                                && !original.url().encodedPath().endsWith("/auth/refresh")) {
                            builder.header("Authorization", "Bearer " + token);
                        }
                        return chain.proceed(builder.build());
                    })
                    .authenticator(new RefreshAuthenticator())
                    .build();
            api = new Retrofit.Builder()
                    .baseUrl(BuildConfig.API_BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create(GSON))
                    .build()
                    .create(ClubApi.class);
        }
        return api;
    }

    private static final class RefreshAuthenticator implements Authenticator {
        @Override
        public Request authenticate(Route route, Response response) throws IOException {
            if (responseCount(response) >= 2
                    || response.request().url().encodedPath().endsWith("/auth/refresh")) {
                return null;
            }
            synchronized (ApiProvider.class) {
                String requestToken = response.request().header("Authorization");
                String current = SessionManager.accessToken();
                if (current != null && !("Bearer " + current).equals(requestToken)) {
                    return response.request().newBuilder()
                            .header("Authorization", "Bearer " + current).build();
                }
                try {
                    String refresh = SessionManager.refreshToken();
                    if (refresh == null) return null;
                    OkHttpClient bare = new OkHttpClient.Builder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(20, TimeUnit.SECONDS)
                            .build();
                    String json = GSON.toJson(new ApiModels.RefreshRequest(refresh));
                    Request refreshRequest = new Request.Builder()
                            .url(BuildConfig.API_BASE_URL + "auth/refresh")
                            .header("X-Correlation-ID", java.util.UUID.randomUUID().toString())
                            .post(RequestBody.create(json, JSON))
                            .build();
                    try (Response refreshResponse = bare.newCall(refreshRequest).execute()) {
                        if (!refreshResponse.isSuccessful() || refreshResponse.body() == null) {
                            SessionManager.expire();
                            return null;
                        }
                        ApiModels.AuthResponse tokens = GSON.fromJson(
                                refreshResponse.body().string(), ApiModels.AuthResponse.class);
                        SessionManager.saveTokens(tokens.accessToken, tokens.refreshToken);
                        SessionManager.setPasswordChangeRequired(tokens.mustChangePassword);
                        if (tokens.mustChangePassword) SessionManager.notifyPasswordChangeRequired();
                        return response.request().newBuilder()
                                .header("Authorization", "Bearer " + tokens.accessToken).build();
                    }
                } catch (Exception exception) {
                    SessionManager.expire();
                    return null;
                }
            }
        }

        private int responseCount(Response response) {
            int count = 1;
            while ((response = response.priorResponse()) != null) count++;
            return count;
        }
    }
}
