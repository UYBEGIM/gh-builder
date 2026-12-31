package com.alive.checkin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 开机、应用升级、快速开机等场景下重新安排定时任务，并立刻检查一次是否已超时。
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null) {
            return;
        }
        final Context appContext = context.getApplicationContext() == null
                ? context : context.getApplicationContext();
        try {
            ReminderScheduler.cancelAll(appContext);
        } catch (Throwable ignored) {
        }
        try {
            ReminderScheduler.schedule(appContext);
        } catch (Throwable ignored) {
        }
        try {
            // 开机后如果已经超过阈值，马上补发预警
            OverdueChecker.checkNow(appContext);
        } catch (Throwable ignored) {
        }
    }
}