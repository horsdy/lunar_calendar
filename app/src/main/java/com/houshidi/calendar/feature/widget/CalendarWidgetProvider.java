package com.houshidi.calendar.feature.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

import com.houshidi.calendar.MainActivity;
import com.houshidi.calendar.R;
import com.houshidi.calendar.domain.lunar.LunarCalendarHelper;
import com.houshidi.calendar.feature.icon.DynamicLauncherIconManager;

import java.util.Calendar;

public class CalendarWidgetProvider extends AppWidgetProvider {

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        // 系统日期/时间/时区变更、开机、覆盖安装或小组件恢复时立即刷新并重排午夜与周期任务
        if (Intent.ACTION_DATE_CHANGED.equals(action)
                || "android.intent.action.TIME_SET".equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_RESTORED.equals(action)) {
            DailyRefreshScheduler.refreshNow(context);
            DailyRefreshScheduler.scheduleAll(context);
        }
    }

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        // 首次添加桌面小组件时立即注册午夜闹钟与 WorkManager，即使从未打开主应用也能跨天刷新
        DailyRefreshScheduler.scheduleAll(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        DynamicLauncherIconManager.syncIconForToday(context);
        DailyRefreshScheduler.scheduleAll(context);
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager,
                                          int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
        updateAppWidget(context, appWidgetManager, appWidgetId);
        DailyRefreshScheduler.scheduleAll(context);
    }

    /** 刷新桌面上所有本应用的小组件 */
    public static void updateAllWidgets(Context context) {
        Context appContext = context.getApplicationContext();
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(appContext);
        int[] appWidgetIds = appWidgetManager.getAppWidgetIds(
                new ComponentName(appContext, CalendarWidgetProvider.class));
        for (int id : appWidgetIds) {
            updateAppWidget(appContext, appWidgetManager, id);
        }
    }

    public static void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        Calendar cal = Calendar.getInstance();

        // W-002: 第一行公历 月/日 星期 由 widget_calendar.xml 中的 TextClock 原生驱动，
        // 即使 App 进程被系统杀死或长时间未打开也能在 00:00 自动刷新。

        // W-002: 第二行 农历 月/日。用当日 0 点的时间戳算农历，与公历“日期”一致，避免改日期后农历不跟变
        Calendar dayStart = Calendar.getInstance();
        dayStart.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        dayStart.set(Calendar.MILLISECOND, 0);
        LunarCalendarHelper.LunarDate lunar = LunarCalendarHelper.fromGregorian(dayStart.getTimeInMillis());
        String lunarStr = formatLunarForWidget(context, lunar);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_calendar);
        views.setTextViewText(R.id.widget_tv_lunar, lunarStr);

        // W-006: 点击打开主应用
        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    private static String formatLunarForWidget(Context context, LunarCalendarHelper.LunarDate lunar) {
        String monthName = context.getString(
            context.getResources().getIdentifier("lunar_month_" + lunar.month, "string", context.getPackageName())
        );
        if (lunar.isLeap) monthName = context.getString(R.string.lunar_leap_prefix) + monthName;

        String dayName = getLunarDayName(context, lunar.day);
        return monthName + dayName;
    }

    private static String getLunarDayName(Context context, int day) {
        if (day <= 10) return context.getString(R.string.lunar_day_chu) + getDigit(day);
        if (day < 20) return context.getString(R.string.lunar_day_shi) + getDigit(day % 10);
        if (day == 20) return "二十";
        if (day < 30) return context.getString(R.string.lunar_day_nian) + getDigit(day % 10);
        if (day == 30) return context.getString(R.string.lunar_day_san);
        return "";
    }

    private static String getDigit(int d) {
        String[] digits = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十"};
        return digits[d];
    }
}
