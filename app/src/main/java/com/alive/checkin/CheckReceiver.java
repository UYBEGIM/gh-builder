package com.alive.checkin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 闹钟到点后触发：做一次超时检查，并重新排下一次闹钟。
 */
public class CheckReceiver extends BroadcastReceiver {

    public static final String ACTION_CHECK = "com.alive.checkin.ACTION_CHECK";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (context == null) {
                return;
            }
            try {
                Guard.checkNow(context.getApplicationContext());
            } catch (Throwable ignored) {
            }
            try {
                Guard.schedule(context.getApplicationContext());
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }
}