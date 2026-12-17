package app.atomicgram.core;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;

/**
 * Our look: black liquid glass. The lens itself is Telegram's, see LiquidGlassEffect,
 * here are its colours, the smoke behind it and the first start.
 * The palette is assets/atomicgram.attheme, made by tools/own/theme.py.
 */
public final class OwnGlass {

    /** The name of the theme, also the key it is stored with. */
    public static final String THEME = "AtomicGram";
    public static final String ASSET = "atomicgram.attheme";

    private static final String APPLIED = "own_glass_applied";

    private static final int SMOKE_W = 270, SMOKE_H = 600;
    private static Bitmap smoke;

    private OwnGlass() {}

    public static boolean active() {
        final Theme.ThemeInfo theme = Theme.getActiveTheme();
        return theme != null && THEME.equals(theme.name);
    }

    /** Telegram's panels are 85% opaque and hide the lens: ours let more through, the text on them stays readable. */
    public static int panel(int color) {
        final int alpha = Color.alpha(color);
        if (alpha < 0x99 || alpha == 0xFF || !active() || !SharedConfig.chatBlurEnabled()) {
            return color;
        }
        return color & 0x00FFFFFF | Math.round(alpha * 0.68f) << 24;
    }

    /** The light on the edge, only where a panel has an edge. */
    public static int edgeTop(int color) {
        return Color.alpha(color) != 0 && active() ? 0x73FFFFFF : color;
    }

    public static int edgeBottom(int color) {
        return Color.alpha(color) != 0 && active() ? 0x30FFFFFF : color;
    }

    /** True once: the app starts with our theme, later the choice is the user's. */
    public static boolean applyOnFirstStart(SharedPreferences preferences, SharedPreferences themeConfig) {
        if (preferences.getBoolean(APPLIED, false)) {
            return false;
        }
        preferences.edit().putBoolean(APPLIED, true)
            .putString("theme", THEME).putString("nighttheme", THEME)
            .putInt("selectedAutoNightType", Theme.AUTO_NIGHT_TYPE_NONE).apply();
        themeConfig.edit().putString("lastDarkTheme", THEME).putString("lastDarkCustomTheme", THEME)
            .remove("lastDarkCustomThemeAccentId").apply();
        return true;
    }

    /** Glass is seen only over something, plain black would hide it. */
    public static Drawable wallpaper() {
        final BitmapDrawable drawable = new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), smoke());
        drawable.setFilterBitmap(true);
        return drawable;
    }

    private static synchronized Bitmap smoke() {
        if (smoke == null || smoke.isRecycled()) {
            final int[] pixels = new int[SMOKE_W * SMOKE_H];
            int seed = 0x2545F491;
            for (int y = 0, i = 0; y < SMOKE_H; y++) {
                final float v = y / (float) SMOKE_H;
                for (int x = 0; x < SMOKE_W; x++, i++) {
                    final float u = x / (float) SMOKE_W;
                    // the grain hides the steps between the greys
                    seed ^= seed << 13;
                    seed ^= seed >>> 17;
                    seed ^= seed << 5;
                    final float grain = (seed & 0xFF) / 255f - 0.5f;
                    final float light = 9 + 72 * puff(u - 0.84f, v - 0.11f, 0.60f, 0.24f)
                        + 40 * puff(u - 0.08f, v - 0.50f, 0.54f, 0.24f) + 72 * puff(u - 0.78f, v - 0.93f, 0.66f, 0.25f) + 2.4f * grain;
                    final int c = Math.max(0, Math.min(255, Math.round(light)));
                    pixels[i] = 0xFF000000 | c << 16 | c << 8 | c;
                }
            }
            smoke = Bitmap.createBitmap(pixels, SMOKE_W, SMOKE_H, Bitmap.Config.ARGB_8888);
        }
        return smoke;
    }

    private static float puff(float dx, float dy, float rx, float ry) {
        final float d = 1 - (dx * dx / (rx * rx) + dy * dy / (ry * ry));
        return d <= 0 ? 0 : d * d * (3 - 2 * d);
    }
}
