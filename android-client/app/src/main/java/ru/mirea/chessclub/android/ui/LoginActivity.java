package ru.mirea.chessclub.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.R;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.security.SessionManager;
import ru.mirea.chessclub.android.util.NetErrors;
import ru.mirea.chessclub.android.util.Ui;

public class LoginActivity extends AppCompatActivity {
    private EditText emailField;
    private EditText passwordField;
    private boolean restoring;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SessionManager.initialize(this);
        buildScreen();
        restoreSession();
    }

    private void buildScreen() {
        setContentView(R.layout.activity_login);
        emailField = findViewById(R.id.email);
        passwordField = findViewById(R.id.password);
        Button loginButton = findViewById(R.id.login_button);
        loginButton.setOnClickListener(view -> login());
    }

    private void restoreSession() {
        if (restoring) return;
        try {
            String refresh = SessionManager.refreshToken();
            if (refresh == null) return;
            restoring = true;
            ApiProvider.api(this).refresh(new ApiModels.RefreshRequest(refresh)).enqueue(new Callback<>() {
                @Override public void onResponse(Call<ApiModels.AuthResponse> call, Response<ApiModels.AuthResponse> response) {
                    restoring = false;
                    if (!response.isSuccessful() || response.body() == null) {
                        SessionManager.clear();
                        return;
                    }
                    acceptTokens(response.body(), null);
                }
                @Override public void onFailure(Call<ApiModels.AuthResponse> call, Throwable error) {
                    restoring = false;
                    Toast.makeText(LoginActivity.this, "Нет связи с сервером: " + error.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception exception) {
            SessionManager.clear();
        }
    }

    private void login() {
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Введите почту и пароль", Toast.LENGTH_SHORT).show();
            return;
        }
        ApiProvider.api(this).login(new ApiModels.LoginRequest(email, password))
                .enqueue(new Callback<>() {
                    @Override public void onResponse(Call<ApiModels.AuthResponse> call, Response<ApiModels.AuthResponse> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            Toast.makeText(LoginActivity.this, NetErrors.message(response.errorBody(), "Не удалось войти"), Toast.LENGTH_LONG).show();
                            return;
                        }
                        acceptTokens(response.body(), password);
                    }
                    @Override public void onFailure(Call<ApiModels.AuthResponse> call, Throwable error) {
                        Toast.makeText(LoginActivity.this, "Ошибка сети: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void acceptTokens(ApiModels.AuthResponse auth, String currentPassword) {
        try {
            SessionManager.saveTokens(auth.accessToken, auth.refreshToken);
            SessionManager.setPasswordChangeRequired(auth.mustChangePassword);
            ApiProvider.api(this).me().enqueue(new Callback<>() {
                @Override public void onResponse(Call<ApiModels.CurrentUser> call, Response<ApiModels.CurrentUser> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        SessionManager.clear();
                        Toast.makeText(LoginActivity.this, "Не удалось загрузить профиль", Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (auth.mustChangePassword || response.body().mustChangePassword) {
                        Intent intent = new Intent(LoginActivity.this, ChangePasswordActivity.class);
                        if (currentPassword != null) intent.putExtra(ChangePasswordActivity.EXTRA_OLD_PASSWORD, currentPassword);
                        startActivity(intent);
                    } else {
                        startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    }
                    finish();
                }
                @Override public void onFailure(Call<ApiModels.CurrentUser> call, Throwable error) {
                    Toast.makeText(LoginActivity.this, "Не удалось загрузить профиль", Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception exception) {
            SessionManager.clear();
            Toast.makeText(this, "Не удалось безопасно сохранить сессию", Toast.LENGTH_LONG).show();
        }
    }
}
