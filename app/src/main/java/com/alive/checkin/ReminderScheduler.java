package com.alive.checkin;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * 定时任务调度：AlarmManager 心跳 + 到点精确唤醒 + JobScheduler 兜底。
 * 全部使用系统 API，不依赖任何第三方库。
 */
public class ReminderScheduler {

    /** 心跳检查广播的 action */
    public static final String ACTION_CHECK = "com.alive.checkin.ACTION_CHECK_OVERDUE";

    private static final int REQ_HEARTBEAT = 1001;
    private static final int REQ_DEADLINE = 1002;
    private static final int JOB_ID = 2001;

    /** 心跳间隔：15 分钟 */
    public static final long HEARTBEAT_MS = 15L * 60L * 1000L;

    private ReminderScheduler() {
    }

    private static PendingIntent buildPendingIntent(Context context, int requestCode) {
        Intent intent = new Intent(context, CheckAlarmReceiver.class);
        intent.setAction(ACTION_CHECK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags = flags | PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags);
    }

    private static AlarmManager getAlarmManager(Context context) {
        try {
            Object obj = context.getSystemService(Context.ALARM_SERVICE);
            if (obj instanceof AlarmManager) {
                return (AlarmManager) obj;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 安排全部定时任务（心跳 + 到点唤醒 + JobScheduler 兜底） */
    public static void schedule(Context context) {
        if (context == null) {
            return;
        }
        try {
            scheduleHeartbeat(context);
            scheduleDeadline(context);
            scheduleJob(context);
            Prefs.setLastScheduleTime(context, System.currentTimeMillis());
        } catch (Throwable ignored) {
        }
    }

    /** 15 分钟一次的心跳检查 */
    public static void scheduleHeartbeat(Context context) {
        if (context == null) {
            return;
        }
        try {
            AlarmManager am = getAlarmManager(context);
            if (am == null) {
                return;
            }
            PendingIntent pi = buildPendingIntent(context, REQ_HEARTBEAT);
            am.cancel(pi);
            long triggerAt = System.currentTimeMillis() + HEARTBEAT_MS;
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } catch (Throwable t) {
            try {
                AlarmManager am = getAlarmManager(context);
                if (am == null) {
                    return;
                }
                am.set(AlarmManager.RTC_WAKEUP,
                        System.currentTimeMillis() + HEARTBEAT_MS,
                        buildPendingIntent(context, REQ_HEARTBEAT));
            } catch (Throwable ignored) {
            }
        }
    }

    /** 在「上次打卡 + 阈值」这个时间点精确唤醒一次 */
    public static void scheduleDeadline(Context context) {
        if (context == null) {
            return;
        }
        try {
            AlarmManager am = getAlarmManager(context);
            if (am == null) {
                return;
            }
            long last = OverdueChecker.getLastCheckinTime(context);
            long intervalHours = Prefs.getIntervalHours(context);
            if (intervalHours <= 0) {
                intervalHours = 24;
            }
            long intervalMs = intervalHours * 3600L * 1000L;
            long now = System.currentTimeMillis();
            long triggerAt;
            if (last <= 0) {
                triggerAt = now + intervalMs;
            } else {
                triggerAt = last + intervalMs;
            }
            if (triggerAt <= now) {
                triggerAt = now + 30L * 1000L;
            }
            PendingIntent pi = buildPendingIntent(context, REQ_DEADLINE);
            am.cancel(pi);
            boolean exact = false;
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    exact = am.canScheduleExactAlarms();
                } catch (Throwable ignored) {
                    exact = false;
                }
            } else {
                exact = true;
            }
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    /** JobScheduler 兜底（AlarmManager 被系统清理时仍能唤醒） */
    public static void scheduleJob(Context context) {
        if (context == null) {
            return;
        }
        try {
            Object obj = context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (!(obj instanceof JobScheduler)) {
                return;
            }
            JobScheduler js = (JobScheduler) obj;
            ComponentName cn = new ComponentName(context, AliveJobService.class);
            JobInfo.Builder builder = new JobInfo.Builder(JOB_ID, cn);
            builder.setPeriodic(HEARTBEAT_MS);
            builder.setPersisted(true);
            js.schedule(builder.build());
        } catch (Throwable ignored) {
        }
    }

    /** 取消全部定时任务 */
    public static void cancelAll(Context context) {
        if (context == null) {
            return;
        }
        try {
            AlarmManager am = getAlarmManager(context);
            if (am != null) {
                am.cancel(buildPendingIntent(context, REQ_HEARTBEAT));
                am.cancel(buildPendingIntent(context, REQ_DEADLINE));
            }
        } catch (Throwable ignored) {
        }
        try {
            Object obj = context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (obj instanceof JobScheduler) {
                ((JobScheduler) obj).cancel(JOB_ID);
            }
        } catch (Throwable ignored) {
        }
    }
}