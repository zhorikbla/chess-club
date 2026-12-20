package ru.mirea.chessclub.android.ui;

import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.net.ApiProvider;
import ru.mirea.chessclub.android.util.NetErrors;
import ru.mirea.chessclub.android.util.Ui;
import ru.mirea.chessclub.android.util.StatusLabels;

public class RegistrationsActivity extends AppCompatActivity implements RegistrationAdapter.Listener {
    private static final List<String> STATUSES = Arrays.asList("Все статусы", "PENDING", "CONFIRMED", "REJECTED", "CANCELLED");
    private LinearLayout root;
    private RecyclerView list;
    private SwipeRefreshLayout swipe;
    private RegistrationAdapter adapter;
    private EditText search;
    private Spinner status;
    private CheckBox archived;
    private CheckBox eligible;
    private int page;
    private boolean admin;
    private boolean editor;
    private boolean viewer;
    private ApiModels.CurrentUser currentUser;
    private Set<String> selected = new HashSet<>();
    private byte[] importBytes;
    private String importMode = "NEW_ONLY";
    private final ActivityResultLauncher<String[]> openCsv = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onCsvPicked);
    private final ActivityResultLauncher<String> saveCsv = registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), this::saveCsvToUri);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ApiProvider.api(this).me().enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.CurrentUser> call, Response<ApiModels.CurrentUser> response) {
                if (!response.isSuccessful() || response.body() == null) { Toast.makeText(RegistrationsActivity.this, "Не удалось загрузить профиль", Toast.LENGTH_LONG).show(); finish(); return; }
                currentUser = response.body(); admin = currentUser.hasRole("ADMIN"); editor = currentUser.hasRole("EDITOR") || admin; viewer = currentUser.hasRole("VIEWER");
                buildScreen(); load();
            }
            @Override public void onFailure(Call<ApiModels.CurrentUser> call, Throwable error) { Toast.makeText(RegistrationsActivity.this, "Нет связи с сервером", Toast.LENGTH_LONG).show(); finish(); }
        });
    }

    private void buildScreen() {
        root = Ui.column(this);
        root.addView(Ui.title(this, "Заявки"));
        search = Ui.input(this, "Поиск: игрок, турнир или код"); root.addView(search);
        status = new Spinner(this); status.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, STATUSES)); root.addView(status);
        archived = new CheckBox(this); archived.setText("Показывать архивные"); root.addView(archived);
        eligible = new CheckBox(this); eligible.setText("Рейтинг подходит"); root.addView(eligible);
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.addView(Ui.button(this, "Применить фильтры", v -> { page = 0; load(); }), new LinearLayout.LayoutParams(0, -2, 1));
        filterRow.addView(Ui.button(this, "Сбросить", v -> { search.setText(""); status.setSelection(0); archived.setChecked(false); eligible.setChecked(false); page = 0; load(); }), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(filterRow);
        LinearLayout actions = new LinearLayout(this);
        if (viewer) actions.addView(Ui.button(this, "Подать заявку", v -> createForTournament()));
        if (editor) {
            actions.addView(Ui.button(this, "Импорт CSV", v -> openCsv.launch(new String[]{"text/*", "application/vnd.ms-excel"})));
            actions.addView(Ui.button(this, "Экспорт CSV", v -> exportCsv()));
            actions.addView(Ui.button(this, "Массовое действие", v -> bulkAction()));
        }
        root.addView(actions);
        swipe = new SwipeRefreshLayout(this);
        list = new RecyclerView(this); list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RegistrationAdapter(this, this); list.setAdapter(adapter);
        swipe.addView(list, new ViewGroup.LayoutParams(-1, -1));
        root.addView(swipe, new LinearLayout.LayoutParams(-1, 0, 1));
        swipe.setOnRefreshListener(() -> load());
        LinearLayout nav = new LinearLayout(this);
        nav.addView(Ui.button(this, "Назад", v -> { if (page > 0) { page--; load(); } }), new LinearLayout.LayoutParams(0, -2, 1));
        nav.addView(Ui.button(this, "Дальше", v -> { page++; load(); }), new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(nav);
        setContentView(root);
    }

    private Map<String, String> filters() {
        Map<String, String> query = new HashMap<>(); query.put("page", String.valueOf(page)); query.put("size", "20"); query.put("sort", "registeredAt,desc");
        if (search != null && !search.getText().toString().trim().isEmpty()) query.put("search", search.getText().toString().trim());
        if (status != null && status.getSelectedItemPosition() > 0) query.put("status", String.valueOf(status.getSelectedItem()));
        if (archived != null) query.put(admin || editor ? "archived" : "includeArchived", String.valueOf(archived.isChecked()));
        if (eligible != null && eligible.isChecked()) query.put("ratingEligible", "true");
        return query;
    }

    private void load() {
        if (adapter == null) return;
        Call<ApiModels.Page<ApiModels.Registration>> request = editor
                ? ApiProvider.api(this).registrations(filters())
                : ApiProvider.api(this).myRegistrations(filters());
        request.enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Page<ApiModels.Registration>> call, Response<ApiModels.Page<ApiModels.Registration>> response) {
                swipe.setRefreshing(false);
                if (!response.isSuccessful() || response.body() == null) { Toast.makeText(RegistrationsActivity.this, NetErrors.message(response.errorBody(), "Не удалось загрузить заявки"), Toast.LENGTH_LONG).show(); return; }
                adapter.setItems(response.body().content);
                if (response.body().content.isEmpty() && page > 0) { page--; }
            }
            @Override public void onFailure(Call<ApiModels.Page<ApiModels.Registration>> call, Throwable error) { swipe.setRefreshing(false); Toast.makeText(RegistrationsActivity.this, "Ошибка сети: " + error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }

    @Override public void onOpen(ApiModels.Registration item) { showDetails(item); }
    @Override public void onSelectionChanged(Set<String> ids) { selected = new HashSet<>(ids); }

    private void showDetails(ApiModels.Registration r) {
        String info = "Код: " + r.code + "\nИгрок: " + r.playerName + " · рейтинг " + r.playerRating
                + "\nТурнир: " + r.tournamentTitle + "\nСтатус: " + StatusLabels.label(r.status)
                + "\nДата: " + r.registeredAt + "\nРейтинг допуска: " + r.ratingEligible
                + "\nАрхив: " + r.archived + "\nТеги: " + r.tags + "\nВерсия: " + r.version;
        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle("Заявка " + r.code).setMessage(info).setPositiveButton("Закрыть", null);
        if (editor && !r.archived) {
            dialog.setNeutralButton("Статус", (d, w) -> chooseStatus(r));
            dialog.setNegativeButton("Действия", (d, w) -> detailActions(r));
        } else if (editor && r.archived) {
            dialog.setNegativeButton("Восстановить", (d, w) -> ApiProvider.api(this).restore(r.id).enqueue(mutationCallback("Заявка восстановлена")));
            if (admin) dialog.setNeutralButton("Удалить навсегда", (d, w) -> permanentDelete(r));
        }
        dialog.show();
    }

    private void detailActions(ApiModels.Registration r) {
        String[] options = {"Изменить данные", "Заметки", "Добавить тег", "В архив"};
        new AlertDialog.Builder(this).setTitle("Действия с заявкой").setItems(options, (d, which) -> {
            if (which == 0) editRegistration(r); else if (which == 1) notes(r); else if (which == 2) editTag(r, true); else archive(r);
        }).show();
    }

    private void chooseStatus(ApiModels.Registration r) {
        String[] values = {"PENDING", "CONFIRMED", "REJECTED", "CANCELLED"};
        new AlertDialog.Builder(this).setTitle("Новый статус").setItems(values, (d, which) -> setStatus(r, values[which])).setNegativeButton("Отмена", null).show();
    }

    private void setStatus(ApiModels.Registration r, String value) {
        Map<String, Object> body = new HashMap<>(); body.put("status", value);
        ApiProvider.api(this).changeStatus(r.id, body).enqueue(mutationCallback("Статус изменён"));
    }
    private void archive(ApiModels.Registration r) {
        new AlertDialog.Builder(this).setMessage("Переместить заявку в архив?").setNegativeButton("Отмена", null)
                .setPositiveButton("В архив", (d, w) -> ApiProvider.api(this).archive(r.id).enqueue(mutationCallback("Заявка архивирована"))).show();
    }
    private void permanentDelete(ApiModels.Registration r) {
        new AlertDialog.Builder(this).setMessage("Удалить архивную заявку навсегда?").setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> ApiProvider.api(this).deleteArchived(r.id).enqueue(mutationCallback("Заявка удалена"))).show();
    }
    private Callback<ApiModels.Registration> mutationCallback(String success) {
        return new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Registration> call, Response<ApiModels.Registration> response) { if (response.isSuccessful()) { Toast.makeText(RegistrationsActivity.this, success, Toast.LENGTH_SHORT).show(); load(); } else Toast.makeText(RegistrationsActivity.this, NetErrors.message(response.errorBody(), "Операция не выполнена"), Toast.LENGTH_LONG).show(); }
            @Override public void onFailure(Call<ApiModels.Registration> call, Throwable error) { Toast.makeText(RegistrationsActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        };
    }

    private void editRegistration(ApiModels.Registration r) {
        LinearLayout form = new LinearLayout(this); form.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0); form.setOrientation(LinearLayout.VERTICAL);
        EditText playerId = Ui.input(this, "ID игрока, пусто — без изменений"); form.addView(playerId);
        EditText tournamentId = Ui.input(this, "ID турнира, пусто — без изменений"); form.addView(tournamentId);
        Spinner statusField = new Spinner(this);
        String[] statusValues = {"PENDING", "CONFIRMED", "REJECTED", "CANCELLED"};
        statusField.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, statusValues));
        statusField.setSelection(java.util.Arrays.asList(statusValues).indexOf(r.status));
        form.addView(statusField);
        new AlertDialog.Builder(this).setTitle("Изменить заявку").setMessage("Оставьте ID пустым, чтобы не менять. Версия " + r.version)
                .setView(form).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", (d, w) -> {
                    Map<String, Object> body = new HashMap<>(); body.put("playerId", playerId.getText().toString().trim().isEmpty() ? r.playerId : playerId.getText().toString().trim());
                    body.put("tournamentId", tournamentId.getText().toString().trim().isEmpty() ? r.tournamentId : tournamentId.getText().toString().trim());
                    body.put("status", String.valueOf(statusField.getSelectedItem())); body.put("version", r.version);
                    ApiProvider.api(this).updateRegistration(r.id, body).enqueue(mutationCallback("Заявка изменена"));
                }).show();
    }

    private void createForTournament() {
        Map<String, String> query = new HashMap<>(); query.put("page", "0"); query.put("size", "100"); query.put("sort", "startDate,asc");
        ApiProvider.api(this).references(query).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.Page<ApiModels.Tournament>> call, Response<ApiModels.Page<ApiModels.Tournament>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().content.isEmpty()) { Toast.makeText(RegistrationsActivity.this, "Турниры не найдены", Toast.LENGTH_LONG).show(); return; }
                java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Moscow"));
                List<ApiModels.Tournament> values = new ArrayList<>();
                for (ApiModels.Tournament tournament : response.body().content) {
                    try {
                        if (tournament.active && "REGISTRATION_OPEN".equals(tournament.status)
                                && java.time.LocalDate.parse(tournament.startDate).isAfter(today)) {
                            values.add(tournament);
                        }
                    } catch (RuntimeException ignored) { }
                }
                if (values.isEmpty()) { Toast.makeText(RegistrationsActivity.this, "Сейчас нет турниров с открытой регистрацией", Toast.LENGTH_LONG).show(); return; }
                String[] labels = new String[values.size()]; for (int i = 0; i < values.size(); i++) labels[i] = values.get(i).title + " · " + values.get(i).startDate;
                new AlertDialog.Builder(RegistrationsActivity.this).setTitle("Выберите турнир").setItems(labels, (d, which) -> {
                    Map<String, Object> body = new HashMap<>(); body.put("tournamentId", values.get(which).id);
                    ApiProvider.api(RegistrationsActivity.this).createRegistration(body).enqueue(new Callback<>() {
                        @Override public void onResponse(Call<ApiModels.Registration> c, Response<ApiModels.Registration> r) { if (r.isSuccessful()) { Toast.makeText(RegistrationsActivity.this, "Заявка отправлена", Toast.LENGTH_SHORT).show(); load(); } else Toast.makeText(RegistrationsActivity.this, NetErrors.message(r.errorBody(), "Регистрация не выполнена"), Toast.LENGTH_LONG).show(); }
                        @Override public void onFailure(Call<ApiModels.Registration> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
                    });
                }).setNegativeButton("Отмена", null).show();
            }
            @Override public void onFailure(Call<ApiModels.Page<ApiModels.Tournament>> call, Throwable error) { Toast.makeText(RegistrationsActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }

    private void notes(ApiModels.Registration r) {
        ApiProvider.api(this).notes(r.id).enqueue(new Callback<>() {
            @Override public void onResponse(Call<List<ApiModels.Note>> call, Response<List<ApiModels.Note>> response) {
                List<ApiModels.Note> values = response.body() == null ? new ArrayList<>() : response.body();
                String[] labels = new String[values.size() + 1]; labels[0] = "Добавить заметку";
                for (int i = 0; i < values.size(); i++) labels[i + 1] = (values.get(i).pinned ? "📌 " : "") + values.get(i).authorName + ": " + values.get(i).body;
                new AlertDialog.Builder(RegistrationsActivity.this).setTitle("Заметки").setItems(labels, (d, which) -> { if (which == 0) editNote(r, null); else editNote(r, values.get(which - 1)); }).setNegativeButton("Закрыть", null).show();
            }
            @Override public void onFailure(Call<List<ApiModels.Note>> call, Throwable error) { Toast.makeText(RegistrationsActivity.this, error.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void editNote(ApiModels.Registration registration, ApiModels.Note note) {
        LinearLayout form = new LinearLayout(this); form.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0); form.setOrientation(LinearLayout.VERTICAL);
        EditText bodyField = new EditText(this); bodyField.setHint("Текст заметки"); bodyField.setMinLines(3); bodyField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE); form.addView(bodyField);
        CheckBox pinned = new CheckBox(this); pinned.setText("Закрепить"); form.addView(pinned);
        if (note != null) { bodyField.setText(note.body); pinned.setChecked(note.pinned); }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(note == null ? "Новая заметка" : "Заметка")
                .setView(form).setNegativeButton("Отмена", null).setPositiveButton(note == null ? "Создать" : "Сохранить", null)
                .setNeutralButton(note == null ? null : "Удалить", null).create();
        dialog.setOnShowListener(v -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
                if (bodyField.getText().toString().trim().isEmpty()) { bodyField.setError("Введите текст"); return; }
                Map<String, Object> payload = new HashMap<>(); payload.put("body", bodyField.getText().toString().trim()); payload.put("pinned", pinned.isChecked());
                Call<ApiModels.Note> request = note == null ? ApiProvider.api(this).addNote(registration.id, payload) : ApiProvider.api(this).updateNote(registration.id, note.id, payload);
                request.enqueue(new Callback<>() { @Override public void onResponse(Call<ApiModels.Note> c, Response<ApiModels.Note> r) { if (r.isSuccessful()) { dialog.dismiss(); notes(registration); } else Toast.makeText(RegistrationsActivity.this, NetErrors.message(r.errorBody(), "Не удалось сохранить заметку"), Toast.LENGTH_LONG).show(); } @Override public void onFailure(Call<ApiModels.Note> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); } });
            });
            if (note != null) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(button -> ApiProvider.api(this).deleteNote(registration.id, note.id).enqueue(new Callback<>() { @Override public void onResponse(Call<Void> c, Response<Void> r) { if (r.isSuccessful()) { dialog.dismiss(); notes(registration); } else Toast.makeText(RegistrationsActivity.this, "Не удалось удалить заметку", Toast.LENGTH_LONG).show(); } @Override public void onFailure(Call<Void> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); } }));
        });
        dialog.show();
    }
    private void editTag(ApiModels.Registration r, boolean add) {
        EditText field = Ui.input(this, "Тег (до 40 символов)");
        new AlertDialog.Builder(this).setTitle("Управление тегом").setMessage("Текущие: " + r.tags).setView(field)
                .setNegativeButton("Отмена", null).setNeutralButton("Удалить тег", (d, w) -> ApiProvider.api(this).removeTag(r.id, field.getText().toString().trim()).enqueue(new Callback<>() { @Override public void onResponse(Call<Set<String>> c, Response<Set<String>> response) { load(); } @Override public void onFailure(Call<Set<String>> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); } }))
                .setPositiveButton("Добавить", (d, w) -> { Map<String, Object> body = new HashMap<>(); body.put("tag", field.getText().toString().trim()); ApiProvider.api(this).addTag(r.id, body).enqueue(new Callback<>() { @Override public void onResponse(Call<Set<String>> c, Response<Set<String>> response) { if (response.isSuccessful()) load(); else Toast.makeText(RegistrationsActivity.this, NetErrors.message(response.errorBody(), "Не удалось добавить тег"), Toast.LENGTH_LONG).show(); } @Override public void onFailure(Call<Set<String>> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); } }); }).show();
    }

    private void bulkAction() {
        if (selected.isEmpty()) { Toast.makeText(this, "Отметьте заявки в списке", Toast.LENGTH_SHORT).show(); return; }
        String[] actions = {"В архив", "Восстановить", "Подтвердить", "Отклонить", "Добавить тег", "Удалить тег"};
        new AlertDialog.Builder(this).setTitle("Для " + selected.size() + " заявок").setItems(actions, (d, which) -> {
            Map<String, Object> body = new HashMap<>(); body.put("registrationIds", new ArrayList<>(selected));
            if (which == 0) body.put("action", "ARCHIVE"); else if (which == 1) body.put("action", "RESTORE");
            else if (which == 2 || which == 3) { body.put("action", "CHANGE_STATUS"); body.put("status", which == 2 ? "CONFIRMED" : "REJECTED"); }
            else { EditText tag = Ui.input(this, "Тег"); new AlertDialog.Builder(this).setTitle(actions[which]).setView(tag).setNegativeButton("Отмена", null).setPositiveButton("Выполнить", (x, y) -> { body.put("action", which == 4 ? "ADD_TAG" : "REMOVE_TAG"); body.put("tag", tag.getText().toString().trim()); sendBulk(body); }).show(); return; }
            sendBulk(body);
        }).show();
    }
    private void sendBulk(Map<String, Object> body) {
        ApiProvider.api(this).bulk(body).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.BulkResult> c, Response<ApiModels.BulkResult> r) { if (r.isSuccessful() && r.body() != null) Toast.makeText(RegistrationsActivity.this, "Успешно: " + r.body().successCount + ", ошибок: " + r.body().failureCount, Toast.LENGTH_LONG).show(); else Toast.makeText(RegistrationsActivity.this, NetErrors.message(r.errorBody(), "Массовая операция не выполнена"), Toast.LENGTH_LONG).show(); load(); }
            @Override public void onFailure(Call<ApiModels.BulkResult> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }

    private void onCsvPicked(Uri uri) {
        if (uri == null) return;
        try (InputStream input = getContentResolver().openInputStream(uri); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new java.io.IOException("File unavailable");
            byte[] buffer = new byte[8192]; int read; while ((read = input.read(buffer)) >= 0) output.write(buffer, 0, read);
            importBytes = output.toByteArray();
            String[] modes = {"Только новые записи", "Обновлять по коду заявки"};
            new AlertDialog.Builder(this).setTitle("Режим импорта").setItems(modes, (d, which) -> { importMode = which == 0 ? "NEW_ONLY" : "UPSERT_BY_CODE"; previewImport(); }).show();
        } catch (Exception exception) { Toast.makeText(this, "Не удалось прочитать файл", Toast.LENGTH_LONG).show(); }
    }
    private MultipartBody.Part filePart() {
        RequestBody body = RequestBody.create(importBytes, MediaType.parse("text/csv"));
        return MultipartBody.Part.createFormData("file", "registrations.csv", body);
    }
    private RequestBody modePart() { return RequestBody.create(importMode, MediaType.parse("text/plain")); }
    private void previewImport() {
        ApiProvider.api(this).previewCsv(filePart(), modePart()).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.CsvPreview> c, Response<ApiModels.CsvPreview> r) {
                if (!r.isSuccessful() || r.body() == null) { Toast.makeText(RegistrationsActivity.this, NetErrors.message(r.errorBody(), "Предварительная проверка не удалась"), Toast.LENGTH_LONG).show(); return; }
                ApiModels.CsvPreview preview = r.body();
                StringBuilder text = new StringBuilder("Корректных строк: ").append(preview.validRows).append("\nОшибок: ").append(preview.invalidRows);
                if (preview.rows != null) for (ApiModels.CsvRow row : preview.rows) if (!row.valid) text.append("\nСтрока ").append(row.row).append(": ").append(row.message);
                AlertDialog.Builder dialog = new AlertDialog.Builder(RegistrationsActivity.this).setTitle("Проверка CSV").setMessage(text.toString()).setNegativeButton("Отмена", null);
                if (preview.invalidRows == 0) dialog.setPositiveButton("Подтвердить импорт", (d, w) -> applyImport());
                dialog.show();
            }
            @Override public void onFailure(Call<ApiModels.CsvPreview> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void applyImport() {
        ApiProvider.api(this).applyCsv(filePart(), modePart()).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ApiModels.CsvApply> c, Response<ApiModels.CsvApply> r) { if (r.isSuccessful() && r.body() != null) Toast.makeText(RegistrationsActivity.this, "Создано " + r.body().created + ", обновлено " + r.body().updated + ", пропущено " + r.body().skipped, Toast.LENGTH_LONG).show(); else Toast.makeText(RegistrationsActivity.this, NetErrors.message(r.errorBody(), "Импорт не выполнен"), Toast.LENGTH_LONG).show(); load(); }
            @Override public void onFailure(Call<ApiModels.CsvApply> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
    private void exportCsv() { saveCsv.launch("registrations.csv"); }
    private void saveCsvToUri(Uri uri) {
        if (uri == null) return;
        ApiProvider.api(this).exportCsv(filters()).enqueue(new Callback<>() {
            @Override public void onResponse(Call<ResponseBody> c, Response<ResponseBody> r) {
                if (!r.isSuccessful() || r.body() == null) { Toast.makeText(RegistrationsActivity.this, "Экспорт не выполнен", Toast.LENGTH_LONG).show(); return; }
                try (InputStream input = r.body().byteStream(); java.io.OutputStream stream = getContentResolver().openOutputStream(uri)) {
                    if (stream == null) throw new java.io.IOException("Не удалось открыть файл для записи");
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) != -1) stream.write(buffer, 0, count);
                    Toast.makeText(RegistrationsActivity.this, "CSV сохранён", Toast.LENGTH_SHORT).show();
                }
                catch (Exception e) { Toast.makeText(RegistrationsActivity.this, "Не удалось сохранить CSV", Toast.LENGTH_LONG).show(); }
            }
            @Override public void onFailure(Call<ResponseBody> c, Throwable e) { Toast.makeText(RegistrationsActivity.this, e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }
}
