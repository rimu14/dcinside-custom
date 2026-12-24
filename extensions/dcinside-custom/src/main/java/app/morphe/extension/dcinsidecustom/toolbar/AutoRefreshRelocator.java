package app.morphe.extension.dcinsidecustom.toolbar;

import android.content.res.Resources;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageButton;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Moves the gallery post list auto-refresh/pause icon next to the toolbar navigation button
 * while the DCInside UI hiding toggle is enabled.
 *
 * <p>The button is the {@code toolbar_left_icon} ImageView inside the {@code toolbar_overlay}
 * ConstraintLayout inflated by {@code DcListToolbar}. The target horizontal position is computed
 * in toolbar coordinates: the right edge of the left navigation/menu {@code ImageButton} plus a
 * small gap (with a {@code 48dp} fallback before the navigation button is laid out). The icon's
 * translation is derived from the difference between its current left edge in the parent and the
 * target left edge in the parent, taking the offsets of intermediate ancestor views (such as
 * {@code toolbar_overlay}) into account. Resetting the translation restores the original position
 * exactly, and touch hit-testing follows the translation.
 *
 * <p>Both the toolbar and the icon are observed for layout changes because either the navigation
 * button or the icon's own constrained position can change independently.
 *
 * <p>Because the title TextView stays visible (only its alpha is zeroed) and can be wide enough
 * to overlap the relocated icon, the icon is also raised above its siblings while relocated.
 * Otherwise the later-drawn centered title block would draw over the icon and win touch
 * dispatch in the overlap area.
 */
public final class AutoRefreshRelocator {
    private static final String ICON_ID_NAME = "toolbar_left_icon";
    private static final float RELOCATED_Z = 1f;
    private static final float ICON_GAP_DP = 4f;
    private static final float FALLBACK_NAV_RIGHT_DP = 48f;

    private static final Map<View, TrackedState> TRACKED_ICONS = new WeakHashMap<>();

    private AutoRefreshRelocator() {
    }

    /**
     * Starts tracking the auto-refresh icon owned by the given gallery list toolbar.
     */
    public static void apply(View toolbar) {
        try {
            if (!(toolbar instanceof ViewGroup)) {
                return;
            }

            View icon = findLeftIcon(toolbar);
            if (icon == null) {
                return;
            }

            TrackedState state;
            boolean attachIconListener = false;
            boolean attachToolbarListener = false;
            synchronized (TRACKED_ICONS) {
                state = TRACKED_ICONS.get(icon);
                if (state == null) {
                    state = new TrackedState(icon, toolbar);
                    TRACKED_ICONS.put(icon, state);
                    attachIconListener = true;
                    attachToolbarListener = true;
                } else if (state.toolbarRef.get() != toolbar) {
                    state.toolbarRef = new WeakReference<>(toolbar);
                    attachToolbarListener = true;
                }
            }

            if (attachIconListener) {
                icon.addOnLayoutChangeListener(state);
            }
            if (attachToolbarListener) {
                toolbar.addOnLayoutChangeListener(state);
            }

            update(icon, toolbar);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Re-applies the current setting to every tracked auto-refresh icon.
     */
    public static void refresh() {
        try {
            List<Map.Entry<View, TrackedState>> entries;
            synchronized (TRACKED_ICONS) {
                entries = new ArrayList<>(TRACKED_ICONS.entrySet());
            }

            for (Map.Entry<View, TrackedState> entry : entries) {
                View icon = entry.getKey();
                TrackedState state = entry.getValue();
                if (icon != null && state != null) {
                    update(icon, state.toolbarRef.get());
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void update(View icon, View toolbar) {
        try {
            if (icon == null) {
                return;
            }

            TrackedState state;
            synchronized (TRACKED_ICONS) {
                state = TRACKED_ICONS.get(icon);
            }
            if (state == null) {
                return;
            }

            if (!CustomSettings.isHideDcInsideUiEnabled()) {
                if (icon.getTranslationX() != 0f) {
                    icon.setTranslationX(0f);
                }
                if (icon.getZ() != state.originalZ) {
                    icon.setZ(state.originalZ);
                }
                return;
            }

            if (toolbar == null) {
                toolbar = state.toolbarRef.get();
            }
            if (toolbar == null) {
                return;
            }

            float targetXInToolbar =
                    resolveNavRightInToolbar(toolbar) + dp(toolbar, ICON_GAP_DP);
            float ancestorLeftInToolbar = resolveAncestorLeftInToolbar(icon, toolbar);
            float targetLeftInParent = targetXInToolbar - ancestorLeftInToolbar;
            float translationX = targetLeftInParent - icon.getLeft();
            if (icon.getTranslationX() != translationX) {
                icon.setTranslationX(translationX);
            }

            float targetZ = Math.max(state.originalZ, RELOCATED_Z);
            if (icon.getZ() != targetZ) {
                icon.setZ(targetZ);
            }
        } catch (Throwable ignored) {
        }
    }

    private static float resolveNavRightInToolbar(View toolbar) {
        View navButton = findNavigationButton(toolbar);
        if (navButton != null && navButton.getWidth() > 0) {
            return navButton.getRight();
        }
        return dp(toolbar, FALLBACK_NAV_RIGHT_DP);
    }

    private static View findNavigationButton(View toolbar) {
        if (!(toolbar instanceof ViewGroup)) {
            return null;
        }

        ViewGroup group = (ViewGroup) toolbar;
        View leftmost = null;
        for (int i = 0, count = group.getChildCount(); i < count; i++) {
            View child = group.getChildAt(i);
            if (!(child instanceof ImageButton) || child.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (leftmost == null || child.getLeft() < leftmost.getLeft()) {
                leftmost = child;
            }
        }
        return leftmost;
    }

    private static float resolveAncestorLeftInToolbar(View icon, View toolbar) {
        float left = 0f;
        ViewParent parent = icon != null ? icon.getParent() : null;
        int guard = 0;
        while (parent instanceof View && parent != toolbar && guard < 128) {
            View parentView = (View) parent;
            left += parentView.getLeft();
            parent = parentView.getParent();
            guard++;
        }
        return left;
    }

    private static float dp(View view, float value) {
        try {
            Resources resources = view.getResources();
            if (resources != null) {
                return TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        value,
                        resources.getDisplayMetrics()
                );
            }
        } catch (Throwable ignored) {
        }
        return value;
    }

    private static View findLeftIcon(View toolbar) {
        try {
            Resources resources = toolbar.getResources();
            int iconId = resources.getIdentifier(
                    ICON_ID_NAME,
                    "id",
                    toolbar.getContext().getPackageName()
            );
            if (iconId != 0) {
                View icon = toolbar.findViewById(iconId);
                if (icon != null) {
                    return icon;
                }
            }
        } catch (Throwable ignored) {
        }

        return null;
    }

    private static final class TrackedState implements View.OnLayoutChangeListener {
        private final WeakReference<View> iconRef;
        private WeakReference<View> toolbarRef;
        private final float originalZ;

        private TrackedState(View icon, View toolbar) {
            this.iconRef = new WeakReference<>(icon);
            this.toolbarRef = new WeakReference<>(toolbar);
            this.originalZ = icon.getZ();
        }

        @Override
        public void onLayoutChange(
                View view,
                int left,
                int top,
                int right,
                int bottom,
                int oldLeft,
                int oldTop,
                int oldRight,
                int oldBottom
        ) {
            update(iconRef.get(), toolbarRef.get());
        }
    }
}
