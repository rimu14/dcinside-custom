package app.morphe.extension.dcinsidecustom.title;

import android.widget.TextView;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Hides the gallery name shown at the top of the gallery post list screen.
 *
 * <p>Called from the end of {@code DcListToolbar.setTitle(CharSequence)} with the toolbar's
 * title TextView.
 */
public final class GalleryListTitleHider {
    private static final TitleVisibilityController CONTROLLER = new TitleVisibilityController();

    private GalleryListTitleHider() {
    }

    public static void apply(TextView titleView) {
        try {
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
