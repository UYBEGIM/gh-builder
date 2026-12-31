package com.alive.checkin;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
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

    private static Context appCtx(Context ctx) {
        try {
            Context app = ctx.getApplicationContext();
            return app == null ? ctx : app;
        } catch (Throwable ignored) {
            return ctx;
        }
    }

    /** 仅检查，不强制重复提醒 */
    public static boolean check(Context ctx) {
        return check(ctx, false);
    }

    /** 立即检查（来自闹钟 / 开机广播） */
    public static boolean checkNow(Context ctx) {
        return check(ctx, false);
    }

    /** 兜底任务：强制检查一次并提醒 */
    public static boolean checkAndAlert(Context ctx) {
        return check(ctx, true);
    }

    /** 最近一次打卡时间（没有记录时用首次运行时间兜底） */
    public static long getLastCheckinTime(Context ctx) {
        long r = 0L;
        try {
            if (ctx == null) {
                return 0L;
            }
            Context app = appCtx(ctx);
            DBHelper db = DBHelper.get(app);
            if (db != null) {
                r = db.getLastCheckinTime();
            }
            if (r <= 0 && app != null) {
                r = Prefs.get(app).getFirstRunTime();
            }
        } catch (Throwable ignored) {
        }
        return r;
    }

    /**
     * 检查是否超时未打卡。
     *
     * @param force true 表示忽略「本周期已提醒」的限制，强制再次提醒
     * @return 当前是否处于超时状态
     */
    public static boolean check(Context ctx, boolean force) {
        if (ctx == null) {
            return false;
        }
        try {
            Context app = appCtx(ctx);
            DBHelper db = DBHelper.get(app);
            if (db == null) {
                return false;
            }
            Prefs prefs = Prefs.get(app);
            if (prefs == null) {
                return false;
            }

            long last = db.getLastCheckinTime();
            if (last <= 0) {
                last = prefs.getFirstRunTime();
            }
            if (last <= 0) {
                return false;
            }

            long hours = prefs.getThresholdHours();
            if (hours <= 0) {
                hours = 24L;
            }
            long threshold = hours * 3600L * 1000L;

            long now = System.currentTimeMillis();
            long elapsed = now - last;
            if (elapsed < threshold) {
                return false;
            }

            long lastAlert = prefs.getLastAlertTime();
            boolean alreadyAlertedThisCycle = (lastAlert >= last) && ((now - lastAlert) < threshold);
            if (!force && alreadyAlertedThisCycle) {
                return true;
            }

            prefs.setLastAlertTime(now);

            try {
                sendNotification(app, hours, last);
            } catch (Throwable ignored) {
            }

            try {
                List<DBHelper.Contact> contacts = db.getAllContacts();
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
            if (nm == null) {
                return;
            }

            Intent intent = new Intent(app, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags = piFlags | PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(app, 0, intent, piFlags);

            String channelName = app.getString(R.string.notif_channel_name);

            Notification.Builder builder;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID, channelName,
                        NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription(channelName);
                nm.createNotificationChannel(channel);
                builder = new Notification.Builder(app, CHANNEL_ID);
            } else {
                builder = new Notification.Builder(app);
                builder.setPriority(Notification.PRIORITY_HIGH);
            }

            builder.setSmallIcon(R.drawable.ic_notify);
            builder.setContentTitle(app.getString(R.string.notif_title));
            builder.setContentText(app.getString(R.string.notif_text, (int) hours));
            builder.setAutoCancel(true);
            builder.setContentIntent(pi);

            Notification n = builder.build();
            nm.notify(NOTIFY_ID, n);
        } catch (Throwable ignored) {
        }
    }

    private static boolean canSendSms(Context app) {
        try {
            return app.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void sendSms(Context app, List<DBHelper.Contact> contacts, long hours, long last) {
        try {
            if (!canSendSms(app)) {
                return;
            }
            SmsManager sm = null;
            try {
                if (Build.VERSION.SDK_INT >= 31) {
                    sm = app.getSystemService(SmsManager.class);
                } else {
                    sm = SmsManager.getDefault();
                }
            } catch (Throwable ignored) {
            }
            if (sm == null) {
                return;
            }

            String body = app.getString(R.string.sms_template, (int) hours);

            for (int i = 0; i < contacts.size(); i++) {
                try {
                    DBHelper.Contact c = contacts.get(i);
                    if (c == null) {
                        continue;
                    }
                    String phone = c.phone == null ? "" : c.phone.trim();
                    if (phone.length() == 0) {
                        continue;
                    }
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