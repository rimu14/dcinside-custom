package app.morphe.extension.dcinsidecustom.settings;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import app.morphe.extension.dcinsidecustom.main.MainLogoHider;
import app.morphe.extension.dcinsidecustom.splash.SplashIconHider;
import app.morphe.extension.dcinsidecustom.split.SplitEmptyLogoHider;
import app.morphe.extension.dcinsidecustom.title.GalleryListTitleHider;
import app.morphe.extension.dcinsidecustom.title.ReadTopTitleHider;
import app.morphe.extension.dcinsidecustom.toolbar.AutoRefreshRelocator;

public final class CustomSettings {
    public static final String PREFS_NAME = "dcinside_custom_prefs";
    public static final String KEY_WILDCARD_BLOCK = "dcinside_custom_wildcard_block";
    public static final String KEY_DISABLE_COMMENT_LIST_BLOCK = "dcinside_custom_disable_comment_list_block";
    public static final String KEY_HIDE_DCINSIDE_UI = "dcinside_custom_hide_dcinside_ui";

    private static final SharedPreferences.OnSharedPreferenceChangeListener PREFERENCE_CHANGE_LISTENER =
            (preferences, key) -> onPreferenceChanged(key);

    private static volatile Context appContext;
    private static volatile boolean injectorRegistered;
    private static volatile boolean listenerRegistered;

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
        registerPreferenceListener();
    }

    private static synchronized void registerPreferenceListener() {
        if (listenerRegistered) {
            return;
        }

        SharedPreferences preferences = prefs();
        if (preferences == null) {
            return;
        }

        try {
            preferences.registerOnSharedPreferenceChangeListener(PREFERENCE_CHANGE_LISTENER);
            listenerRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private static void onPreferenceChanged(String key) {
        if (!KEY_HIDE_DCINSIDE_UI.equals(key)) {
            return;
        }

        try {
            GalleryListTitleHider.refresh();
        } catch (Throwable ignored) {
        }
        try {
            ReadTopTitleHider.refresh();
        } catch (Throwable ignored) {
        }
        try {
            SplitEmptyLogoHider.refresh();
        } catch (Throwable ignored) {
        }
        try {
            AutoRefreshRelocator.refresh();
        } catch (Throwable ignored) {
        }
        try {
            MainLogoHider.refresh();
        } catch (Throwable ignored) {
        }
        try {
            SplashIconHider.refresh();
        } catch (Throwable ignored) {
        }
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

    public static boolean getDefaultBoolean(String key) {
        return KEY_HIDE_DCINSIDE_UI.equals(key);
    }

    public static boolean getBoolean(String key) {
        boolean defaultValue = getDefaultBoolean(key);
        SharedPreferences preferences = prefs();
        if (preferences == null) {
            return defaultValue;
        }

        try {
            return preferences.getBoolean(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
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

    public static boolean isHideDcInsideUiEnabled() {
        return getBoolean(KEY_HIDE_DCINSIDE_UI);
    }
}
