package com.houshidi.calendar.feature.icon;

import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import com.houshidi.calendar.feature.widget.CalendarWidgetProvider;

/**
 * 接收开机、覆盖安装、日期/时间/时区变更及次日午夜定时广播，
 * 自动同步动态桌面图标与桌面小组件，并重新安排下一次午夜更新。
 */
public class DynamicIconUpdateReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || "android.intent.action.TIME_SET".equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || DynamicLauncherIconManager.ACTION_UPDATE_DYNAMIC_ICON.equals(action)) {

            DynamicLauncherIconManager.syncIconForToday(context);
            DynamicLauncherIconManager.scheduleMidnightUpdate(context);

            // 顺带刷新桌面小组件，保证跨天后图标与小组件日期完全同步
            AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
            int[] ids = appWidgetManager.getAppWidgetIds(
                    new ComponentName(context, CalendarWidgetProvider.class));
            for (int id : ids) {
                CalendarWidgetProvider.updateAppWidget(context, appWidgetManager, id);
            }
        }
    }
}
