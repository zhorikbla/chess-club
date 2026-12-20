package ru.mirea.chessclub.android;

import org.junit.Test;
import static org.junit.Assert.*;
import ru.mirea.chessclub.android.util.StatusLabels;

public class StatusLabelsTest {
    @Test public void convertsBackendRegistrationStatusToRussian() {
        assertEquals("На рассмотрении", StatusLabels.label("PENDING"));
        assertEquals("Подтверждена", StatusLabels.label("CONFIRMED"));
    }
}
