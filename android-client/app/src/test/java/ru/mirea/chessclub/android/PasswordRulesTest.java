package ru.mirea.chessclub.android;

import org.junit.Test;
import static org.junit.Assert.*;
import ru.mirea.chessclub.android.util.PasswordRules;

public class PasswordRulesTest {
    @Test public void acceptsBoundaryValidPasswordLengths() {
        assertTrue(PasswordRules.isValidLength("123456789012"));
        assertTrue(PasswordRules.isValidLength("x".repeat(128)));
    }
    @Test public void rejectsShortAndLongPasswords() {
        assertFalse(PasswordRules.isValidLength("short"));
        assertFalse(PasswordRules.isValidLength("x".repeat(129)));
    }
}
