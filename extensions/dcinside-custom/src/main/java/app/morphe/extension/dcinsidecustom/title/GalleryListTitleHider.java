package app.morphe.extension.dcinsidecustom.title;

import android.view.View;
import android.widget.TextView;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Hides the gallery name shown at the top of the gallery post list screen.
 *
 * <p>Called from the end of {@code DcListToolbar.setTitle(CharSequence)} with the toolbar view.
 */
public final class GalleryListTitleHider {
    private static final String TOOLBAR_ID_RESOURCE = "list_toolbar";
    private static final int TOOLBAR_ID_FALLBACK = 0x7f0b0866;
    private static final String TITLE_ID_RESOURCE = "toolbar_title";
    private static final int TITLE_ID_FALLBACK = 0x7f0b1268;

    private static final TitleVisibilityController CONTROLLER = new TitleVisibilityController();

    private GalleryListTitleHider() {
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

            CONTROLLER.apply(titleView, CustomSettings.isHideGalleryListTitleEnabled());
        } catch (Throwable ignored) {
        }
    }

    public static void refresh() {
        try {
            CONTROLLER.refresh(CustomSettings.isHideGalleryListTitleEnabled());
        } catch (Throwable ignored) {
        }
    }
}
