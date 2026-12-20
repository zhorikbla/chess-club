package ru.mirea.chessclub.android.ui;

import android.os.Bundle;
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
import ru.mirea.chessclub.android.util.Ui;

public class AuditActivity extends AppCompatActivity {
    private LinearLayout content;
    private EditText search;
    private int page;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        content = Ui.column(this); content.addView(Ui.title(this, "Журнал аудита"));
        search = Ui.input(this, "Поиск событий"); content.addView(search);
        content.addView(Ui.button(this, "Найти", v -> { page = 0; load(); }));
        setContentView(Ui.scroll(this, content)); load();
    }
    private void load() {
        Map<String, String> query = new HashMap<>(); query.put("page", String.valueOf(page)); query.put("size", "30");
        if (!search.getText().toString().trim().isEmpty()) query.put("search", search.getText().toString().trim());
        ApiProvider.api(this).audit(query).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Page<ApiModels.AuditEvent>> call, Response<ApiModels.Page<ApiModels.AuditEvent>> response) {
                if (!response.isSuccessful() || response.body() == null) { Toast.makeText(AuditActivity.this, "Не удалось загрузить журнал", Toast.LENGTH_LONG).show(); return; }
                ApiModels.Page<ApiModels.AuditEvent> result = response.body();
                content.removeViews(3, Math.max(0, content.getChildCount() - 3));
                content.addView(Ui.label(AuditActivity.this, "Страница " + (result.number + 1) + " из " + Math.max(1, result.totalPages)));
                for (ApiModels.AuditEvent event : result.content) content.addView(Ui.label(AuditActivity.this,
                        event.occurredAt + "\n" + event.eventType + " · " + event.entityType + "\n" + event.actorName + "\n" + event.description));
                LinearLayout nav = new LinearLayout(AuditActivity.this);
                android.widget.Button previous = Ui.button(AuditActivity.this, "Назад", v -> { if (page > 0) { page--; load(); } });
                previous.setEnabled(!result.first);
                android.widget.Button next = Ui.button(AuditActivity.this, "Дальше", v -> { if (!result.last) { page++; load(); } });
                next.setEnabled(!result.last); nav.addView(previous, new LinearLayout.LayoutParams(0, -2, 1)); nav.addView(next, new LinearLayout.LayoutParams(0, -2, 1)); content.addView(nav);
            }
            @Override public void onFailure(Call<ApiModels.Page<ApiModels.AuditEvent>> call, Throwable error) { Toast.makeText(AuditActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
}
