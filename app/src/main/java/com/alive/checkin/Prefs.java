package com.alive.checkin;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 配置存储（SharedPreferences）：超时阈值、上次预警时间等。
 */
public class Prefs {

    private static final String NAME = "alive_prefs";
    private static final String KEY_THRESHOLD = "threshold_hours";
    private static final String KEY_LAST_ALERT = "last_alert_time";
    private static final String KEY_FIRST_RUN = "first_run_time";
    private static final String KEY_SMS_ENABLED = "sms_enabled";
    private static final String KEY_NOTIFY_ENABLED = "notify_enabled";

    private SharedPreferences p;
    private static Prefs instance;

    public static synchronized Prefs get(Context ctx) {
        if (instance == null) {
            Prefs pr = new Prefs();
            try {
                if (ctx != null) {
                    Context app = ctx.getApplicationContext();
                    if (app == null) {
                        app = ctx;
                    }
                    pr.p = app.getSharedPreferences(NAME, Context.MODE_PRIVATE);
                }
            } catch (Throwable ignored) {
            }
            instance = pr;
        }
        return instance;
    }

    private SharedPreferences sp() {
        return p;
    }

    public int getThresholdHours() {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return 24;
            }
            int v = s.getInt(KEY_THRESHOLD, 24);
            if (v <= 0) {
                return 24;
            }
            return v;
        } catch (Throwable ignored) {
            return 24;
        }
    }

    public void setThresholdHours(int hours) {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return;
            }
            if (hours <= 0) {
                hours = 24;
            }
            s.edit().putInt(KEY_THRESHOLD, hours).apply();
        } catch (Throwable ignored) {
        }
    }

    public long getLastAlertTime() {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return 0L;
            }
            return s.getLong(KEY_LAST_ALERT, 0L);
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    public void setLastAlertTime(long time) {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return;
            }
            s.edit().putLong(KEY_LAST_ALERT, time).apply();
        } catch (Throwable ignored) {
        }
    }

    public long getFirstRunTime() {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return 0L;
            }
            long v = s.getLong(KEY_FIRST_RUN, 0L);
            if (v <= 0L) {
                v = System.currentTimeMillis();
                s.edit().putLong(KEY_FIRST_RUN, v).apply();
            }
            return v;
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    public boolean isSmsEnabled() {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return true;
            }
            return s.getBoolean(KEY_SMS_ENABLED, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public void setSmsEnabled(boolean enabled) {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return;
            }
            s.edit().putBoolean(KEY_SMS_ENABLED, enabled).apply();
        } catch (Throwable ignored) {
        }
    }

    public boolean isNotifyEnabled() {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return true;
            }
            return s.getBoolean(KEY_NOTIFY_ENABLED, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public void setNotifyEnabled(boolean enabled) {
        try {
            SharedPreferences s = sp();
            if (s == null) {
                return;
            }
            s.edit().putBoolean(KEY_NOTIFY_ENABLED, enabled).apply();
        } catch (Throwable ignored) {
        }
    }
}