package com.houshidi.calendar.feature.icon;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import com.houshidi.calendar.CalendarApplication;

import java.util.Calendar;

/**
 * 动态桌面图标管理器：通过切换 AndroidManifest 中声明的 31 个 activity-alias，
 * 让桌面图标实时展示当前公历日期（1~31）。
 */
public final class DynamicLauncherIconManager {

    public static final String ACTION_UPDATE_DYNAMIC_ICON =
            "com.houshidi.calendar.ACTION_UPDATE_DYNAMIC_ICON";

    /** AndroidManifest 中默认 enabled="true" 的日期别名（首次安装未启动前的占位图标） */
    public static final int DEFAULT_ENABLED_DAY = 31;

    private static final String ALIAS_PREFIX = ".MainActivityDay";
    private static final int ALARM_REQUEST_CODE = 202601;

    private DynamicLauncherIconManager() {
    }

    /** 返回指定公历日期（1~31）对应的 activity-alias 完整类名 */
    public static String getAliasClassName(String packageName, int dayOfMonth) {
        int clampedDay = clampDay(dayOfMonth);
        return packageName + ALIAS_PREFIX + clampedDay;
    }

    public static int clampDay(int dayOfMonth) {
        if (dayOfMonth < 1) return 1;
        if (dayOfMonth > 31) return 31;
        return dayOfMonth;
    }

    /** 判断指定日期的 alias 在 Manifest 中是否默认启用 */
    public static boolean isDefaultEnabledDay(int dayOfMonth) {
        return dayOfMonth == DEFAULT_ENABLED_DAY;
    }

    /**
     * 同步桌面图标到当前系统公历日期。
     * 幂等：若当前已启用且仅有当天对应 alias 启用，则不执行任何 PackageManager 写操作。
     *
     * @return true 表示触发了图标切换，false 表示已是最新无需切换
     */
    public static boolean syncIconForToday(Context context) {
        Calendar today = Calendar.getInstance();
        return syncIconForDay(context, today.get(Calendar.DAY_OF_MONTH));
    }

    public static boolean syncIconForDay(Context context, int dayOfMonth) {
        // 应用处于前台时禁止切换 launcher alias，防止系统立即销毁正在显示的 Activity 导致闪退；
        // 应用退到后台时 CalendarApplication 的生命周期回调会自动补做同步。
        if (CalendarApplication.isAppInForeground()) {
            return false;
        }

        Context appContext = context.getApplicationContext();
        PackageManager pm = appContext.getPackageManager();
        String pkg = appContext.getPackageName();
        int targetDay = clampDay(dayOfMonth);

        // 先检查是否已完全处于目标状态，避免重复触发桌面刷新
        if (isAlreadySynced(pm, pkg, targetDay)) {
            return false;
        }

        // 先启用目标日期的 alias，再禁用其它已启用的 alias，防止极端情况下桌面图标消失
        ComponentName targetComponent = new ComponentName(pkg, getAliasClassName(pkg, targetDay));
        pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
        );

        for (int day = 1; day <= 31; day++) {
            if (day == targetDay) continue;
            ComponentName other = new ComponentName(pkg, getAliasClassName(pkg, day));
            if (isAliasEffectivelyEnabled(pm, other, day)) {
                pm.setComponentEnabledSetting(
                        other,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                );
            }
        }
        return true;
    }

    private static boolean isAlreadySynced(PackageManager pm, String pkg, int targetDay) {
        for (int day = 1; day <= 31; day++) {
            ComponentName cn = new ComponentName(pkg, getAliasClassName(pkg, day));
            boolean enabled = isAliasEffectivelyEnabled(pm, cn, day);
            if (day == targetDay && !enabled) {
                return false;
            }
            if (day != targetDay && enabled) {
                return false;
            }
        }
        return true;
    }

    private static boolean isAliasEffectivelyEnabled(PackageManager pm, ComponentName cn, int day) {
        int state = pm.getComponentEnabledSetting(cn);
        if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            return true;
        }
        if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
            return isDefaultEnabledDay(day);
        }
        return false;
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

    /**
     * 安排次日 0 点后自动刷新桌面图标与小组件。
     * 使用 RTC_WAKEUP + setAndAllowWhileIdle：在 Doze 休眠时也能唤醒并发送显式广播，
     * 且无需 SCHEDULE_EXACT_ALARM 特殊权限，兼容 Android 14/15。
     */
    public static void scheduleMidnightUpdate(Context context) {
        Context appContext = context.getApplicationContext();
        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(appContext, DynamicIconUpdateReceiver.class);
        intent.setAction(ACTION_UPDATE_DYNAMIC_ICON);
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
