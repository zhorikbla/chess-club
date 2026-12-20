package ru.mirea.chessclub.android.util;

import java.io.IOException;
import okhttp3.ResponseBody;

public final class NetErrors {
    private NetErrors() { }
    public static String message(ResponseBody body, String fallback) {
        if (body == null) return fallback;
        try {
            String value = body.string();
            if (value.trim().isEmpty()) return fallback;
            return value.replaceAll("(?s).*\\\"message\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");
        } catch (IOException exception) {
            return fallback;
        }
    }
}
