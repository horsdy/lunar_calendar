package com.houshidi.calendar;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.houshidi.calendar.feature.icon.DynamicLauncherIconManager;
import com.houshidi.calendar.feature.widget.DailyRefreshScheduler;

/**
 * 进程存活时通过运行时广播即时响应日期/时间/时区修改；
 * 跟踪前台 Activity 生命周期，确保仅在应用完全退到后台时才切换桌面图标 alias，避免前台切换引发系统关闭 Activity（闪退）。
 */
public class CalendarApplication extends Application {

    private static volatile int startedActivityCount = 0;

    private BroadcastReceiver dateChangeReceiver;

    /** 当前是否有 Activity 处于前台可见状态 */
    public static boolean isAppInForeground() {
        return startedActivityCount > 0;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        registerForegroundTracker();
        registerDateChangeReceiver();
        DailyRefreshScheduler.scheduleAll(this);
    }

    private void registerForegroundTracker() {
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                startedActivityCount++;
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                if (startedActivityCount > 0) {
                    startedActivityCount--;
                }
                // 仅当整个应用退到后台（非旋转屏幕、非跳转到 SettingsActivity）时才安全切换动态桌面图标
                if (startedActivityCount == 0 && !activity.isChangingConfigurations()) {
                    DynamicLauncherIconManager.syncIconForToday(activity.getApplicationContext());
                }
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
    }

    private void registerDateChangeReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_DATE_CHANGED);
        filter.addAction("android.intent.action.TIME_SET");
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);

        dateChangeReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                DailyRefreshScheduler.refreshNow(context);
                DailyRefreshScheduler.scheduleAll(context);
            }
        };

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(dateChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(dateChangeReceiver, filter);
        }
    }
}
