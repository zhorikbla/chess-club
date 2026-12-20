package ru.mirea.chessclub.android.security;

import android.content.Context;

public final class SessionManager {
    private static volatile String accessToken;
    private static volatile boolean passwordChangeRequired;
    private static RefreshTokenStore refreshStore;
    private static volatile Runnable expiryHandler;

    private SessionManager() { }

    public static synchronized void initialize(Context context) {
        if (refreshStore == null) refreshStore = new RefreshTokenStore(context);
    }

    public static String accessToken() { return accessToken; }
    public static boolean passwordChangeRequired() { return passwordChangeRequired; }
    public static void setPasswordChangeRequired(boolean required) { passwordChangeRequired = required; }
    public static void setExpiryHandler(Runnable handler) { expiryHandler = handler; }
    public static void notifyPasswordChangeRequired() {
        Runnable handler = expiryHandler;
        if (handler != null) handler.run();
    }
    public static void setAccessToken(String token) { accessToken = token; }
    public static String refreshToken() throws Exception { return refreshStore.read(); }

    public static synchronized void saveTokens(String access, String refresh) throws Exception {
        accessToken = access;
        if (refresh != null && !refresh.trim().isEmpty()) refreshStore.save(refresh);
    }

    public static synchronized void clear() {
        accessToken = null;
        passwordChangeRequired = false;
        if (refreshStore != null) refreshStore.clear();
    }

    public static void expire() {
        clear();
        notifyPasswordChangeRequired();
    }
}
