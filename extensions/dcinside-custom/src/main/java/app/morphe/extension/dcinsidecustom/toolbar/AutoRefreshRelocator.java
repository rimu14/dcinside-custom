package app.morphe.extension.dcinsidecustom.toolbar;

import android.content.res.Resources;
import android.view.View;
import android.view.ViewGroup;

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
 * ConstraintLayout inflated by {@code DcListToolbar}. In the app layout it is constrained to the
 * start of the centered title block. Instead of rewriting its ConstraintLayout parameters, the
 * icon is translated to the start of the overlay (which the AppCompat Toolbar lays out directly
 * after its navigation button). Resetting the translation restores the original position
 * exactly, and touch hit-testing follows the translation.
 *
 * <p>Because the title TextView stays visible (only its alpha is zeroed) and can be wide enough
 * to overlap the relocated icon, the icon is also raised above its siblings while relocated.
 * Otherwise the later-drawn centered title block would draw over the icon and win touch
 * dispatch in the overlap area.
 */
public final class AutoRefreshRelocator {
    private static final String ICON_ID_NAME = "toolbar_left_icon";
    private static final float RELOCATED_Z = 1f;

    private static final Map<View, Float> TRACKED_ICONS = new WeakHashMap<>();

    private static final View.OnLayoutChangeListener ICON_LAYOUT_LISTENER =
            new View.OnLayoutChangeListener() {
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
                    update(view);
                }
            };

    private AutoRefreshRelocator() {
    }

    /**
     * Starts tracking the auto-refresh icon owned by the given gallery list toolbar.
     */
    public static void apply(View toolbar) {
        try {
            View icon = findLeftIcon(toolbar);
            if (icon == null) {
                return;
            }

            synchronized (TRACKED_ICONS) {
                if (!TRACKED_ICONS.containsKey(icon)) {
                    TRACKED_ICONS.put(icon, icon.getZ());
                    icon.addOnLayoutChangeListener(ICON_LAYOUT_LISTENER);
                }
            }

            update(icon);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Re-applies the current setting to every tracked auto-refresh icon.
     */
    public static void refresh() {
        try {
            List<View> icons;
            synchronized (TRACKED_ICONS) {
                icons = new ArrayList<>(TRACKED_ICONS.keySet());
            }

            for (View icon : icons) {
                if (icon != null) {
                    update(icon);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void update(View icon) {
        try {
            if (icon == null) {
                return;
            }

            boolean hide = CustomSettings.isHideDcInsideUiEnabled();
            float translationX = hide ? -icon.getLeft() : 0f;
            if (icon.getTranslationX() != translationX) {
                icon.setTranslationX(translationX);
            }

            float originalZ;
            synchronized (TRACKED_ICONS) {
                Float savedZ = TRACKED_ICONS.get(icon);
                originalZ = savedZ != null ? savedZ : 0f;
            }
            float targetZ = hide ? Math.max(originalZ, RELOCATED_Z) : originalZ;
            if (icon.getZ() != targetZ) {
                icon.setZ(targetZ);
            }
        } catch (Throwable ignored) {
        }
    }

    private static View findLeftIcon(View toolbar) {
        if (!(toolbar instanceof ViewGroup)) {
            return null;
        }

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
}
