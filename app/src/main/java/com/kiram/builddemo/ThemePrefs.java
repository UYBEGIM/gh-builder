package com.kiram.builddemo;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** 主题偏好：跟随系统 / 浅色 / 深色（保存在本机 SharedPreferences）。 */
public final class ThemePrefs {
    public static final int MODE_SYSTEM = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    private static final String PREFS = "demo_settings";
    private static final String KEY_THEME = "theme_mode";

    private ThemePrefs() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getMode(Context c) {
        int m = prefs(c).getInt(KEY_THEME, MODE_SYSTEM);
        return (m == MODE_LIGHT || m == MODE_DARK) ? m : MODE_SYSTEM;
    }

    public static void setMode(Context c, int mode) {
        prefs(c).edit().putInt(KEY_THEME, mode).apply();
        apply(mode);
    }

    /** 在 Activity.onCreate 里 setContentView 之前调用，让界面按保存的主题绘制。 */
    public static void applySaved(Context c) {
        apply(getMode(c));
    }

    private static void apply(int mode) {
        int night = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        if (mode == MODE_LIGHT) night = AppCompatDelegate.MODE_NIGHT_NO;
        else if (mode == MODE_DARK) night = AppCompatDelegate.MODE_NIGHT_YES;
        AppCompatDelegate.setDefaultNightMode(night);
    }
}
