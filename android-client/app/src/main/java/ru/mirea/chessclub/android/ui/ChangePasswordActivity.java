package ru.mirea.chessclub.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.security.SessionManager;
import ru.mirea.chessclub.android.util.NetErrors;
import ru.mirea.chessclub.android.util.PasswordRules;
import ru.mirea.chessclub.android.util.Ui;

public class ChangePasswordActivity extends AppCompatActivity {
    public static final String EXTRA_OLD_PASSWORD = "old_password";
    private EditText oldPassword;
    private EditText newPassword;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = Ui.column(this);
        layout.addView(Ui.title(this, "Смена пароля"));
        layout.addView(Ui.label(this, "Новый пароль должен содержать не менее 12 символов."));
        oldPassword = Ui.input(this, "Текущий пароль");
        oldPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        String initial = getIntent().getStringExtra(EXTRA_OLD_PASSWORD);
        if (initial != null) oldPassword.setText(initial);
        layout.addView(oldPassword);
        newPassword = Ui.input(this, "Новый пароль");
        newPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(newPassword);
        layout.addView(Ui.button(this, "Сменить пароль", view -> change()));
        setContentView(Ui.scroll(this, layout));
    }

    private void change() {
        String oldValue = oldPassword.getText().toString();
        String newValue = newPassword.getText().toString();
        if (oldValue.trim().isEmpty() || !PasswordRules.isValidLength(newValue)) {
            Toast.makeText(this, "Проверьте текущий и новый пароль (12–128 символов)", Toast.LENGTH_LONG).show();
            return;
        }
        ApiProvider.api(this).changePassword(new ApiModels.ChangePasswordRequest(oldValue, newValue))
                .enqueue(new Callback<>() {
                    @Override public void onResponse(Call<ApiModels.ChangePasswordResponse> call, Response<ApiModels.ChangePasswordResponse> response) {
                        if (!response.isSuccessful()) {
                            Toast.makeText(ChangePasswordActivity.this, NetErrors.message(response.errorBody(), "Не удалось сменить пароль"), Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (response.body() != null && response.body().accessToken != null) {
                            SessionManager.setAccessToken(response.body().accessToken);
                        }
                        SessionManager.setPasswordChangeRequired(false);
                        startActivity(new Intent(ChangePasswordActivity.this, MainActivity.class));
                        finish();
                    }
                    @Override public void onFailure(Call<ApiModels.ChangePasswordResponse> call, Throwable error) {
                        Toast.makeText(ChangePasswordActivity.this, "Ошибка сети: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override public void onBackPressed() {
        SessionManager.clear();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
