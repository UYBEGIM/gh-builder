package com.alive.checkin;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * 超时守护：AlarmManager 定时广播 + JobScheduler 周期任务（WorkManager 的纯 SDK 替代）。
 */
public class Guard {

    public static final String ACTION_CHECK = "com.alive.checkin.action.CHECK";
    public static final int ALARM_REQUEST = 31001;
    public static final int JOB_ID = 31002;
    /** 检查间隔 15 分钟（JobScheduler 的最小周期） */
    public static final long CHECK_INTERVAL_MS = 15L * 60L * 1000L;

    private static final String STATE_PREFS = "alive_guard_state";
    private static final String KEY_WARNED_LAST = "warned_last_checkin";

    private Guard() {
    }

    private static int pendingFlags() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            flags = flags | PendingIntent.FLAG_IMMUTABLE;
        }
        return flags;
    }

    private static Context app(Context ctx) {
        if (ctx == null) {
            return null;
        }
        Context c = ctx.getApplicationContext();
        return c != null ? c : ctx;
    }

    /** 启动守护：登记闹钟 + 周期任务 */
    public static void schedule(Context ctx) {
        try {
            Context c = app(ctx);
            if (c == null) {
                return;
            }
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                try {
                    Intent intent = new Intent(c, CheckReceiver.class);
                    intent.setAction(ACTION_CHECK);
                    PendingIntent pi = PendingIntent.getBroadcast(c, ALARM_REQUEST, intent, pendingFlags());
                    if (pi != null) {
                        am.cancel(pi);
                        long trigger = System.currentTimeMillis() + CHECK_INTERVAL_MS;
                        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, trigger, CHECK_INTERVAL_MS, pi);
                    }
                } catch (Throwable ignored) {
                }
            }
            scheduleJob(c);
            Notifier.ensureChannels(c);
        } catch (Throwable ignored) {
        }
    }

    /** 取消守护 */
    public static void cancel(Context ctx) {
        try {
            Context c = app(ctx);
            if (c == null) {
                return;
            }
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                try {
                    Intent intent = new Intent(c, CheckReceiver.class);
                    intent.setAction(ACTION_CHECK);
                    PendingIntent pi = PendingIntent.getBroadcast(c, ALARM_REQUEST, intent, pendingFlags());
                    if (pi != null) {
                        am.cancel(pi);
                    }
                } catch (Throwable ignored) {
                }
            }
            try {
                JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if (js != null) {
                    js.cancel(JOB_ID);
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    private static void scheduleJob(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) {
                return;
            }
            ComponentName cn = new ComponentName(c, CheckJobService.class);
            JobInfo info = new JobInfo.Builder(JOB_ID, cn)
                    .setPeriodic(CHECK_INTERVAL_MS)
                    .setPersisted(true)
                    .build();
            js.schedule(info);
        } catch (Throwable ignored) {
        }
    }

    private static int timeoutHoursOf(Context c) {
        int hours = 12;
        try {
            hours = Prefs.getTimeoutHours(c);
        } catch (Throwable ignored) {
            hours = 12;
        }
        if (hours <= 0) {
            hours = 12;
        }
        return hours;
    }

    /** 距离下次超时还剩多少毫秒（负数表示已超时） */
    public static long remainingMs(Context ctx) {
        try {
            Context c = app(ctx);
            if (c == null) {
                return 0L;
            }
            long last = Prefs.getLastCheckIn(c);
            if (last <= 0L) {
                return -1L;
            }
            int hours = timeoutHoursOf(c);
            long timeoutMs = (long) hours * 3600L * 1000L;
            return last + timeoutMs - System.currentTimeMillis();
        } catch (Throwable t) {
            return 0L;
        }
    }

    /** 是否已超时未打卡 */
    public static boolean isOverdue(Context ctx) {
        try {
            Context c = app(ctx);
            if (c == null) {
                return false;
            }
            long last = Prefs.getLastCheckIn(c);
            if (last <= 0L) {
                return false;
            }
            return remainingMs(c) <= 0L;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 立即检查一次，并重新排程（供广播接收器 / 服务调用） */
    public static void checkNow(Context ctx) {
        try {
            Context c = app(ctx);
            if (c == null) {
                return;
            }
            check(c);
            schedule(c);
        } catch (Throwable ignored) {
        }
    }

    /** 执行一次检查：刷新常驻通知 / 发超时预警 */
    public static void check(Context ctx) {
        try {
            Context c = app(ctx);
            if (c == null) {
                return;
            }
            if (!Prefs.isGuardEnabled(c)) {
                Notifier.cancelResident(c);
                return;
            }
            Notifier.ensureChannels(c);
            int hours = timeoutHoursOf(c);
            long last = Prefs.getLastCheckIn(c);
            long now = System.currentTimeMillis();

            if (last <= 0L) {
                Notifier.showResident(c, c.getString(R.string.resident_never));
                return;
            }

            long timeoutMs = (long) hours * 3600L * 1000L;
            long remain = last + timeoutMs - now;

            if (remain > 0L) {
                Notifier.cancelAlert(c);
                Notifier.showResident(c, c.getString(R.string.resident_text, formatRemain(remain)));
                clearWarned(c);
                return;
            }

            // 已超时
            Notifier.showAlert(c, c.getString(R.string.alert_title), c.getString(R.string.alert_text, hours));
            Notifier.showResident(c, c.getString(R.string.resident_overdue));

            long warnedLast = getWarnedLast(c);
            if (warnedLast != last) {
                markWarned(c, last);
                boolean autoSend = false;
                try {
                    autoSend = Prefs.isAutoSend(c);
                } catch (Throwable ignored) {
                    autoSend = false;
                }
                if (autoSend) {
                    sendWarnings(c);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 向所有紧急联系人发送预警短信 */
    private static void sendWarnings(Context c) {
        try {
            List<DBHelper.Contact> list = null;
            DBHelper db = null;
            try {
                db = new DBHelper(c);
                list = db.getContacts();
            } catch (Throwable ignored) {
                list = null;
            } finally {
                try {
                    if (db != null) {
                        db.close();
                    }
                } catch (Throwable ignored) {
                }
            }
            if (list == null || list.isEmpty()) {
                return;
            }
            String text = c.getString(R.string.timeout_sms_text);
            boolean direct = SmsHelper.hasSmsPermission(c);
            List<String> pending = new ArrayList<String>();
            for (int i = 0; i < list.size(); i++) {
                DBHelper.Contact ct = list.get(i);
                if (ct == null || ct.phone == null) {
                    continue;
                }
                String phone = ct.phone.trim();
                if (phone.length() == 0) {
                    continue;
                }
                if (direct) {
                    try {
                        SmsHelper.sendOne(c, phone, text);
                    } catch (Throwable ignored) {
                    }
                } else {
                    pending.add(phone);
                }
            }
            if (!direct && !pending.isEmpty()) {
                try {
                    SmsHelper.openSmsApp(c, pending, text);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 把剩余毫秒格式化为「X 小时 Y 分」 */
    public static String formatRemain(long ms) {
        try {
            long total = ms / 1000L;
            if (total <= 0L) {
                return "0 分";
            }
            long h = total / 3600L;
            long m = (total % 3600L) / 60L;
            if (h > 0) {
                return h + " 小时 " + m + " 分";
            }
            if (m > 0) {
                return m + " 分";
            }
            return "不到 1 分";
        } catch (Throwable t) {
            return "--";
        }
    }

    private static SharedPreferences state(Context c) {
        return c.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE);
    }

    private static long getWarnedLast(Context c) {
        try {
            return state(c).getLong(KEY_WARNED_LAST, -1L);
        } catch (Throwable t) {
            return -1L;
        }
    }

    private static void markWarned(Context c, long last) {
        try {
            state(c).edit().putLong(KEY_WARNED_LAST, last).apply();
        } catch (Throwable ignored) {
        }
    }

    public static void clearWarned(Context c) {
        try {
            if (c == null) {
                return;
            }
            state(c).edit().putLong(KEY_WARNED_LAST, -1L).apply();
        } catch (Throwable ignored) {
        }
    }
}