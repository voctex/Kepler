package com.voctex.app;

import android.content.Context;
import android.content.res.Configuration;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.multidex.MultiDexApplication;

import com.voctex.core.util.Preferences;
import com.voctex.data.notes.NotesRepository;

public class KeplerApplication extends MultiDexApplication {
    private static final String NIGHT_KEY = "isNight";

    private NotesRepository notes;

    /** 按需创建单个 Room 数据仓库，供同一应用的日历、备忘录和个人页复用。 */
    public synchronized NotesRepository notes() {
        if (notes == null) notes = new NotesRepository(this);
        return notes;
    }

    /** 启动时恢复用户选择的主题，未选择时跟随系统。 */
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(themeMode(this));
    }

    /** 根据当前页面的实际明暗模式切换主题，与个人页共用同一份设置。 */
    public static void toggleTheme(Context context) {
        int mode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean night = mode != Configuration.UI_MODE_NIGHT_YES;
        setThemeMode(context, night ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    /** 从旧版布尔偏好读取 AppCompat 模式，未指定时返回跟随系统。 */
    public static int themeMode(Context context) {
        var settings = context.getSharedPreferences(Preferences.FileName.SYSTEM, MODE_PRIVATE);
        if (!settings.contains(NIGHT_KEY)) return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        return settings.getBoolean(NIGHT_KEY, false)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
    }

    /** 保存并应用明暗模式；跟随系统时移除手动选择。 */
    public static void setThemeMode(Context context, int mode) {
        var editor = context.getSharedPreferences(Preferences.FileName.SYSTEM, MODE_PRIVATE).edit();
        if (mode == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) editor.remove(NIGHT_KEY);
        else editor.putBoolean(NIGHT_KEY, mode == AppCompatDelegate.MODE_NIGHT_YES);
        editor.apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
