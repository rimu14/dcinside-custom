package app.morphe.extension.dcinsidecustom.split;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

public final class SplitEmptyLogoHider {
    private static final String EMPTY_TEXT_RESOURCE = "post_container_no_read";
    private static final String EMPTY_TEXT_FALLBACK = "선택된 글이 없습니다.";
    private static final String EMPTY_LOGO_RESOURCE = "no_read";

    private static final Map<TextView, Drawable> ORIGINAL_TOP_DRAWABLES = new WeakHashMap<>();
    private static final Map<Activity, Boolean> TRACKED_ACTIVITIES = new WeakHashMap<>();

    private SplitEmptyLogoHider() {
    }

    public static void apply(Activity activity) {
        if (activity == null) {
            return;
        }

        try {
            synchronized (TRACKED_ACTIVITIES) {
                TRACKED_ACTIVITIES.put(activity, Boolean.TRUE);
            }

            View decorView = activity.getWindow() != null
                    ? activity.getWindow().getDecorView()
                    : null;
            if (decorView == null) {
                return;
            }

            boolean hide = CustomSettings.isHideDcInsideUiEnabled();
            String targetText = resolveTargetText(activity);
            Drawable fallbackLogo = hide ? resolveFallbackLogo(activity) : null;
            updateViewTree(decorView, targetText, hide, fallbackLogo);
        } catch (Throwable ignored) {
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

    private static void updateViewTree(
            View view,
            String targetText,
            boolean hide,
            Drawable fallbackLogo
    ) {
        if (view == null) {
            return;
        }

        if (view instanceof TextView) {
            updateTextView((TextView) view, targetText, hide, fallbackLogo);
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                updateViewTree(group.getChildAt(i), targetText, hide, fallbackLogo);
            }
        }
    }

    private static void updateTextView(
            TextView textView,
            String targetText,
            boolean hide,
            Drawable fallbackLogo
    ) {
        CharSequence text = textView.getText();
        if (text == null) {
            return;
        }

        if (!text.toString().trim().equals(targetText)) {
            return;
        }

        Drawable[] drawables = textView.getCompoundDrawables();
        if (drawables == null || drawables.length < 4) {
            return;
        }

        Drawable currentTop = drawables[1];

        if (hide) {
            if (currentTop != null) {
                synchronized (ORIGINAL_TOP_DRAWABLES) {
                    ORIGINAL_TOP_DRAWABLES.put(textView, currentTop);
                }
                textView.setCompoundDrawablesWithIntrinsicBounds(
                        drawables[0],
                        null,
                        drawables[2],
                        drawables[3]
                );
            } else {
                synchronized (ORIGINAL_TOP_DRAWABLES) {
                    if (!ORIGINAL_TOP_DRAWABLES.containsKey(textView) && fallbackLogo != null) {
                        ORIGINAL_TOP_DRAWABLES.put(textView, fallbackLogo);
                    }
                }
            }
            return;
        }

        Drawable originalTop;
        synchronized (ORIGINAL_TOP_DRAWABLES) {
            originalTop = ORIGINAL_TOP_DRAWABLES.remove(textView);
        }

        if (originalTop != null && currentTop == null) {
            textView.setCompoundDrawablesWithIntrinsicBounds(
                    drawables[0],
                    originalTop,
                    drawables[2],
                    drawables[3]
            );
        }
    }

    private static String resolveTargetText(Activity activity) {
        try {
            Resources resources = activity.getResources();
            int resourceId = resources.getIdentifier(
                    EMPTY_TEXT_RESOURCE,
                    "string",
                    activity.getPackageName()
            );
            if (resourceId != 0) {
                CharSequence text = resources.getText(resourceId);
                if (text != null && text.length() > 0) {
                    return text.toString().trim();
                }
            }
        } catch (Throwable ignored) {
        }

        return EMPTY_TEXT_FALLBACK;
    }

    private static Drawable resolveFallbackLogo(Activity activity) {
        try {
            Resources resources = activity.getResources();
            int resourceId = resources.getIdentifier(
                    EMPTY_LOGO_RESOURCE,
                    "drawable",
                    activity.getPackageName()
            );
            if (resourceId != 0) {
                return resources.getDrawable(resourceId, activity.getTheme());
            }
        } catch (Throwable ignored) {
        }

        return null;
    }
}
