package ru.mirea.chessclub.android.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.util.NetErrors;
import ru.mirea.chessclub.android.util.Ui;

public class UsersActivity extends AppCompatActivity {
    private LinearLayout content;
    private EditText search;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        content = Ui.column(this);
        content.addView(Ui.title(this, "Пользователи"));
        search = Ui.input(this, "Поиск по имени или почте"); content.addView(search);
        content.addView(Ui.button(this, "Найти", v -> load()));
        content.addView(Ui.button(this, "Создать пользователя", v -> edit(null)));
        setContentView(Ui.scroll(this, content));
        load();
    }
    private void load() {
        Map<String, String> query = new HashMap<>(); query.put("page", "0"); query.put("size", "100");
        if (!search.getText().toString().trim().isEmpty()) query.put("search", search.getText().toString().trim());
        ApiProvider.api(this).users(query).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Page<ApiModels.User>> call, Response<ApiModels.Page<ApiModels.User>> response) {
                if (!response.isSuccessful() || response.body() == null) { Toast.makeText(UsersActivity.this, "Не удалось загрузить пользователей", Toast.LENGTH_LONG).show(); return; }
                content.removeViews(4, Math.max(0, content.getChildCount() - 4));
                for (ApiModels.User user : response.body().content) {
                    content.addView(Ui.label(UsersActivity.this, user.fullName + "\n" + user.email + " · " + user.rating + " · " + user.accessRoles + (user.active ? "" : " · отключён")));
                    LinearLayout row = new LinearLayout(this);
                    row.addView(Ui.button(this, "Изменить", v -> edit(user)), new LinearLayout.LayoutParams(0, -2, 1));
                    row.addView(Ui.button(this, "Сбросить пароль", v -> reset(user)), new LinearLayout.LayoutParams(0, -2, 1));
                    content.addView(row);
                }
            }
            @Override public void onFailure(Call<ApiModels.Page<ApiModels.User>> call, Throwable error) { Toast.makeText(UsersActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void edit(ApiModels.User user) {
        LinearLayout form = new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL); form.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        EditText name = Ui.input(this, "ФИО"); form.addView(name);
        EditText email = Ui.input(this, "Email"); form.addView(email);
        EditText rating = Ui.input(this, "Рейтинг"); rating.setInputType(InputType.TYPE_CLASS_NUMBER); form.addView(rating);
        EditText roles = Ui.input(this, "Роли через запятую: VIEWER, EDITOR, ADMIN"); form.addView(roles);
        EditText active = Ui.input(this, "Активен: true или false"); form.addView(active);
        if (user != null) { name.setText(user.fullName); email.setText(user.email); rating.setText(String.valueOf(user.rating)); roles.setText(user.accessRoles == null ? "" : String.join(",", user.accessRoles)); active.setText(String.valueOf(user.active)); }
        else { roles.setText("ROLE_VIEWER"); active.setText("true"); }
        new AlertDialog.Builder(this).setTitle(user == null ? "Новый пользователь" : "Изменить пользователя")
                .setView(form).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", (d, w) -> {
                    try {
                        Map<String, Object> body = new HashMap<>(); body.put("fullName", name.getText().toString().trim());
                        body.put("email", email.getText().toString().trim()); body.put("rating", Integer.parseInt(rating.getText().toString().trim()));
                        java.util.Set<String> access = new java.util.HashSet<>();
                        for (String part : roles.getText().toString().split(",")) if (!part.trim().isEmpty()) access.add(part.trim().replace("ROLE_", "").toUpperCase());
                        body.put("accessRoles", access); body.put("active", Boolean.parseBoolean(active.getText().toString().trim()));
                        if (user == null) saveNewUser(body); else updateUser(user.id, body);
                    } catch (RuntimeException exception) { Toast.makeText(this, "Проверь рейтинг и роли", Toast.LENGTH_LONG).show(); }
                }).show();
    }
    private void saveNewUser(Map<String, Object> body) {
        ApiProvider.api(this).createUser(body).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.TemporaryPassword> call, Response<ApiModels.TemporaryPassword> response) {
                if (!response.isSuccessful() || response.body() == null) { Toast.makeText(UsersActivity.this, NetErrors.message(response.errorBody(), "Не удалось создать пользователя"), Toast.LENGTH_LONG).show(); return; }
                new AlertDialog.Builder(UsersActivity.this).setTitle("Пользователь создан")
                        .setMessage("Временный пароль:\n" + response.body().temporaryPassword)
                        .setPositiveButton("Скопировал", (d, w) -> load()).show();
            }
            @Override public void onFailure(Call<ApiModels.TemporaryPassword> call, Throwable error) { Toast.makeText(UsersActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void updateUser(String id, Map<String, Object> body) {
        ApiProvider.api(this).updateUser(id, body).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.User> call, Response<ApiModels.User> response) {
                if (response.isSuccessful()) load(); else Toast.makeText(UsersActivity.this, NetErrors.message(response.errorBody(), "Не удалось сохранить"), Toast.LENGTH_LONG).show();
            }
            @Override public void onFailure(Call<ApiModels.User> call, Throwable error) { Toast.makeText(UsersActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void reset(ApiModels.User user) {
        new AlertDialog.Builder(this).setTitle("Сбросить пароль?").setMessage(user.email)
                .setNegativeButton("Отмена", null).setPositiveButton("Сбросить", (d, w) -> ApiProvider.api(this).resetPassword(user.id).enqueue(new Callback<>() {
                    @Override public void onResponse(Call<ApiModels.TemporaryPassword> c, Response<ApiModels.TemporaryPassword> r) {
                        if (r.isSuccessful() && r.body() != null) new AlertDialog.Builder(UsersActivity.this).setTitle("Временный пароль").setMessage(r.body().temporaryPassword).setPositiveButton("Закрыть", null).show();
                        else Toast.makeText(UsersActivity.this, "Сброс не выполнен", Toast.LENGTH_LONG).show();
                    }
                    @Override public void onFailure(Call<ApiModels.TemporaryPassword> c, Throwable e) { Toast.makeText(UsersActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
                })).show();
    }
}
