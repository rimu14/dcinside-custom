package app.morphe.extension.dcinsidecustom.title;

import android.widget.TextView;

import app.morphe.extension.dcinsidecustom.settings.CustomSettings;

/**
 * Hides the larger top title shown above the post content on the post read screen.
 *
 * <p>Called from the end of {@code DcToolbar.setTitle(CharSequence)} with the toolbar's
 * title TextView.
 */
public final class ReadTopTitleHider {
    private static final TitleVisibilityController CONTROLLER = new TitleVisibilityController();

    private ReadTopTitleHider() {
    }

    public static void apply(TextView titleView) {
        try {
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
