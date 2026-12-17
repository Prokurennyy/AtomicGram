package app.atomicgram.core;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import android.view.View;

import org.telegram.messenger.AndroidUtilities;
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
    private static Bitmap listSmoke;
    private static final Rect smokeRect = new Rect();
    private static final Paint smokePaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private static Paint rimPaint;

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

    /** Circles with a white sign on them: the white of our buttons would hide it. */
    public static int circle(int color) {
        return active() ? 0xFF4A4A4A : color;
    }

    /** Coloured plates of the settings, the sign on them is white. */
    public static int icon(int color, boolean top) {
        return active() ? top ? 0xFF3E3E3E : 0xFF272727 : color;
    }

    /** The edge of a message. */
    public static Paint rim(int alpha) {
        if (rimPaint == null) {
            rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setStrokeWidth(AndroidUtilities.dpf2(0.6f));
        }
        rimPaint.setColor(Math.round(0x30 * alpha / 255f) << 24 | 0xFFFFFF);
        return rimPaint;
    }

    /** Behind the list of chats: only light over its own colour, nothing at the top where the header is plain. */
    public static void drawSmoke(Canvas canvas, View list) {
        if (!active() || list.getWidth() <= 0) {
            return;
        }
        if (listSmoke == null) {
            final int w = 135, h = 300;
            final int[] pixels = new int[w * h];
            for (int y = 0, i = 0; y < h; y++) {
                for (int x = 0; x < w; x++, i++) {
                    final float u = x / (float) w, v = y / (float) h;
                    pixels[i] = Math.round(34 * puff(u - 0.06f, v - 0.50f, 0.62f, 0.26f) + 62 * puff(u - 0.80f, v - 0.94f, 0.80f, 0.30f)) << 24 | 0xFFFFFF;
                }
            }
            final Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            bitmap.setPremultiplied(true);
            bitmap.setPixels(pixels, 0, w, 0, 0, w, h);
            listSmoke = bitmap;
        }
        smokeRect.set(0, 0, list.getWidth(), list.getHeight());
        canvas.drawBitmap(listSmoke, null, smokeRect, smokePaint);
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
