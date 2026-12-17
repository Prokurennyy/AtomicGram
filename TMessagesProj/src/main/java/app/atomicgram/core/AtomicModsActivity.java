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
import org.telegram.utils.recorder.audio.AudioRecordingSession;
import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;

/** Settings - Atomic Mods: everything that makes this app differ from Telegram, each part can be turned off. */
public class AtomicModsActivity extends UniversalFragment {

    public static final String TITLE = "Atomic Mods";

    private static final int STOCK = 1, GLASS = 2, MATERIAL = 3, COLOR = 100, NOISE = 200, QUALITY = 210;
    private static final int[] NOISES = {R.string.OwnNoiseOff, R.string.OwnNoiseSoft, R.string.OwnNoiseStrong};
    private static final int[] COLORS = {R.string.OwnColorWhite, R.string.OwnColorWallpaper, R.string.OwnColorBlue, R.string.OwnColorGreen, R.string.OwnColorOrange, R.string.OwnColorPink, R.string.OwnColorPurple};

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
        if (now == MATERIAL) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.OwnModsColor)));
            for (int i = 0; i < COLORS.length; i++) {
                items.add(UItem.asRadio(COLOR + i, LocaleController.getString(COLORS[i])).setChecked(i == OwnMaterial.chosen()));
            }
            items.add(UItem.asShadow(null));
        }
        items.add(UItem.asHeader(LocaleController.getString(R.string.OwnModsVoice)));
        items.add(UItem.asCheck(QUALITY, LocaleController.getString(R.string.OwnVoiceQuality)).setChecked(SharedSettings.ownVoiceHighQuality.get()));
        items.add(UItem.asShadow(LocaleController.getString(R.string.OwnVoiceQualityInfo)));
        items.add(UItem.asHeader(LocaleController.getString(R.string.OwnModsNoise)));
        for (int i = 0; i < NOISES.length; i++) {
            items.add(UItem.asRadio(NOISE + i, LocaleController.getString(NOISES[i])).setChecked(i == SharedSettings.audioRecorderNoiseSuppression.get().ordinal()));
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.OwnNoiseInfo)));
    }

    private static int current() {
        return OwnGlass.active() ? GLASS : OwnMaterial.active() ? MATERIAL : STOCK;
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == QUALITY) {
            SharedSettings.ownVoiceHighQuality.set(!SharedSettings.ownVoiceHighQuality.get());
            listView.adapter.update(true);
            return;
        }
        if (item.id >= NOISE && item.id < NOISE + NOISES.length) {
            SharedSettings.audioRecorderNoiseSuppression.set(AudioRecordingSession.NoiseSuppression.values()[item.id - NOISE]);
            listView.adapter.update(true);
            return;
        }
        if (item.id >= COLOR && item.id < COLOR + COLORS.length && OwnMaterial.active()) {
            OwnMaterial.choose(item.id - COLOR);
            apply(Theme.getActiveTheme(), Theme.getActiveTheme() == Theme.getCurrentNightTheme());
            return;
        }
        if (item.id < STOCK || item.id > MATERIAL || item.id == current()) {
            return;
        }
        final Theme.ThemeInfo theme = item.id == GLASS ? OwnGlass.turnOn() : item.id == MATERIAL ? OwnMaterial.turnOn() : OwnGlass.turnOff();
        apply(theme, theme == Theme.getCurrentNightTheme() && item.id != GLASS);
    }

    private void apply(Theme.ThemeInfo theme, boolean night) {
        if (theme != null) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needSetDayNightTheme, theme, night, null, -1);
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
