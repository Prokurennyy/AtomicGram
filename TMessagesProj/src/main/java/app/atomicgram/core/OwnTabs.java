package app.atomicgram.core;

import android.view.View;
import android.view.ViewParent;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.MainTabsLayout;

import java.lang.ref.WeakReference;

/** The tab bar of Liquid Glass shrinks to the chosen tab while a list under it goes down, and grows back on the way up. */
public final class OwnTabs {

    private static final int SHRINK_AFTER = 24, GROW_AFTER = 40; // dp of one direction
    private static WeakReference<MainTabsLayout> bar = new WeakReference<>(null);
    private static int distance;

    private OwnTabs() {}

    public static void attached(MainTabsLayout layout) {
        bar = new WeakReference<>(layout);
        distance = 0;
    }

    /** Every list of the app comes here, only the ones under the bar matter. */
    public static void scrolled(RecyclerView list, int dy) {
        final MainTabsLayout tabs = bar.get();
        if (tabs == null || dy == 0 || !tabs.isAttachedToWindow()) {
            return;
        }
        if (!OwnGlass.active()) {
            tabs.setShrunk(false);
            return;
        }
        if (list.getScrollState() == RecyclerView.SCROLL_STATE_IDLE || !isUnder(tabs, list)) {
            return;
        }
        if (distance != 0 && dy > 0 != distance > 0) {
            distance = 0;
        }
        distance += dy;
        if (distance >= AndroidUtilities.dp(SHRINK_AFTER)) {
            tabs.setShrunk(true);
        } else if (distance <= -AndroidUtilities.dp(GROW_AFTER) || !list.canScrollVertically(-1)) {
            tabs.setShrunk(false);
        }
    }

    /** The bar is in a wrapper next to the pages. */
    private static boolean isUnder(View tabs, View list) {
        final ViewParent wrapper = tabs.getParent();
        final ViewParent screen = wrapper == null ? null : wrapper.getParent();
        if (screen == null || !list.isShown()) {
            return false;
        }
        for (ViewParent parent = list.getParent(); parent != null; parent = parent.getParent()) {
            if (parent == screen) {
                return true;
            }
        }
        return false;
    }
}
