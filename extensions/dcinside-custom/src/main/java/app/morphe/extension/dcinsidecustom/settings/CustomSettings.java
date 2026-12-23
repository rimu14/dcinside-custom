package app.morphe.extension.dcinsidecustom.settings;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

public final class CustomSettings {
    public static final String PREFS_NAME = "dcinside_custom_prefs";
    public static final String KEY_WILDCARD_BLOCK = "dcinside_custom_wildcard_block";
    public static final String KEY_DISABLE_COMMENT_LIST_BLOCK = "dcinside_custom_disable_comment_list_block";
    public static final String KEY_HIDE_SPLIT_EMPTY_LOGO = "dcinside_custom_hide_split_empty_logo";

    private static volatile Context appContext;
    private static volatile boolean injectorRegistered;

    private CustomSettings() {
    }

    public static void init(Application application) {
        if (application == null) {
            return;
        }

        try {
            Context applicationContext = application.getApplicationContext();
            appContext = applicationContext != null ? applicationContext : application;
        } catch (Throwable ignored) {
            appContext = application;
        }

        registerInjector(application);
    }

    private static synchronized void registerInjector(Application application) {
        if (injectorRegistered) {
            return;
        }

        try {
            application.registerActivityLifecycleCallbacks(CustomSettingsInjector.getInstance());
            injectorRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private static SharedPreferences prefs() {
        Context context = appContext;
        if (context == null) {
            return null;
        }

        try {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean getBoolean(String key) {
        SharedPreferences preferences = prefs();
        if (preferences == null) {
            return true;
        }

        try {
            return preferences.getBoolean(key, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static void setBoolean(String key, boolean value) {
        SharedPreferences preferences = prefs();
        if (preferences == null) {
            return;
        }

        try {
            preferences.edit().putBoolean(key, value).apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean isWildcardBlockEnabled() {
        return getBoolean(KEY_WILDCARD_BLOCK);
    }

    public static boolean isDisableCommentListBlockEnabled() {
        return getBoolean(KEY_DISABLE_COMMENT_LIST_BLOCK);
    }

    public static boolean isHideSplitEmptyLogoEnabled() {
        return getBoolean(KEY_HIDE_SPLIT_EMPTY_LOGO);
    }
}
