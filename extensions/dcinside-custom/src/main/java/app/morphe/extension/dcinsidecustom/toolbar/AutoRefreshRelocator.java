package app.morphe.extension.dcinsidecustom.toolbar;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;

import androidx.appcompat.widget.Toolbar;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/** Keeps the original auto-refresh/pause button next to the gallery menu. */
public final class AutoRefreshRelocator {
    private static final int ICON_GAP_DP = 4;
    private static final Map<View, TrackedState> TRACKED_ICONS = new WeakHashMap<>();

    private AutoRefreshRelocator() {
    }

    public static void apply(View view) {
        if (!(view instanceof Toolbar)) {
            return;
        }
        Toolbar toolbar = (Toolbar) view;
        int id = toolbar.getResources().getIdentifier(
                "toolbar_left_icon", "id", toolbar.getContext().getPackageName());
        View icon = id == 0 ? null : toolbar.findViewById(id);
        if (icon == null || !(icon.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup overlay = (ViewGroup) icon.getParent();
        if (overlay.getParent() != toolbar) {
            return;
        }

        TrackedState state = TRACKED_ICONS.get(icon);
        if (state == null) {
            state = new TrackedState(icon);
            TRACKED_ICONS.put(icon, state);
            icon.addOnLayoutChangeListener(state);
            overlay.addOnLayoutChangeListener(state);
            toolbar.addOnLayoutChangeListener(state);
        }
        state.update();
    }

    public static void refresh() {
        for (TrackedState state : TRACKED_ICONS.values()) {
            state.update();
        }
    }

    private static int navigationRight(Toolbar toolbar) {
        for (int i = 0; i < toolbar.getChildCount(); i++) {
            View child = toolbar.getChildAt(i);
            if (child instanceof ImageButton && child.getVisibility() == View.VISIBLE
                    && child.getWidth() > 0) {
                return child.getRight();
            }
        }
        return 0;
    }

    private static final class TrackedState implements View.OnLayoutChangeListener {
        private final WeakReference<View> iconRef;
        private boolean relocated;
        private int originalInset;
        private boolean originalClipToPadding;
        private float originalTranslationX;
        private float originalZ;

        TrackedState(View icon) {
            iconRef = new WeakReference<>(icon);
        }

        void update() {
            View icon = iconRef.get();
            if (icon == null || !(icon.getParent() instanceof ViewGroup)) {
                return;
            }
            ViewGroup overlay = (ViewGroup) icon.getParent();
            if (!(overlay.getParent() instanceof Toolbar)) {
                return;
            }
            Toolbar toolbar = (Toolbar) overlay.getParent();

            // DCInside owns the drawable, visibility and click listener for both states.
            if (icon.getVisibility() != View.VISIBLE || !CustomSettings.isHideDcInsideUiEnabled()) {
                if (relocated) {
                    relocated = false;
                    setNavigationInset(toolbar, originalInset);
                    overlay.setClipToPadding(originalClipToPadding);
                    icon.setTranslationX(originalTranslationX);
                    icon.setZ(originalZ);
                }
                return;
            }

            if (!relocated) {
                originalInset = toolbar.getContentInsetStartWithNavigation();
                originalClipToPadding = overlay.getClipToPadding();
                originalTranslationX = icon.getTranslationX();
                originalZ = icon.getZ();
                relocated = true;

                // AppCompat reserves 72/80dp at the start, beyond the menu's right edge.
                // Let the overlay start at the menu so taps stay inside its bounds.
                setNavigationInset(toolbar, 0);
                // DcListToolbar adds up to 20dp of padding after measuring the title.
                overlay.setClipToPadding(false);
                icon.setZ(Math.max(originalZ, 1f));
            }

            if (icon.getWidth() == 0 || overlay.getWidth() < icon.getWidth()) {
                return;
            }
            int gap = Math.round(ICON_GAP_DP * toolbar.getResources().getDisplayMetrics().density);
            int target = navigationRight(toolbar) + gap - overlay.getLeft();
            // The inset change can take another layout pass. Never translate past a parent edge.
            int left = Math.max(0, Math.min(target, overlay.getWidth() - icon.getWidth()));
            icon.setTranslationX(left - icon.getLeft());
        }

        private static void setNavigationInset(Toolbar toolbar, int inset) {
            toolbar.setContentInsetStartWithNavigation(inset);
            // The app can show or hide the icon after attachment. A layout request made
            // from a child layout callback can be consumed by the pass already in progress.
            if (toolbar.isInLayout()) {
                toolbar.post(toolbar::requestLayout);
            }
        }

        @Override
        public void onLayoutChange(View view, int left, int top, int right, int bottom,
                                   int oldLeft, int oldTop, int oldRight, int oldBottom) {
            update();
        }
    }
}
