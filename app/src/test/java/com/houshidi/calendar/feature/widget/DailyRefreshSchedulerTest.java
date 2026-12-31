package com.houshidi.calendar.feature.widget;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

public class DailyRefreshSchedulerTest {

    @Test
    public void nextMidnight_rollsOverYearCorrectly() {
        Calendar dec31 = Calendar.getInstance();
        dec31.set(2026, Calendar.DECEMBER, 31, 23, 59, 50);
        dec31.set(Calendar.MILLISECOND, 0);

        long nextMillis = DailyRefreshScheduler.calculateNextMidnightTriggerMillis(dec31);
        Calendar next = Calendar.getInstance();
        next.setTimeInMillis(nextMillis);

        assertEquals(2027, next.get(Calendar.YEAR));
        assertEquals(Calendar.JANUARY, next.get(Calendar.MONTH));
        assertEquals(1, next.get(Calendar.DAY_OF_MONTH));
        assertEquals(0, next.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, next.get(Calendar.MINUTE));
        assertEquals(5, next.get(Calendar.SECOND));
    }

    @Test
    public void delayToNextMidnight_isAccurateAndPositive() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 30, 23, 59, 0);
        cal.set(Calendar.MILLISECOND, 0);

        long delayMs = DailyRefreshScheduler.calculateDelayToNextMidnightMillis(cal);
        assertEquals(65_000L, delayMs);
    }
}
