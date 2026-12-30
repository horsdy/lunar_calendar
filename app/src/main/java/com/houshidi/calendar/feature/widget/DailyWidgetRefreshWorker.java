package com.houshidi.calendar.feature.widget;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.houshidi.calendar.feature.icon.DynamicLauncherIconManager;

/**
 * 后台定时刷新任务（由 WorkManager / JobScheduler 持久化调度）：
 * 即使 App 未打开或进程被系统杀死，也能在跨天/定期唤醒并刷新桌面小组件（农历）与动态图标。
 */
public class DailyWidgetRefreshWorker extends Worker {

    public DailyWidgetRefreshWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context appContext = getApplicationContext();
        CalendarWidgetProvider.updateAllWidgets(appContext);
        DynamicLauncherIconManager.syncIconForToday(appContext);
        DailyRefreshScheduler.scheduleAll(appContext);
        return Result.success();
    }
}
