package com.houshidi.calendar.feature.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/**
 * 统一调度桌面小组件跨天自动刷新（针对 App 被杀进程/未打开时的多重保障）：
 * 1. AlarmManager (RTC_WAKEUP + setAndAllowWhileIdle)：次日 00:00:05 准点唤醒并发送显式广播。
 * 2. WorkManager 午夜单次延时任务：由系统 JobScheduler 持久化，跨进程重启与开机后依然可靠触发。
 * 3. WorkManager 每小时周期兜底任务：即使厂商 Doze/省电策略延迟或丢弃午夜闹钟，也能自动自愈更新农历。
 */
public final class DailyRefreshScheduler {

    public static final String ACTION_WIDGET_MIDNIGHT_UPDATE =
            "com.houshidi.calendar.ACTION_WIDGET_MIDNIGHT_UPDATE";

    private static final int ALARM_REQUEST_CODE = 202601;
    private static final String UNIQUE_MIDNIGHT_WORK = "calendar_midnight_refresh";
    private static final String UNIQUE_PERIODIC_WORK = "calendar_periodic_refresh";

    private DailyRefreshScheduler() {
    }

    /** 计算下一次午夜刷新时间（次日 00:00:05），预留 5 秒避免系统时钟边界抖动 */
    public static long calculateNextMidnightTriggerMillis(Calendar now) {
        Calendar next = (Calendar) now.clone();
        next.add(Calendar.DAY_OF_MONTH, 1);
        next.set(Calendar.HOUR_OF_DAY, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 5);
        next.set(Calendar.MILLISECOND, 0);
        return next.getTimeInMillis();
    }

    /** 计算距离下一次午夜刷新（次日 00:00:05）的毫秒延迟，最少保留 5 秒防止边界负值 */
    public static long calculateDelayToNextMidnightMillis(Calendar now) {
        long delay = calculateNextMidnightTriggerMillis(now) - now.getTimeInMillis();
        return Math.max(5_000L, delay);
    }

    /** 立即刷新全部桌面小组件 */
    public static void refreshNow(Context context) {
        CalendarWidgetProvider.updateAllWidgets(context.getApplicationContext());
    }

    /** 同时注册午夜 AlarmManager + WorkManager 午夜延时任务 + 每小时周期兜底任务 */
    public static void scheduleAll(Context context) {
        Context appContext = context.getApplicationContext();

        // 1. 次日午夜 RTC_WAKEUP 显式广播闹钟（无需 SCHEDULE_EXACT_ALARM 权限）
        scheduleMidnightAlarm(appContext);

        // 2. WorkManager 次日午夜单次任务（REPLACE 确保日期/时区修改后重算延迟）
        WorkManager workManager = WorkManager.getInstance(appContext);
        long delayToMidnightMs = calculateDelayToNextMidnightMillis(Calendar.getInstance());
        OneTimeWorkRequest midnightWork = new OneTimeWorkRequest.Builder(DailyWidgetRefreshWorker.class)
                .setInitialDelay(delayToMidnightMs, TimeUnit.MILLISECONDS)
                .build();
        workManager.enqueueUniqueWork(
                UNIQUE_MIDNIGHT_WORK,
                ExistingWorkPolicy.REPLACE,
                midnightWork
        );

        // 3. WorkManager 每小时周期兜底任务（设置 1 小时初始延迟，KEEP 避免重复重置周期）
        PeriodicWorkRequest periodicWork = new PeriodicWorkRequest.Builder(
                DailyWidgetRefreshWorker.class,
                1,
                TimeUnit.HOURS
        )
                .setInitialDelay(1, TimeUnit.HOURS)
                .build();
        workManager.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicWork
        );
    }

    private static void scheduleMidnightAlarm(Context appContext) {
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(appContext, CalendarWidgetProvider.class);
        intent.setAction(ACTION_WIDGET_MIDNIGHT_UPDATE);
        PendingIntent pi = PendingIntent.getBroadcast(
                appContext,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        long triggerAtMillis = calculateNextMidnightTriggerMillis(Calendar.getInstance());
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
    }
}
