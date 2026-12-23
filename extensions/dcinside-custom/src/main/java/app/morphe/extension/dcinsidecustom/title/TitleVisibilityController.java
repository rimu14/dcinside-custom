package app.morphe.extension.dcinsidecustom.title;

import android.widget.TextView;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tracks title views owned by app toolbars and hides or restores only the tracked view's alpha.
 *
 * <p>The title is hidden with {@code setAlpha(0f)} instead of changing its visibility, so the
 * TextView stays in the layout and keeps receiving clicks while hidden. The app still owns the
 * title's visibility and sets the text and visibility together from {@code setTitle(CharSequence)}.
 * Empty titles are intentionally treated as app-hidden: they are never resurrected when the
 * feature is turned off, and any saved alpha from a previous non-empty title is discarded.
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
                // Empty title: the app has hidden it itself. Restore our alpha (the app keeps
                // visibility GONE) and forget the saved state so a later non-empty title captures
                // the app's fresh alpha.
                restoreAlphaIfNeeded(titleView, state);
                state.hiddenByUs = false;
                return;
            }

            if (state.hiddenByUs) {
                // The app re-applied the title for a new non-empty value; keep it transparent.
                if (titleView.getAlpha() != 0f) {
                    titleView.setAlpha(0f);
                }
                return;
            }

            float currentAlpha = titleView.getAlpha();
            if (currentAlpha != 0f) {
                state.savedAlpha = currentAlpha;
                state.hiddenByUs = true;
                titleView.setAlpha(0f);
            }
            return;
        }

        if (!state.hiddenByUs) {
            return;
        }

        state.hiddenByUs = false;
        if (hasTitle) {
            if (titleView.getAlpha() != state.savedAlpha) {
                titleView.setAlpha(state.savedAlpha);
            }
        } else {
            restoreAlphaIfNeeded(titleView, state);
        }
    }

    private static void restoreAlphaIfNeeded(TextView titleView, ViewState state) {
        if (titleView.getAlpha() == 0f && state.savedAlpha != 0f) {
            titleView.setAlpha(state.savedAlpha);
        }
    }

    private static boolean hasTitleText(TextView titleView) {
        CharSequence text = titleView.getText();
        return text != null && text.length() > 0;
    }

    private static final class ViewState {
        float savedAlpha = 1f;
        boolean hiddenByUs;
    }
}
