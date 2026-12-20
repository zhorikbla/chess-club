package ru.mirea.chessclub.android.util;

import java.util.HashMap;
import java.util.Map;

public final class StatusLabels {
    private static final Map<String, String> LABELS = new HashMap<>();
    static {
        LABELS.put("PENDING", "На рассмотрении");
        LABELS.put("CONFIRMED", "Подтверждена");
        LABELS.put("REJECTED", "Отклонена");
        LABELS.put("CANCELLED", "Отменено");
        LABELS.put("REGISTRATION_OPEN", "Регистрация открыта");
        LABELS.put("REGISTRATION_CLOSED", "Регистрация закрыта");
        LABELS.put("IN_PROGRESS", "Идёт");
        LABELS.put("FINISHED", "Завершён");
    }
    private StatusLabels() { }
    public static String label(String status) { return LABELS.getOrDefault(status, status == null ? "—" : status); }
}
