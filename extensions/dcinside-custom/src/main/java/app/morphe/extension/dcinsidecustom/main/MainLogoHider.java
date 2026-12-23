package app.morphe.extension.dcinsidecustom.main;

import android.content.res.Resources;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Hides the DCInside logo shown at the top of the main screen.
 *
 * <p>In {@code fragment_main_basic.xml} and {@code fragment_main_split.xml}, the logo is an
 * untagged overlay {@code ImageView} (src {@code index_dc_logo}) that is a direct sibling of
 * {@code main_toolbar} inside the toolbar's parent {@code ConstraintLayout}. Because it overlays
 * the toolbar, {@link View#INVISIBLE} hides it without collapsing or shifting any toolbar
 * controls. The original visibility is restored when the toggle is turned off.
 */
public final class MainLogoHider {
    private static final String MAIN_TOOLBAR_ID_NAME = "main_toolbar";

    private static final Map<View, LogoState> TRACKED_LOGOS = new WeakHashMap<>();

    private MainLogoHider() {
    }

    public static void apply(View root) {
        try {
            if (root == null) {
                return;
            }

            View toolbar = findMainToolbar(root);
            if (toolbar == null) {
                return;
            }

            ViewParent parent = toolbar.getParent();
            if (!(parent instanceof ViewGroup)) {
                return;
            }

            ViewGroup toolbarParent = (ViewGroup) parent;
            boolean hide = CustomSettings.isHideDcInsideUiEnabled();
            for (int i = 0, count = toolbarParent.getChildCount(); i < count; i++) {
                View child = toolbarParent.getChildAt(i);
                if (child == toolbar || !(child instanceof ImageView)) {
                    continue;
                }

                LogoState state;
                synchronized (TRACKED_LOGOS) {
                    state = TRACKED_LOGOS.get(child);
                    if (state == null) {
                        state = new LogoState();
                        TRACKED_LOGOS.put(child, state);
                    }
                }
                update(child, state, hide);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void refresh() {
        try {
            boolean hide = CustomSettings.isHideDcInsideUiEnabled();
            List<Map.Entry<View, LogoState>> entries;
            synchronized (TRACKED_LOGOS) {
                entries = new ArrayList<>(TRACKED_LOGOS.entrySet());
            }

            for (Map.Entry<View, LogoState> entry : entries) {
                View logo = entry.getKey();
                if (logo != null) {
                    update(logo, entry.getValue(), hide);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void update(View logo, LogoState state, boolean hide) {
        try {
            if (hide) {
                if (state.hiddenByUs) {
                    if (logo.getVisibility() != View.INVISIBLE) {
                        logo.setVisibility(View.INVISIBLE);
                    }
                    return;
                }

                int currentVisibility = logo.getVisibility();
                if (currentVisibility != View.INVISIBLE) {
                    state.savedVisibility = currentVisibility;
                    state.hiddenByUs = true;
                    logo.setVisibility(View.INVISIBLE);
                }
                return;
            }

            if (!state.hiddenByUs) {
                return;
            }

            state.hiddenByUs = false;
            if (logo.getVisibility() == View.INVISIBLE) {
                logo.setVisibility(state.savedVisibility);
            }
        } catch (Throwable ignored) {
        }
    }

    private static View findMainToolbar(View root) {
        try {
            Resources resources = root.getResources();
            int toolbarId = resources.getIdentifier(
                    MAIN_TOOLBAR_ID_NAME,
                    "id",
                    root.getContext().getPackageName()
            );
            if (toolbarId != 0) {
                return root.findViewById(toolbarId);
            }
        } catch (Throwable ignored) {
        }

        return null;
    }

    private static final class LogoState {
        int savedVisibility = View.VISIBLE;
        boolean hiddenByUs;
    }
}
