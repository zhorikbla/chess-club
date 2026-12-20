package ru.mirea.chessclub.android.util;

public final class PasswordRules {
    private PasswordRules() { }
    public static boolean isValidLength(String value) {
        return value != null && value.length() >= 12 && value.length() <= 128;
    }
}
