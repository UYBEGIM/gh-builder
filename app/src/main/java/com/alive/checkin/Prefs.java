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
                p = ctx.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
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
}