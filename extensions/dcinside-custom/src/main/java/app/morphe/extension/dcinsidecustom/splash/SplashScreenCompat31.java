package app.morphe.extension.dcinsidecustom.splash;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.window.SplashScreen;
import android.window.SplashScreenView;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Android 12+ platform splash screen handling. This class must only be loaded after checking
 * {@code Build.VERSION.SDK_INT >= 31}.
 */
final class SplashScreenCompat31 {
    private static final Map<Activity, ActivityState> STATES = new WeakHashMap<>();
    private static final Map<View, Float> ORIGINAL_ICON_ALPHAS = new WeakHashMap<>();

    private SplashScreenCompat31() {
    }

    static void apply(Activity activity, boolean hide) {
        if (activity == null) {
            return;
        }

        try {
            ActivityState state = getState(activity);
            if (hide) {
                registerExitListener(activity, state);
                updateAttachedSplashViews(activity, true);
            } else {
                clearExitListener(activity, state);
                updateAttachedSplashViews(activity, false);
            }
        } catch (Throwable ignored) {
        }
    }

    static void cleanup(Activity activity) {
        if (activity == null) {
            return;
        }

        try {
            ActivityState state;
            synchronized (STATES) {
                state = STATES.remove(activity);
            }
            if (state != null) {
                clearExitListener(activity, state);
            }
        } catch (Throwable ignored) {
        }
    }

    private static ActivityState getState(Activity activity) {
        synchronized (STATES) {
            ActivityState state = STATES.get(activity);
            if (state == null) {
                state = new ActivityState();
                STATES.put(activity, state);
            }
            return state;
        }
    }

    private static void registerExitListener(Activity activity, ActivityState state) {
        if (state.listenerRegistered) {
            return;
        }

        try {
            SplashScreen splashScreen = activity.getSplashScreen();
            if (splashScreen == null) {
                return;
            }

            // Implement the API 31 listener with a dynamic proxy instead of a compile-time
            // anonymous class. Otherwise R8 emits a synthetic copy of the platform interface
            // into the extension dex, which would leak a non-extension class into the .mpe.
            Class<?> listenerInterface = Class.forName(
                    "android.window.SplashScreen$OnExitAnimationListener"
            );
            if (state.listener == null) {
                state.listener = Proxy.newProxyInstance(
                        activity.getClass().getClassLoader(),
                        new Class<?>[]{listenerInterface},
                        new InvocationHandler() {
                            @Override
                            public Object invoke(Object proxy, Method method, Object[] args) {
                                if ("onSplashScreenExit".equals(method.getName())
                                        && args != null
                                        && args.length == 1
                                        && args[0] instanceof SplashScreenView) {
                                    handleExit(activity, (SplashScreenView) args[0]);
                                }
                                return null;
                            }
                        }
                );
            }

            // A custom exit listener replaces the platform exit animation, so handleExit always
            // removes the SplashScreenView immediately to avoid keeping the splash on screen.
            Method setter = SplashScreen.class.getMethod(
                    "setOnExitAnimationListener",
                    listenerInterface
            );
            setter.invoke(splashScreen, state.listener);
            state.listenerRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private static void clearExitListener(Activity activity, ActivityState state) {
        if (!state.listenerRegistered) {
            return;
        }

        state.listenerRegistered = false;
        state.listener = null;
        try {
            SplashScreen splashScreen = activity.getSplashScreen();
            if (splashScreen != null) {
                splashScreen.clearOnExitAnimationListener();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void handleExit(Activity activity, SplashScreenView view) {
        if (view == null) {
            return;
        }

        try {
            ActivityState state = getState(activity);
            state.listenerRegistered = false;
            state.listener = null;

            boolean hide = CustomSettings.isHideDcInsideUiEnabled();
            if (hide) {
                hideIcon(view, true);
            }
        } catch (Throwable ignored) {
        }

        try {
            view.remove();
        } catch (Throwable ignored) {
        }
    }

    private static void updateAttachedSplashViews(Activity activity, boolean hide) {
        try {
            View decorView = activity.getWindow() != null
                    ? activity.getWindow().getDecorView()
                    : null;
            if (decorView != null) {
                updateViewTree(decorView, hide);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void updateViewTree(View view, boolean hide) {
        if (view == null) {
            return;
        }

        if (view instanceof SplashScreenView) {
            hideIcon((SplashScreenView) view, hide);
            return;
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                updateViewTree(group.getChildAt(i), hide);
            }
        }
    }

    private static void hideIcon(SplashScreenView splashView, boolean hide) {
        try {
            View icon = splashView.getIconView();
            if (icon == null) {
                return;
            }

            synchronized (ORIGINAL_ICON_ALPHAS) {
                if (hide) {
                    if (!ORIGINAL_ICON_ALPHAS.containsKey(icon)) {
                        ORIGINAL_ICON_ALPHAS.put(icon, icon.getAlpha());
                    }
                    if (icon.getAlpha() != 0f) {
                        icon.setAlpha(0f);
                    }
                } else {
                    Float originalAlpha = ORIGINAL_ICON_ALPHAS.remove(icon);
                    if (originalAlpha != null && icon.getAlpha() != originalAlpha) {
                        icon.setAlpha(originalAlpha);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static final class ActivityState {
        boolean listenerRegistered;
        Object listener;
    }
}
