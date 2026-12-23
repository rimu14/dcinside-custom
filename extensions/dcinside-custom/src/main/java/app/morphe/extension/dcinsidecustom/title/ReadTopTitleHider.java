package app.morphe.extension.dcinsidecustom.title;

import android.view.View;
import android.widget.TextView;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Hides the larger top title shown above the post content on the post read screen.
 *
 * <p>Called from the end of {@code DcToolbar.setTitle(CharSequence)} with the toolbar view.
 */
public final class ReadTopTitleHider {
    private static final String TOOLBAR_ID_RESOURCE = "post_read_toolbar";
    private static final int TOOLBAR_ID_FALLBACK = 0x7f0b0c7d;
    private static final String TITLE_ID_RESOURCE = "toolbar_title";
    private static final int TITLE_ID_FALLBACK = 0x7f0b1268;

    private static final TitleVisibilityController CONTROLLER = new TitleVisibilityController();

    private ReadTopTitleHider() {
    }

    public static void apply(View toolbar) {
        try {
            TextView titleView = TitleVisibilityController.resolveToolbarTitle(
                    toolbar,
                    TOOLBAR_ID_RESOURCE,
                    TOOLBAR_ID_FALLBACK,
                    TITLE_ID_RESOURCE,
                    TITLE_ID_FALLBACK
            );
            if (titleView == null) {
                return;
            }

            CONTROLLER.apply(titleView, CustomSettings.isHideReadTopTitleEnabled());
        } catch (Throwable ignored) {
        }
    }

    public static void refresh() {
        try {
            CONTROLLER.refresh(CustomSettings.isHideReadTopTitleEnabled());
        } catch (Throwable ignored) {
        }
    }
}
