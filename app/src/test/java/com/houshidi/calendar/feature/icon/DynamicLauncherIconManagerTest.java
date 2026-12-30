package com.houshidi.calendar.feature.icon;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DynamicLauncherIconManagerTest {

    @Test
    public void aliasClassName_clampsAndFormatsCorrectly() {
        String pkg = "com.houshidi.calendar";
        assertEquals("com.houshidi.calendar.MainActivityDay1",
                DynamicLauncherIconManager.getAliasClassName(pkg, 1));
        assertEquals("com.houshidi.calendar.MainActivityDay15",
                DynamicLauncherIconManager.getAliasClassName(pkg, 15));
        assertEquals("com.houshidi.calendar.MainActivityDay31",
                DynamicLauncherIconManager.getAliasClassName(pkg, 31));
        assertEquals("com.houshidi.calendar.MainActivityDay1",
                DynamicLauncherIconManager.getAliasClassName(pkg, 0));
        assertEquals("com.houshidi.calendar.MainActivityDay31",
                DynamicLauncherIconManager.getAliasClassName(pkg, 32));
    }

    @Test
    public void defaultEnabledDay_is31Only() {
        assertTrue(DynamicLauncherIconManager.isDefaultEnabledDay(31));
        assertFalse(DynamicLauncherIconManager.isDefaultEnabledDay(1));
        assertFalse(DynamicLauncherIconManager.isDefaultEnabledDay(15));
    }

    @Test
    public void nextMidnight_rollsOverYearCorrectly() {
        Calendar dec31 = Calendar.getInstance();
        dec31.set(2026, Calendar.DECEMBER, 31, 23, 59, 50);
        dec31.set(Calendar.MILLISECOND, 0);

        long nextMillis = DynamicLauncherIconManager.calculateNextMidnightTriggerMillis(dec31);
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

        long delayMs = DynamicLauncherIconManager.calculateDelayToNextMidnightMillis(cal);
        // 23:59:00 -> 次日 00:00:05 = 65 秒 = 65000ms
        assertEquals(65_000L, delayMs);
    }
}
