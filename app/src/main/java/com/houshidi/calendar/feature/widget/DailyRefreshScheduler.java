package com.houshidi.calendar.feature.widget;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.houshidi.calendar.feature.icon.DynamicLauncherIconManager;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/**
 * 统一调度跨天自动刷新（针对 App 被杀进程/未打开时的多重保障）：
 * 1. AlarmManager (RTC_WAKEUP + setAndAllowWhileIdle)：次日 00:00:05 准点唤醒并发送显式广播。
 * 2. WorkManager 午夜单次延时任务：由系统 JobScheduler 持久化，跨进程重启与开机后依然可靠触发。
 * 3. WorkManager 每小时周期兜底任务：即使厂商 Doze/省电策略延迟或丢弃午夜闹钟，也能自动自愈更新农历与图标。
 */
public final class DailyRefreshScheduler {

    private static final String UNIQUE_MIDNIGHT_WORK = "calendar_midnight_refresh";
    private static final String UNIQUE_PERIODIC_WORK = "calendar_periodic_refresh";

    private DailyRefreshScheduler() {
    }

    /** 立即刷新全部桌面小组件与动态桌面图标 */
    public static void refreshNow(Context context) {
        Context appContext = context.getApplicationContext();
        CalendarWidgetProvider.updateAllWidgets(appContext);
        DynamicLauncherIconManager.syncIconForToday(appContext);
    }

    /** 同时注册午夜 AlarmManager + WorkManager 午夜延时任务 + 每小时周期兜底任务 */
    public static void scheduleAll(Context context) {
        Context appContext = context.getApplicationContext();

        // 1. 次日午夜 RTC_WAKEUP 显式广播闹钟
        DynamicLauncherIconManager.scheduleMidnightUpdate(appContext);

        // 2. WorkManager 次日午夜单次任务（REPLACE 确保日期/时区修改后重算延迟）
        WorkManager workManager = WorkManager.getInstance(appContext);
        long delayToMidnightMs = DynamicLauncherIconManager.calculateDelayToNextMidnightMillis(Calendar.getInstance());
        OneTimeWorkRequest midnightWork = new OneTimeWorkRequest.Builder(DailyWidgetRefreshWorker.class)
                .setInitialDelay(delayToMidnightMs, TimeUnit.MILLISECONDS)
                .build();
        workManager.enqueueUniqueWork(
                UNIQUE_MIDNIGHT_WORK,
                ExistingWorkPolicy.REPLACE,
                midnightWork
        );

        // 3. WorkManager 每小时周期兜底任务（设置 1 小时初始延迟，避免首次冷启动瞬间触发后台任务；KEEP 避免重复重置周期）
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
}
