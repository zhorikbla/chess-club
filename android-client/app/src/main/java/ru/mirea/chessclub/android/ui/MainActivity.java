package ru.mirea.chessclub.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.security.SessionManager;
import ru.mirea.chessclub.android.util.Ui;

public class MainActivity extends AppCompatActivity {
    private LinearLayout content;
    private ApiModels.CurrentUser user;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SessionManager.setExpiryHandler(() -> runOnUiThread(() -> {
            Class<?> destination = SessionManager.passwordChangeRequired()
                    ? ChangePasswordActivity.class : LoginActivity.class;
            startActivity(new Intent(MainActivity.this, destination)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        }));
        content = Ui.column(this);
        content.addView(Ui.title(this, "Шахматный клуб"));
        content.addView(Ui.label(this, "Загружаем профиль…"));
        setContentView(Ui.scroll(this, content));
        ApiProvider.api(this).me().enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.CurrentUser> call, Response<ApiModels.CurrentUser> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    SessionManager.clear();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                    return;
                }
                user = response.body();
                if (user.mustChangePassword) {
                    startActivity(new Intent(MainActivity.this, ChangePasswordActivity.class));
                    finish();
                    return;
                }
                render();
            }
            @Override public void onFailure(Call<ApiModels.CurrentUser> call, Throwable error) {
                Toast.makeText(MainActivity.this, "Не удалось получить профиль", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void render() {
        content.removeAllViews();
        content.addView(Ui.title(this, "Шахматный клуб"));
        content.addView(Ui.label(this, user.fullName + " · " + user.email + "\n" + user.clubRole + " · рейтинг " + user.rating));
        content.addView(Ui.button(this, "Заявки", v -> open(RegistrationsActivity.class)));
        content.addView(Ui.button(this, "Турниры и справочник", v -> open(TournamentsActivity.class)));
        if (user.hasRole("EDITOR") || user.hasRole("ADMIN")) {
            content.addView(Ui.button(this, "Аналитика", v -> open(AnalyticsActivity.class)));
        }
        if (user.hasRole("ADMIN")) {
            content.addView(Ui.button(this, "Пользователи", v -> open(UsersActivity.class)));
            content.addView(Ui.button(this, "Журнал аудита", v -> open(AuditActivity.class)));
        }
        content.addView(Ui.button(this, "Сменить пароль", v -> open(ChangePasswordActivity.class)));
        content.addView(Ui.button(this, "Выйти", v -> logout()));
    }

    private void open(Class<?> type) { startActivity(new Intent(this, type)); }

    private void logout() {
        String refresh;
        try { refresh = SessionManager.refreshToken(); }
        catch (Exception exception) { refresh = null; }
        if (refresh == null) {
            endSession();
            return;
        }
        ApiProvider.api(this).logout(new ApiModels.LogoutRequest(refresh)).enqueue(new Callback<>() {
            @Override public void onResponse(Call<Void> call, Response<Void> response) { endSession(); }
            @Override public void onFailure(Call<Void> call, Throwable error) { endSession(); }
        });
    }

    private void endSession() {
        SessionManager.setExpiryHandler(null);
        SessionManager.clear();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
