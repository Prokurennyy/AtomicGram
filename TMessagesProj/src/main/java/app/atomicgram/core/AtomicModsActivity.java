package app.atomicgram.core;

import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Settings - Atomic Mods: everything that makes this app differ from Telegram, each part can be turned off. */
public class AtomicModsActivity extends UniversalFragment {

    public static final String TITLE = "Atomic Mods";

    private static final int STOCK = 1, GLASS = 2, MATERIAL = 3;

    @Override
    protected CharSequence getTitle() {
        return TITLE;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final int now = current();
        items.add(UItem.asHeader(LocaleController.getString(R.string.OwnModsLook)));
        items.add(UItem.asRadio(GLASS, "Liquid Glass").setChecked(now == GLASS));
        items.add(UItem.asRadio(MATERIAL, "Material 3").setChecked(now == MATERIAL));
        items.add(UItem.asRadio(STOCK, LocaleController.getString(R.string.OwnModsStock)).setChecked(now == STOCK));
        items.add(UItem.asShadow(LocaleController.getString(R.string.OwnModsLookInfo)));
    }

    private static int current() {
        return OwnGlass.active() ? GLASS : OwnMaterial.active() ? MATERIAL : STOCK;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id < STOCK || item.id > MATERIAL || item.id == current()) {
            return;
        }
        final Theme.ThemeInfo theme = item.id == GLASS ? OwnGlass.turnOn() : item.id == MATERIAL ? OwnMaterial.turnOn() : OwnGlass.turnOff();
        if (theme != null) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, theme == Theme.getCurrentNightTheme() && item.id != GLASS, null, -1);
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (listView != null) {
                listView.adapter.update(true);
            }
        }, 350);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
