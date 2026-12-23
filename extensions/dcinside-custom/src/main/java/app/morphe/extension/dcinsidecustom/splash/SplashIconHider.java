package app.morphe.extension.dcinsidecustom.splash;

import android.app.Activity;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Hides the DCInside emblem on the startup splash screen of {@code HomeActivity}.
 *
 * <p>The splash visual comes from {@code DCSplashTheme}: pre-31 its
 * {@code android:windowBackground} is a layer-list containing the centered splash icon, while
 * after first draw the app window still uses that drawable. While the toggle is enabled the
 * window background is replaced with the solid {@code windowSplashScreenBackground} color and the
 * original drawable is restored when the toggle is turned off.
 *
 * <p>On Android 12+ the platform splash is handled through
 * {@code SplashScreen.setOnExitAnimationListener} and {@code SplashScreenView.getIconView()} in
 * {@link SplashScreenCompat31}. That helper is only loaded on API 31+ so older runtimes never
 * resolve the platform splash classes.
 */
public final class SplashIconHider {
    private static final String HOME_ACTIVITY_CLASS = "com.dcinside.app.main.HomeActivity";
    private static final String SPLASH_BACKGROUND_ATTR = "windowSplashScreenBackground";
    private static final int FALLBACK_LIGHT_BACKGROUND = 0xffffffff;
    private static final int FALLBACK_NIGHT_BACKGROUND = 0xff262628;

    private static final Map<Activity, ActivityState> TRACKED_ACTIVITIES = new WeakHashMap<>();

    private SplashIconHider() {
    }

    public static void onActivityCreated(Activity activity) {
        apply(activity);
    }

    public static void onActivityStarted(Activity activity) {
        apply(activity);
    }

    public static void onActivityResumed(Activity activity) {
        apply(activity);
    }

    public static void onActivityDestroyed(Activity activity) {
        if (activity == null) {
            return;
        }

        try {
            synchronized (TRACKED_ACTIVITIES) {
                TRACKED_ACTIVITIES.remove(activity);
            }
        } catch (Throwable ignored) {
        }

        if (Build.VERSION.SDK_INT >= 31) {
            try {
                SplashScreenCompat31.cleanup(activity);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void refresh() {
        try {
            List<Activity> activities;
            synchronized (TRACKED_ACTIVITIES) {
                activities = new ArrayList<>(TRACKED_ACTIVITIES.keySet());
            }

            for (Activity activity : activities) {
                if (activity != null) {
                    apply(activity);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void apply(Activity activity) {
        if (activity == null) {
            return;
        }

        try {
            if (!HOME_ACTIVITY_CLASS.equals(activity.getClass().getName())) {
                return;
            }
        } catch (Throwable ignored) {
            return;
        }

        try {
            ActivityState state;
            synchronized (TRACKED_ACTIVITIES) {
                state = TRACKED_ACTIVITIES.get(activity);
                if (state == null) {
                    state = new ActivityState();
                    TRACKED_ACTIVITIES.put(activity, state);
                }
            }

            Window window = activity.getWindow();
            if (window == null) {
                return;
            }

            boolean hide = CustomSettings.isHideDcInsideUiEnabled();
            applyWindowBackground(activity, window, state, hide);

            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    SplashScreenCompat31.apply(activity, hide);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void applyWindowBackground(
            Activity activity,
            Window window,
            ActivityState state,
            boolean hide
    ) {
        try {
            if (hide) {
                boolean shouldApply;
                synchronized (state) {
                    shouldApply = !state.backgroundApplied;
                    if (shouldApply) {
                        Drawable original = null;
                        try {
                            View decorView = window.getDecorView();
                            if (decorView != null) {
                                original = decorView.getBackground();
                            }
                        } catch (Throwable ignored) {
                        }
                        state.originalBackground = original;
                        state.hasOriginalBackground = true;
                        state.backgroundApplied = true;
                    }
                }

                if (shouldApply) {
                    int color = resolveSplashBackgroundColor(activity);
                    window.setBackgroundDrawable(new ColorDrawable(color));
                }
                return;
            }

            Drawable original = null;
            boolean shouldRestore = false;
            synchronized (state) {
                if (state.backgroundApplied) {
                    state.backgroundApplied = false;
                    if (state.hasOriginalBackground) {
                        original = state.originalBackground;
                        shouldRestore = true;
                    }
                    state.originalBackground = null;
                    state.hasOriginalBackground = false;
                }
            }

            if (shouldRestore) {
                window.setBackgroundDrawable(original);
            }
        } catch (Throwable ignored) {
        }
    }

    private static int resolveSplashBackgroundColor(Activity activity) {
        try {
            Resources resources = activity.getResources();
            Resources.Theme theme = activity.getTheme();
            if (resources != null && theme != null) {
                TypedValue value = new TypedValue();

                int appAttr = resources.getIdentifier(
                        SPLASH_BACKGROUND_ATTR,
                        "attr",
                        activity.getPackageName()
                );
                if (appAttr != 0 && theme.resolveAttribute(appAttr, value, true)) {
                    int color = resolveColor(resources, theme, value);
                    if (color != 0) {
                        return color;
                    }
                }

                if (theme.resolveAttribute(
                        android.R.attr.windowSplashScreenBackground,
                        value,
                        true
                )) {
                    int color = resolveColor(resources, theme, value);
                    if (color != 0) {
                        return color;
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        try {
            Resources resources = activity.getResources();
            if (resources != null) {
                int nightMode = resources.getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK;
                if (nightMode == Configuration.UI_MODE_NIGHT_YES) {
                    return FALLBACK_NIGHT_BACKGROUND;
                }
            }
        } catch (Throwable ignored) {
        }
        return FALLBACK_LIGHT_BACKGROUND;
    }

    private static int resolveColor(
            Resources resources,
            Resources.Theme theme,
            TypedValue value
    ) {
        try {
            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return value.data;
            }
            if (value.resourceId != 0) {
                return resources.getColor(value.resourceId, theme);
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static final class ActivityState {
        Drawable originalBackground;
        boolean hasOriginalBackground;
        boolean backgroundApplied;
    }
}
