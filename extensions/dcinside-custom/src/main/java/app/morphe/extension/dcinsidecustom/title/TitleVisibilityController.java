package app.morphe.extension.dcinsidecustom.title;

import android.view.View;
import android.widget.TextView;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tracks title views owned by app toolbars and hides or restores only the tracked view.
 *
 * <p>The app sets the title text and its visibility together from {@code setTitle(CharSequence)}.
 * Empty titles are intentionally treated as app-hidden: they are never resurrected when the
 * feature is turned off, and any saved visibility from a previous non-empty title is discarded.
 */
public final class TitleVisibilityController {
    private final Map<TextView, ViewState> trackedViews = new WeakHashMap<>();

    public synchronized void apply(TextView titleView, boolean hide) {
        if (titleView == null) {
            return;
        }

        ViewState state = trackedViews.get(titleView);
        if (state == null) {
            state = new ViewState();
            trackedViews.put(titleView, state);
        }

        update(titleView, state, hide);
    }

    public synchronized void refresh(boolean hide) {
        for (Map.Entry<TextView, ViewState> entry : trackedViews.entrySet()) {
            TextView titleView = entry.getKey();
            if (titleView != null) {
                update(titleView, entry.getValue(), hide);
            }
        }
    }

    private static void update(TextView titleView, ViewState state, boolean hide) {
        boolean hasTitle = hasTitleText(titleView);

        if (hide) {
            if (!hasTitle) {
                // The app hid the empty title itself. Forget any saved visibility so a later
                // non-empty title captures the app's fresh visibility.
                state.hiddenByUs = false;
                return;
            }

            if (state.hiddenByUs) {
                // The app re-applied VISIBLE for a new non-empty title; keep it hidden.
                if (titleView.getVisibility() != View.GONE) {
                    titleView.setVisibility(View.GONE);
                }
                return;
            }

            int currentVisibility = titleView.getVisibility();
            if (currentVisibility != View.GONE) {
                state.savedVisibility = currentVisibility;
                state.hiddenByUs = true;
                titleView.setVisibility(View.GONE);
            }
            return;
        }

        if (!state.hiddenByUs) {
            return;
        }

        state.hiddenByUs = false;
        if (hasTitle && titleView.getVisibility() != state.savedVisibility) {
            titleView.setVisibility(state.savedVisibility);
        }
    }

    private static boolean hasTitleText(TextView titleView) {
        CharSequence text = titleView.getText();
        return text != null && text.length() > 0;
    }

    private static final class ViewState {
        int savedVisibility = View.VISIBLE;
        boolean hiddenByUs;
    }
}
