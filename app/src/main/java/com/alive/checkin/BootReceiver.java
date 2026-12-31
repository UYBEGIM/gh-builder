package com.alive.checkin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 开机后恢复闹钟与定时任务。
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (context == null) {
                return;
            }
            String action = intent == null ? null : intent.getAction();
            boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || "android.intent.action.QUICKBOOT_POWERON".equals(action)
                    || "com.android.internal.intent.action.QUICKBOOT_POWERON".equals(action)
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
            if (!boot) {
                return;
            }
            Guard.schedule(context.getApplicationContext());
        } catch (Throwable ignored) {
        }
    }
}