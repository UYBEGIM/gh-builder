package com.alive.checkin;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {

    private static final String NAME = "alive_prefs";
    private static final String K_INTERVAL = "interval_hours";
    private static final String K_GUARD = "guard_enabled";
    private static final String K_AUTO_WARN = "auto_warn";
    private static final String K_LAST = "last_checkin";
    private static final String K_FIRST = "first_run";
    private static final String K_WARN_TAG = "warn_tag";
    private static final String K_ASKED = "perm_asked";

    public static final int DEFAULT_INTERVAL = 12;

    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        SharedPreferences p = null;
        try {
            if (ctx != null) {
                Context c = ctx.getApplicationContext();
                if (c == null) {
                    c = ctx;
                }
                p = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
            }
        } catch (Throwable ignored) {
        }
        sp = p;
    }

    public int getIntervalHours() {
        try {
            if (sp == null) return DEFAULT_INTERVAL;
            int v = sp.getInt(K_INTERVAL, DEFAULT_INTERVAL);
            if (v < 1) v = 1;
            if (v > 168) v = 168;
            return v;
        } catch (Throwable t) {
            return DEFAULT_INTERVAL;
        }
    }

    public void setIntervalHours(int hours) {
        try {
            if (sp != null) {
                if (hours < 1) hours = 1;
                if (hours > 168) hours = 168;
                sp.edit().putInt(K_INTERVAL, hours).apply();
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean isGuardEnabled() {
        try {
            if (sp == null) return true;
            return sp.getBoolean(K_GUARD, true);
        } catch (Throwable t) {
            return true;
        }
    }

    public void setGuardEnabled(boolean enabled) {
        try {
            if (sp != null) sp.edit().putBoolean(K_GUARD, enabled).apply();
        } catch (Throwable ignored) {
        }
    }

    public boolean isAutoWarn() {
        try {
            if (sp == null) return true;
            return sp.getBoolean(K_AUTO_WARN, true);
        } catch (Throwable t) {
            return true;
        }
    }

    public void setAutoWarn(boolean enabled) {
        try {
            if (sp != null) sp.edit().putBoolean(K_AUTO_WARN, enabled).apply();
        } catch (Throwable ignored) {
        }
    }

    public long getLastCheckIn() {
        try {
            if (sp == null) return 0L;
            return sp.getLong(K_LAST, 0L);
        } catch (Throwable t) {
            return 0L;
        }
    }

    public void setLastCheckIn(long time) {
        try {
            if (sp != null) sp.edit().putLong(K_LAST, time).apply();
        } catch (Throwable ignored) {
        }
    }

    public long getFirstRun() {
        try {
            if (sp == null) return 0L;
            return sp.getLong(K_FIRST, 0L);
        } catch (Throwable t) {
            return 0L;
        }
    }

    public long ensureFirstRun() {
        try {
            long v = getFirstRun();
            if (v <= 0L) {
                v = System.currentTimeMillis();
                if (sp != null) sp.edit().putLong(K_FIRST, v).apply();
            }
            return v;
        } catch (Throwable t) {
            return System.currentTimeMillis();
        }
    }

    public long getWarnTag() {
        try {
            if (sp == null) return -1L;
            return sp.getLong(K_WARN_TAG, -1L);
        } catch (Throwable t) {
            return -1L;
        }
    }

    public void setWarnTag(long tag) {
        try {
            if (sp != null) sp.edit().putLong(K_WARN_TAG, tag).apply();
        } catch (Throwable ignored) {
        }
    }

    public boolean isPermAsked() {
        try {
            if (sp == null) return false;
            return sp.getBoolean(K_ASKED, false);
        } catch (Throwable t) {
            return false;
        }
    }

    public void setPermAsked(boolean asked) {
        try {
            if (sp != null) sp.edit().putBoolean(K_ASKED, asked).apply();
        } catch (Throwable ignored) {
        }
    }

    // ===================== 静态便捷访问（带 Context） =====================

    public static int getIntervalHours(Context ctx) {
        try {
            return new Prefs(ctx).getIntervalHours();
        } catch (Throwable t) {
            return DEFAULT_INTERVAL;
        }
    }

    public static void setIntervalHours(Context ctx, int hours) {
        try {
            new Prefs(ctx).setIntervalHours(hours);
        } catch (Throwable ignored) {
        }
    }

    /** 超时小时数（与间隔小时数共用同一项设置） */
    public static int getTimeoutHours(Context ctx) {
        try {
            int v = new Prefs(ctx).getIntervalHours();
            if (v < 1) v = DEFAULT_INTERVAL;
            if (v > 168) v = 168;
            return v;
        } catch (Throwable t) {
            return DEFAULT_INTERVAL;
        }
    }

    public static void setTimeoutHours(Context ctx, int hours) {
        try {
            new Prefs(ctx).setIntervalHours(hours);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isGuardEnabled(Context ctx) {
        try {
            return new Prefs(ctx).isGuardEnabled();
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setGuardEnabled(Context ctx, boolean enabled) {
        try {
            new Prefs(ctx).setGuardEnabled(enabled);
        } catch (Throwable ignored) {
        }
    }

    /** 超时后是否自动发送预警短信 */
    public static boolean isAutoSendAlert(Context ctx) {
        try {
            return new Prefs(ctx).isAutoWarn();
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setAutoSendAlert(Context ctx, boolean enabled) {
        try {
            new Prefs(ctx).setAutoWarn(enabled);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isAutoSend(Context ctx) {
        try {
            return new Prefs(ctx).isAutoWarn();
        } catch (Throwable t) {
            return true;
        }
    }

    public static long getLastCheckIn(Context ctx) {
        try {
            return new Prefs(ctx).getLastCheckIn();
        } catch (Throwable t) {
            return 0L;
        }
    }

    public static void setLastCheckIn(Context ctx, long time) {
        try {
            new Prefs(ctx).setLastCheckIn(time);
        } catch (Throwable ignored) {
        }
    }

    public static boolean hasAskedSms(Context ctx) {
        try {
            return new Prefs(ctx).isPermAsked();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void setAskedSms(Context ctx, boolean asked) {
        try {
            new Prefs(ctx).setPermAsked(asked);
        } catch (Throwable ignored) {
        }
    }
}