package com.houshidi.calendar;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

import com.houshidi.calendar.feature.widget.DailyRefreshScheduler;

/**
 * 进程存活时通过运行时广播即时响应日期/时间/时区修改；
 * 进程被杀或未启动时由 TextClock + AlarmManager(RTC_WAKEUP) + WorkManager(JobScheduler) 多重保障桌面小组件跨天刷新。
 */
public class CalendarApplication extends Application {

    private BroadcastReceiver dateChangeReceiver;

    @Override
    public void onCreate() {
        super.onCreate();
        registerDateChangeReceiver();
        DailyRefreshScheduler.scheduleAll(this);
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
