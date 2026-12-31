package com.alive.checkin;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.telephony.SmsManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OverdueChecker {

    public static final String CHANNEL_ID = "alive_checkin_channel";
    public static final int NOTIFY_ID = 1001;

    /**
     * 检查是否超时未打卡。
     *
     * @param force true 表示忽略「本周期已提醒」的限制，强制再次检查提醒
     * @return 当前是否处于超时状态
     */
    public static boolean check(Context ctx, boolean force) {
        if (ctx == null) return false;
        try {
            Context app = ctx.getApplicationContext();
            DBHelper db = DBHelper.get(app);
            Prefs prefs = Prefs.get(app);

            long last = db.getLastCheckinTime();
            if (last <= 0) last = prefs.getFirstRunTime();
            if (last <= 0) return false;

            long hours = prefs.getThresholdHours();
            if (hours <= 0) hours = 24L;
            long threshold = hours * 3600L * 1000L;

            long now = System.currentTimeMillis();
            long elapsed = now - last;
            if (elapsed < threshold) return false;

            long lastAlert = prefs.getLastAlertTime();
            boolean alreadyAlertedThisCycle = (lastAlert >= last) && ((now - lastAlert) < threshold);
            if (!force && alreadyAlertedThisCycle) return true;

            prefs.setLastAlertTime(now);

            try {
                sendNotification(app, hours, last);
            } catch (Throwable ignored) {
            }

            try {
                List<DBHelper.Contact> contacts = db.getContacts();
                if (contacts != null && !contacts.isEmpty()) {
                    sendSms(app, contacts, hours, last);
                }
            } catch (Throwable ignored) {
            }

            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void sendNotification(Context app, long hours, long last) {
        try {
            NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;

            Intent intent = new Intent(app, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(app, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                        app.getString(R.string.notify_channel_name),
                        NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription(app.getString(R.string.notify_channel_desc));
                nm.createNotificationChannel(channel);
                builder = new Notification.Builder(app, CHANNEL_ID);
            } else {
                builder = new Notification.Builder(app);
                builder.setPriority(Notification.PRIORITY_HIGH);
            }

            builder.setSmallIcon(R.drawable.ic_notify);
            builder.setContentTitle(app.getString(R.string.notify_title, String.valueOf(hours)));
            builder.setContentText(app.getString(R.string.notify_text, formatTime(last)));
            builder.setAutoCancel(true);
            builder.setContentIntent(pi);

            Notification n = builder.build();
            nm.notify(NOTIFY_ID, n);
        } catch (Throwable ignored) {
        }
    }

    private static void sendSms(Context app, List<DBHelper.Contact> contacts, long hours, long last) {
        try {
            SmsManager sm = null;
            try {
                if (Build.VERSION.SDK_INT >= 31) {
                    sm = app.getSystemService(SmsManager.class);
                } else {
                    sm = SmsManager.getDefault();
                }
            } catch (Throwable ignored) {
            }
            if (sm == null) return;

            String body = app.getString(R.string.sms_body, String.valueOf(hours), formatTime(last));

            for (int i = 0; i < contacts.size(); i++) {
                try {
                    DBHelper.Contact c = contacts.get(i);
                    if (c == null) continue;
                    String phone = c.phone == null ? "" : c.phone.trim();
                    if (phone.length() == 0) continue;

                    ArrayList<String> parts = sm.divideMessage(body);
                    if (parts != null && parts.size() > 1) {
                        sm.sendMultipartTextMessage(phone, null, parts, null, null);
                    } else {
                        sm.sendTextMessage(phone, null, body, null, null);
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static String formatTime(long time) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            return sdf.format(new Date(time));
        } catch (Throwable ignored) {
            return "";
        }
    }
}