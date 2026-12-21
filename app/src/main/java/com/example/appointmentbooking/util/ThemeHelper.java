package com.example.appointmentbooking.util;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;

/** Lưu và áp dụng chế độ sáng/tối bằng SharedPreferences. */
public class ThemeHelper {
    private static final String PREFS = "settings";
    private static final String KEY_MODE = "night_mode";

    /** Gọi một lần khi app khởi động (App.onCreate). */
    public static void apply(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        AppCompatDelegate.setDefaultNightMode(
                sp.getInt(KEY_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
    }

    /** Đổi sáng <-> tối. Activity tự được tạo lại với theme mới. */
    public static void toggle(Activity a) {
        int current = a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        int mode = (current == Configuration.UI_MODE_NIGHT_YES)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_MODE, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
