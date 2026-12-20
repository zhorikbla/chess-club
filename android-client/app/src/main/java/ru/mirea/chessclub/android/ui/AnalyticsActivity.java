package ru.mirea.chessclub.android.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.util.Ui;

public class AnalyticsActivity extends AppCompatActivity {
    private LinearLayout content;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        content = Ui.column(this);
        content.addView(Ui.title(this, "Аналитика"));
        content.addView(Ui.label(this, "Загружаем данные…"));
        setContentView(Ui.scroll(this, content));
        ApiProvider.api(this).analytics().enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Analytics> call, Response<ApiModels.Analytics> response) {
                content.removeAllViews();
                content.addView(Ui.title(AnalyticsActivity.this, "Аналитика заявок"));
                if (!response.isSuccessful() || response.body() == null) {
                    content.addView(Ui.label(AnalyticsActivity.this, "Нет доступа или не удалось загрузить аналитику"));
                    return;
                }
                ApiModels.Analytics a = response.body();
                line("Всего заявок: " + a.total);
                line("Активные: " + a.active);
                line("В архиве: " + a.archived);
                line("Рейтинг подходит: " + a.ratingEligible);
                line("Средний рейтинг: " + (a.averagePlayerRating == null ? "—" : a.averagePlayerRating));
                groups("По статусу", a.byStatus);
                groups("По рейтингу", a.byRatingEligibility);
                if (a.byTournament != null) {
                    content.addView(Ui.title(AnalyticsActivity.this, "По турнирам"));
                    for (ApiModels.TournamentGroup group : a.byTournament) line(group.title + ": " + group.count);
                }
            }
            @Override public void onFailure(Call<ApiModels.Analytics> call, Throwable error) { Toast.makeText(AnalyticsActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void line(String value) { content.addView(Ui.label(this, value)); }
    private void groups(String title, java.util.List<ApiModels.Group> groups) {
        content.addView(Ui.title(this, title));
        if (groups != null) for (ApiModels.Group group : groups) line(group.name + ": " + group.count);
    }
}
