package ru.mirea.chessclub.android.util;

public final class RegistrationRules {
    private RegistrationRules() { }
    public static boolean isRatingRangeValid(Integer minimum, Integer maximum) {
        if (minimum != null && (minimum < 0 || minimum > 3500)) return false;
        if (maximum != null && (maximum < 0 || maximum > 3500)) return false;
        return minimum == null || maximum == null || minimum <= maximum;
    }
}
