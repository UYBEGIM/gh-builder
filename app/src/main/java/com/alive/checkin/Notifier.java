package com.alive.checkin;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * 通知工具：常驻提醒 + 超时预警。
 * 只使用系统 NotificationManager，不依赖 AndroidX。
 */
public class Notifier {

    public static final String CHANNEL_RESIDENT = "channel_resident";
    public static final String CHANNEL_ALERT = "channel_alert";
    public static final int ID_RESIDENT = 1001;
    public static final int ID_ALERT = 1002;

    private Notifier() {
    }

    /** 创建通知渠道（Android O 及以上必须） */
    public static void ensureChannels(Context ctx) {
        if (ctx == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm == null) {
                    return;
                }
                NotificationChannel c1 = new NotificationChannel(
                        CHANNEL_RESIDENT,
                        ctx.getString(R.string.channel_resident),
                        NotificationManager.IMPORTANCE_LOW);
                c1.setShowBadge(false);
                nm.createNotificationChannel(c1);

                NotificationChannel c2 = new NotificationChannel(
                        CHANNEL_ALERT,
                        ctx.getString(R.string.channel_alert),
                        NotificationManager.IMPORTANCE_HIGH);
                c2.enableVibration(true);
                nm.createNotificationChannel(c2);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 是否拥有通知权限（Android 13+ 需要 POST_NOTIFICATIONS） */
    public static boolean canNotify(Context ctx) {
        if (ctx == null) {
            return false;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        == android.content.pm.PackageManager.PERMISSION_GRANTED;
            }
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 常驻提醒通知 */
    public static void showResident(Context ctx, String text) {
        if (ctx == null) {
            return;
        }
        try {
            ensureChannels(ctx);
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (!canNotify(ctx)) {
                return;
            }
            Notification.Builder b = buildBase(ctx, CHANNEL_RESIDENT);
            b.setContentTitle(ctx.getString(R.string.app_name));
            b.setContentText(text == null ? "" : text);
            b.setOngoing(true);
            b.setAutoCancel(false);
            b.setOnlyAlertOnce(true);
            Notification n = b.build();
            nm.notify(ID_RESIDENT, n);
        } catch (Throwable ignored) {
        }
    }

    /** 超时预警通知 */
    public static void showAlert(Context ctx, String title, String text) {
        if (ctx == null) {
            return;
        }
        try {
            ensureChannels(ctx);
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (!canNotify(ctx)) {
                return;
            }
            Notification.Builder b = buildBase(ctx, CHANNEL_ALERT);
            b.setContentTitle(title == null ? ctx.getString(R.string.app_name) : title);
            b.setContentText(text == null ? "" : text);
            b.setAutoCancel(true);
            b.setOngoing(false);
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
            Notification n = b.build();
            nm.notify(ID_ALERT, n);
        } catch (Throwable ignored) {
        }
    }

    public static void cancelResident(Context ctx) {
        if (ctx == null) {
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(ID_RESIDENT);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void cancelAlert(Context ctx) {
        if (ctx == null) {
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(ID_ALERT);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Notification.Builder buildBase(Context ctx, String channelId) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(ctx, channelId);
        } else {
            b = new Notification.Builder(ctx);
        }
        try {
            b.setSmallIcon(R.drawable.ic_stat_alive);
        } catch (Throwable ignored) {
        }
        try {
            Intent intent = new Intent(ctx, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags = flags | PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(ctx, 20001, intent, flags);
            if (pi != null) {
                b.setContentIntent(pi);
            }
        } catch (Throwable ignored) {
        }
        return b;
    }
}