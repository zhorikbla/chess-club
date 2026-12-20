package ru.mirea.chessclub.android.util;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class Ui {
    private Ui() { }
    public static int dp(Context c, int value) { return (int) (value * c.getResources().getDisplayMetrics().density + 0.5f); }
    public static LinearLayout column(Context c) {
        LinearLayout layout = new LinearLayout(c);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 20));
        return layout;
    }
    public static ScrollView scroll(Context c, LinearLayout content) {
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.addView(content);
        return scroll;
    }
    public static TextView title(Context c, String value) {
        TextView view = new TextView(c);
        view.setText(value);
        view.setTextSize(24);
        view.setTypeface(null, Typeface.BOLD);
        view.setTextColor(0xff222222);
        view.setPadding(0, dp(c, 6), 0, dp(c, 12));
        return view;
    }
    public static TextView label(Context c, String value) {
        TextView view = new TextView(c);
        view.setText(value);
        view.setTextSize(15);
        view.setTextColor(0xff4a4a4a);
        view.setPadding(0, dp(c, 7), 0, dp(c, 7));
        return view;
    }
    public static EditText input(Context c, String hint) {
        EditText view = new EditText(c);
        view.setSingleLine(true);
        view.setHint(hint);
        return view;
    }
    public static Button button(Context c, String text, View.OnClickListener listener) {
        Button button = new Button(c);
        button.setText(text);
        button.setOnClickListener(listener);
        return button;
    }
    public static void space(Context c, LinearLayout parent, int height) {
        View view = new View(c);
        parent.addView(view, new LinearLayout.LayoutParams(-1, dp(c, height)));
    }
}
