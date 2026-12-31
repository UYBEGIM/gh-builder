package com.alive.checkin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * AlarmManager 到点后触发：检查是否超时，然后重新安排下一次检查。
 */
public class CheckAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null) {
            return;
        }
        final Context appContext = context.getApplicationContext() == null
                ? context : context.getApplicationContext();
        try {
            // 立即检查一次是否超时（必要时发短信 + 发通知）
            OverdueChecker.checkNow(appContext);
        } catch (Throwable ignored) {
        }
        try {
            // 重新安排下一次心跳与到点唤醒
            ReminderScheduler.schedule(appContext);
        } catch (Throwable ignored) {
        }
    }
}