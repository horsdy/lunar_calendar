package com.houshidi.calendar.domain.lunar;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/**
 * 传统黄历辅助类（基于 cn.6tail:lunar 离线计算）：
 * 提供中国传统干支纪年法-生肖（按农历正月初一换年）及每日农历宜、忌。
 */
public final class ChineseAlmanacHelper {

    public static final class AlmanacInfo {
        public final String ganZhiYear;   // 如：丙午
        public final String zodiac;       // 如：马
        public final List<String> yiList; // 今日宜
        public final List<String> jiList; // 今日忌

        public AlmanacInfo(String ganZhiYear, String zodiac, List<String> yiList, List<String> jiList) {
            this.ganZhiYear = ganZhiYear;
            this.zodiac = zodiac;
            this.yiList = yiList != null ? yiList : Collections.emptyList();
            this.jiList = jiList != null ? jiList : Collections.emptyList();
        }

        /** 格式化为：丙午年-属马 */
        public String getGanZhiZodiacText() {
            return ganZhiYear + "年-属" + zodiac;
        }

        /** 将宜条目拼接为空格分隔文本 */
        public String getYiText() {
            return joinItems(yiList);
        }

        /** 将忌条目拼接为空格分隔文本 */
        public String getJiText() {
            return joinItems(jiList);
        }

        private static String joinItems(List<String> items) {
            if (items == null || items.isEmpty()) {
                return "无";
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < items.size(); i++) {
                String item = items.get(i);
                if (item == null || item.trim().isEmpty()) continue;
                if (sb.length() > 0) sb.append(" ");
                sb.append(item.trim());
            }
            return sb.length() > 0 ? sb.toString() : "无";
        }
    }

    private ChineseAlmanacHelper() {
    }

    /** 根据时间戳（按设备本地时区公历日期）获取当日黄历信息 */
    public static AlmanacInfo fromTimeMillis(long timeMillis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timeMillis);
        return fromGregorian(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
        );
    }

    /**
     * 根据公历年月日获取干支纪年、生肖（按农历正月初一换年）及每日宜忌。
     *
     * @param year  公历年（如 2026）
     * @param month 公历月（1~12）
     * @param day   公历日（1~31）
     */
    public static AlmanacInfo fromGregorian(int year, int month, int day) {
        Solar solar = Solar.fromYmd(year, month, day);
        Lunar lunar = solar.getLunar();
        // 按农历正月初一换年（与下方展示的农历月日保持一致）
        String ganZhiYear = lunar.getYearInGanZhi();
        String zodiac = lunar.getYearShengXiao();
        List<String> yiList = lunar.getDayYi();
        List<String> jiList = lunar.getDayJi();
        return new AlmanacInfo(ganZhiYear, zodiac, yiList, jiList);
    }
}
