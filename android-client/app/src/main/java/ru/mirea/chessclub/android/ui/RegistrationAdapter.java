package ru.mirea.chessclub.android.ui;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import ru.mirea.chessclub.android.model.ApiModels;
import ru.mirea.chessclub.android.util.Ui;
import ru.mirea.chessclub.android.util.StatusLabels;

public class RegistrationAdapter extends RecyclerView.Adapter<RegistrationAdapter.Holder> {
    public interface Listener {
        void onOpen(ApiModels.Registration item);
        void onSelectionChanged(Set<String> ids);
    }
    private final Context context;
    private final Listener listener;
    private final List<ApiModels.Registration> items = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    public RegistrationAdapter(Context context, Listener listener) { this.context = context; this.listener = listener; }
    public void setItems(List<ApiModels.Registration> values) { items.clear(); if (values != null) items.addAll(values); selected.clear(); notifyDataSetChanged(); listener.onSelectionChanged(selected); }
    public Set<String> selectedIds() { return new HashSet<>(selected); }
    @Override public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
        LinearLayout row = new LinearLayout(context); row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(Ui.dp(context, 4), Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6));
        CheckBox check = new CheckBox(context); row.addView(check);
        TextView text = new TextView(context); text.setTextSize(15); text.setPadding(Ui.dp(context, 8), Ui.dp(context, 8), 0, Ui.dp(context, 8));
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        return new Holder(row, check, text);
    }
    @Override public void onBindViewHolder(Holder holder, int position) {
        ApiModels.Registration item = items.get(position);
        holder.text.setText("#" + item.code + " · " + item.playerName + " (" + item.playerRating + ")\n" + item.tournamentTitle + "\n" + StatusLabels.label(item.status) + (item.archived ? " · АРХИВ" : "") + (item.tags == null || item.tags.isEmpty() ? "" : "\nТеги: " + item.tags));
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(selected.contains(item.id));
        holder.check.setOnCheckedChangeListener((button, checked) -> {
            if (checked) selected.add(item.id); else selected.remove(item.id);
            listener.onSelectionChanged(selected);
        });
        holder.text.setOnClickListener(v -> listener.onOpen(item));
    }
    @Override public int getItemCount() { return items.size(); }
    static class Holder extends RecyclerView.ViewHolder {
        final CheckBox check; final TextView text;
        Holder(LinearLayout row, CheckBox check, TextView text) { super(row); this.check = check; this.text = text; }
    }
}
