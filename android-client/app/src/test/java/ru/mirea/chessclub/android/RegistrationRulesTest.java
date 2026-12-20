package ru.mirea.chessclub.android;

import org.junit.Test;
import static org.junit.Assert.*;
import ru.mirea.chessclub.android.util.RegistrationRules;

public class RegistrationRulesTest {
    @Test public void acceptsOpenOrOrderedRatingRanges() {
        assertTrue(RegistrationRules.isRatingRangeValid(null, null));
        assertTrue(RegistrationRules.isRatingRangeValid(1000, 2000));
    }
    @Test public void rejectsOutOfBoundsOrReversedRanges() {
        assertFalse(RegistrationRules.isRatingRangeValid(2000, 1000));
        assertFalse(RegistrationRules.isRatingRangeValid(-1, null));
        assertFalse(RegistrationRules.isRatingRangeValid(null, 3501));
    }
}
