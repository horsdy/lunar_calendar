package com.houshidi.calendar.domain.lunar;

import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

public class ChineseAlmanacHelperTest {

    @Test
    public void ganZhiAndZodiac_matchesExample2026() {
        ChineseAlmanacHelper.AlmanacInfo info = ChineseAlmanacHelper.fromGregorian(2026, 12, 30);
        assertEquals("丙午", info.ganZhiYear);
        assertEquals("马", info.zodiac);
        assertEquals("丙午年-属马", info.getGanZhiZodiacText());
        assertNotNull(info.getYiText());
        assertFalse(info.getYiText().isEmpty());
        assertNotNull(info.getJiText());
        assertFalse(info.getJiText().isEmpty());
    }

    @Test
    public void ganZhiAndZodiac_switchesOnLunarNewYear() {
        // 2026-02-16 为农历乙巳年腊月廿九（除夕），2026-02-17 为农历丙午年正月初一
        ChineseAlmanacHelper.AlmanacInfo eve2026 = ChineseAlmanacHelper.fromGregorian(2026, 2, 16);
        assertEquals("乙巳年-属蛇", eve2026.getGanZhiZodiacText());

        ChineseAlmanacHelper.AlmanacInfo cny2026 = ChineseAlmanacHelper.fromGregorian(2026, 2, 17);
        assertEquals("丙午年-属马", cny2026.getGanZhiZodiacText());

        // 2027-02-05 为农历丙午年腊月廿九，2027-02-06 为农历丁未年正月初一
        ChineseAlmanacHelper.AlmanacInfo eve2027 = ChineseAlmanacHelper.fromGregorian(2027, 2, 5);
        assertEquals("丙午年-属马", eve2027.getGanZhiZodiacText());

        ChineseAlmanacHelper.AlmanacInfo cny2027 = ChineseAlmanacHelper.fromGregorian(2027, 2, 6);
        assertEquals("丁未年-属羊", cny2027.getGanZhiZodiacText());
    }

    @Test
    public void almanacInfo_emptyListFallsBackToWu() {
        ChineseAlmanacHelper.AlmanacInfo info = new ChineseAlmanacHelper.AlmanacInfo(
                "丙午", "马", Collections.emptyList(), null
        );
        assertEquals("丙午年-属马", info.getGanZhiZodiacText());
        assertEquals("无", info.getYiText());
        assertEquals("无", info.getJiText());
    }
}
