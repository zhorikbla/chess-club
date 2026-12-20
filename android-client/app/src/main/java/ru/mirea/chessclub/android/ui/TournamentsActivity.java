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
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.util.NetErrors;
import ru.mirea.chessclub.android.util.Ui;
import ru.mirea.chessclub.android.util.StatusLabels;
import ru.mirea.chessclub.android.util.RegistrationRules;

public class TournamentsActivity extends AppCompatActivity {
    private LinearLayout content;
    private boolean admin;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ApiProvider.api(this).me().enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.CurrentUser> call, Response<ApiModels.CurrentUser> response) {
                admin = response.isSuccessful() && response.body() != null && response.body().hasRole("ADMIN");
                renderBase(); load();
            }
            @Override public void onFailure(Call<ApiModels.CurrentUser> call, Throwable error) { renderBase(); load(); }
        });
    }
    private void renderBase() {
        content = Ui.column(this);
        content.addView(Ui.title(this, "Турниры и справочник"));
        if (admin) content.addView(Ui.button(this, "Добавить турнир", v -> edit(null)));
        content.addView(Ui.button(this, "Обновить", v -> load()));
        setContentView(Ui.scroll(this, content));
    }
    private void load() {
        if (content == null) return;
        Map<String, String> query = new HashMap<>(); query.put("page", "0"); query.put("size", "100"); query.put("sort", "startDate,asc");
        ApiProvider.api(this).tournaments(query).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Page<ApiModels.Tournament>> call, Response<ApiModels.Page<ApiModels.Tournament>> response) {
                if (!response.isSuccessful() || response.body() == null) { Toast.makeText(TournamentsActivity.this, "Не удалось загрузить турниры", Toast.LENGTH_LONG).show(); return; }
                int fixedViews = admin ? 3 : 2;
                content.removeViews(fixedViews, Math.max(0, content.getChildCount() - fixedViews));
                for (ApiModels.Tournament t : response.body().content) {
                    String date = t.startDate + (t.startDate != null && !t.startDate.equals(t.endDate) ? " — " + t.endDate : "");
                    String summary = t.title + "\n" + t.timeControl + " · " + date + "\n" + StatusLabels.label(t.status) + " · мест: " + t.maxParticipants + (t.active ? "" : " · отключён");
                    content.addView(Ui.label(TournamentsActivity.this, summary));
                    if (admin) {
                        LinearLayout row = new LinearLayout(TournamentsActivity.this);
                        row.addView(Ui.button(TournamentsActivity.this, "Изменить", v -> edit(t)), new LinearLayout.LayoutParams(0, -2, 1));
                        row.addView(Ui.button(TournamentsActivity.this, t.active ? "Отключить" : "Включить", v -> setActive(t)), new LinearLayout.LayoutParams(0, -2, 1));
                        content.addView(row);
                    }
                }
            }
            @Override public void onFailure(Call<ApiModels.Page<ApiModels.Tournament>> call, Throwable error) { Toast.makeText(TournamentsActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }

    private void edit(ApiModels.Tournament tournament) {
        LinearLayout form = new LinearLayout(this); form.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0); form.setOrientation(LinearLayout.VERTICAL);
        EditText title = Ui.input(this, "Название"); form.addView(title);
        EditText start = Ui.input(this, "Дата начала: ГГГГ-ММ-ДД"); form.addView(start);
        EditText end = Ui.input(this, "Дата окончания: ГГГГ-ММ-ДД"); form.addView(end);
        EditText places = Ui.input(this, "Максимум участников"); places.setInputType(InputType.TYPE_CLASS_NUMBER); form.addView(places);
        EditText control = Ui.input(this, "Контроль: BULLET, BLITZ, RAPID, CLASSICAL"); form.addView(control);
        EditText status = Ui.input(this, "Статус: REGISTRATION_OPEN и т. д."); form.addView(status);
        EditText minRating = Ui.input(this, "Минимальный рейтинг (пусто — без лимита)"); minRating.setInputType(InputType.TYPE_CLASS_NUMBER); form.addView(minRating);
        EditText maxRating = Ui.input(this, "Максимальный рейтинг (пусто — без лимита)"); maxRating.setInputType(InputType.TYPE_CLASS_NUMBER); form.addView(maxRating);
        if (tournament != null) {
            title.setText(tournament.title); start.setText(tournament.startDate); end.setText(tournament.endDate);
            places.setText(String.valueOf(tournament.maxParticipants)); control.setText(tournament.timeControl); status.setText(tournament.status);
            if (tournament.minRating != null) minRating.setText(String.valueOf(tournament.minRating));
            if (tournament.maxRating != null) maxRating.setText(String.valueOf(tournament.maxRating));
        } else status.setText("REGISTRATION_OPEN");
        new AlertDialog.Builder(this).setTitle(tournament == null ? "Новый турнир" : "Изменить турнир")
                .setView(form).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", (dialog, which) -> {
                    try {
                        String titleValue = title.getText().toString().trim();
                        String controlValue = control.getText().toString().trim().toUpperCase();
                        String statusValue = status.getText().toString().trim().toUpperCase();
                        if (titleValue.isEmpty()) { title.setError("Введите название"); return; }
                        if (!java.util.Arrays.asList("BULLET", "BLITZ", "RAPID", "CLASSICAL").contains(controlValue)) {
                            control.setError("Выберите BULLET, BLITZ, RAPID или CLASSICAL"); return;
                        }
                        if (!java.util.Arrays.asList("REGISTRATION_OPEN", "REGISTRATION_CLOSED", "IN_PROGRESS", "FINISHED", "CANCELLED").contains(statusValue)) {
                            status.setError("Укажите существующий статус турнира"); return;
                        }
                        java.time.LocalDate startDate = java.time.LocalDate.parse(start.getText().toString().trim());
                        java.time.LocalDate endDate = java.time.LocalDate.parse(end.getText().toString().trim());
                        if (endDate.isBefore(startDate)) { end.setError("Окончание раньше начала"); return; }
                        int capacity = Integer.parseInt(places.getText().toString().trim());
                        if (capacity < 2 || capacity > 500) { places.setError("От 2 до 500 участников"); return; }
                        Integer minValue = minRating.getText().toString().trim().isEmpty() ? null : Integer.valueOf(minRating.getText().toString().trim());
                        Integer maxValue = maxRating.getText().toString().trim().isEmpty() ? null : Integer.valueOf(maxRating.getText().toString().trim());
                        if (!RegistrationRules.isRatingRangeValid(minValue, maxValue)) {
                            minRating.setError("Рейтинг 0–3500, минимум не выше максимума"); return;
                        }
                        Map<String, Object> body = new HashMap<>(); body.put("title", titleValue);
                        body.put("timeControl", controlValue);
                        body.put("startDate", startDate.toString()); body.put("endDate", endDate.toString());
                        body.put("maxParticipants", capacity);
                        body.put("minRating", minValue);
                        body.put("maxRating", maxValue);
                        body.put("status", statusValue);
                        Call<ApiModels.Tournament> request = tournament == null ? ApiProvider.api(this).createTournament(body) : ApiProvider.api(this).updateTournament(tournament.id, body);
                        request.enqueue(new Callback<>() {
                            @Override public void onResponse(Call<ApiModels.Tournament> c, Response<ApiModels.Tournament> r) { if (!r.isSuccessful()) Toast.makeText(TournamentsActivity.this, NetErrors.message(r.errorBody(), "Не удалось сохранить"), Toast.LENGTH_LONG).show(); else load(); }
                            @Override public void onFailure(Call<ApiModels.Tournament> c, Throwable e) { Toast.makeText(TournamentsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
                        });
                    } catch (RuntimeException e) { Toast.makeText(this, "Проверь даты и числа", Toast.LENGTH_LONG).show(); }
                }).show();
    }
    private void setActive(ApiModels.Tournament t) {
        Map<String, Object> body = new HashMap<>(); body.put("active", !t.active);
        ApiProvider.api(this).setTournamentActive(t.id, body).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Tournament> c, Response<ApiModels.Tournament> r) { if (r.isSuccessful()) load(); else Toast.makeText(TournamentsActivity.this, "Не удалось изменить турнир", Toast.LENGTH_LONG).show(); }
            @Override public void onFailure(Call<ApiModels.Tournament> c, Throwable e) { Toast.makeText(TournamentsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
}
