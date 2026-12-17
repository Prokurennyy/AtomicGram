package app.atomicgram.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import android.os.Build;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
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
        if (OwnMaterial.active()) {
            return OwnMaterial.panel(color);
        }
        final int alpha = Color.alpha(color);
        if (alpha < 0x99 || alpha == 0xFF || !active() || !SharedConfig.chatBlurEnabled()) {
            return color;
        }
        return color & 0x00FFFFFF | Math.round(alpha * 0.68f) << 24;
    }

    /** The light on the edge, only where a panel has an edge. */
    public static int edgeTop(int color) {
        return OwnMaterial.active() ? 0 : Color.alpha(color) != 0 && active() ? 0x73FFFFFF : color;
    }

    public static int edgeBottom(int color) {
        return OwnMaterial.active() ? 0 : Color.alpha(color) != 0 && active() ? 0x30FFFFFF : color;
    }

    /** Circles with a white sign on them: the white of our buttons would hide it. */
    public static int circle(int color) {
        return OwnMaterial.active() ? Theme.getColor(Theme.key_chat_messagePanelSend) : active() ? 0xFF4A4A4A : color;
    }

    /** The bar of an update at the bottom: a dark panel, a white one is too loud next to the glass. */
    public static int updateBar() {
        return active() ? 0xFF1C1C1C : Theme.getColor(Theme.key_featuredStickers_addButton);
    }

    public static int updateSign() {
        return active() ? 0xFFF2F2F2 : Theme.getColor(Theme.key_featuredStickers_buttonText);
    }

    /** Coloured plates of the settings, the sign on them is white. */
    public static int icon(int color, boolean top) {
        if (OwnMaterial.active()) { // one tone, one of the three accents
            final int[] keys = {Theme.key_chat_messagePanelSend, Theme.key_avatar_backgroundBlue, Theme.key_avatar_backgroundViolet};
            return Theme.getColor(keys[((color >> 18) & 0x3F) % 3]);
        }
        return active() ? top ? 0xFF3E3E3E : 0xFF272727 : color;
    }

    public static final int IN = 0, OUT = 1, CARD = 2;

    private static final float[] FILL_STOPS = {0f, 0.45f, 1f};
    private static final int[][] FILL = {
        {0x17FFFFFF, 0x06FFFFFF, 0x0DFFFFFF}, // their messages
        {0x3BFFFFFF, 0x1FFFFFFF, 0x29FFFFFF}, // ours, a little lighter
        {0x1CFFFFFF, 0x09FFFFFF, 0x0FFFFFFF}, // cards and buttons
    };
    private static final Paint[] fillPaints = new Paint[FILL.length];
    private static Shader[] fillShaders;
    private static Shader rimShader;
    private static Paint glowPaint;
    private static final int GLOW_STEPS = 6, GLOW_ALPHA = 3;
    private static final Matrix matrix = new Matrix();
    private static final Path cardPath = new Path();
    private static final float[] cardRadii = new float[8];

    private static void prepare() {
        if (fillShaders != null) {
            return;
        }
        fillShaders = new Shader[FILL.length];
        for (int i = 0; i < FILL.length; i++) {
            fillShaders[i] = new LinearGradient(0, 0, 0, 1, FILL[i], FILL_STOPS, Shader.TileMode.CLAMP);
            fillPaints[i] = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            fillPaints[i].setShader(fillShaders[i]);
        }
        rimShader = new LinearGradient(0, 0, 0, 1, new int[] {0x8CFFFFFF, 0x1FFFFFFF, 0x17FFFFFF, 0x46FFFFFF},
            new float[] {0f, 0.38f, 0.62f, 1f}, Shader.TileMode.CLAMP);
        rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(AndroidUtilities.dpf2(2f)); // the outer half is clipped
        rimPaint.setShader(rimShader);
        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setStyle(Paint.Style.STROKE);
    }

    private static void fit(Shader shader, Paint paint, float top, float height) {
        matrix.setScale(1, Math.max(1, height));
        matrix.postTranslate(0, top);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);
    }

    /** Light in the glass: a gradient from above, a soft glow along the edge and a thin bright line on it. */
    public static void shine(Canvas canvas, Path path, float top, float bottom, float alpha, int kind) {
        if (alpha <= 0 || bottom <= top) {
            return;
        }
        prepare();
        final int a = Math.round(255 * Math.min(1, alpha));
        // on a long post the light stays at its top, where it is seen
        fit(fillShaders[kind], fillPaints[kind], top, Math.min(bottom - top, AndroidUtilities.dp(240)));
        fillPaints[kind].setAlpha(a);
        canvas.drawPath(path, fillPaints[kind]);

        canvas.save();
        canvas.clipPath(path);
        glowPaint.setColor(0xFFFFFFFF);
        glowPaint.setAlpha(GLOW_ALPHA * a / 255);
        for (int i = GLOW_STEPS; i > 0; i--) { // many faint lines: two strong ones looked like frames
            glowPaint.setStrokeWidth(AndroidUtilities.dpf2(2.5f * i));
            canvas.drawPath(path, glowPaint);
        }
        fit(rimShader, rimPaint, top, bottom - top);
        rimPaint.setAlpha(a);
        canvas.drawPath(path, rimPaint);
        canvas.restore();
    }

    /** Cards of the settings and of the profile, its buttons. */
    public static void card(Canvas canvas, RectF rect, float topRadius, float bottomRadius, float alpha) {
        cardRadii[0] = cardRadii[1] = cardRadii[2] = cardRadii[3] = topRadius;
        cardRadii[4] = cardRadii[5] = cardRadii[6] = cardRadii[7] = bottomRadius;
        cardPath.rewind();
        cardPath.addRoundRect(rect, cardRadii, Path.Direction.CW);
        shine(canvas, cardPath, rect.top, rect.bottom, alpha, CARD);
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

    private static final Paint screenPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

    /** The whole screen of a profile: its header, its rows and its media are over one picture, without seams. */
    public static void drawScreen(Canvas canvas, View screen, float alpha) {
        if (alpha <= 0 || screen == null || screen.getWidth() <= 0 || !active()) {
            return;
        }
        screenPaint.setAlpha(Math.round(255 * Math.min(1, alpha)));
        smokeRect.set(0, 0, screen.getWidth(), screen.getHeight());
        canvas.drawBitmap(smoke(), null, smokeRect, screenPaint);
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

    /** Our theme by day and by night. */
    public static Theme.ThemeInfo turnOn() {
        final Theme.ThemeInfo theme = Theme.getTheme(THEME);
        if (theme != null) {
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_NONE;
            Theme.saveAutoNightThemeConfig();
            Theme.setCurrentNightTheme(theme);
            remember(null, theme);
        }
        return theme;
    }

    /** So that the choice outlives the app, also for the buttons "day" and "night" of Telegram. */
    private static void remember(Theme.ThemeInfo day, Theme.ThemeInfo night) {
        MessagesController.getGlobalMainSettings().edit().putString("nighttheme", night.getKey()).apply();
        final SharedPreferences.Editor config = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Context.MODE_PRIVATE).edit();
        config.putString("lastDarkTheme", night.getKey()).putString("lastDarkCustomTheme", night.getKey()).remove("lastDarkCustomThemeAccentId");
        if (day != null) {
            config.putString("lastDayTheme", day.getKey());
        }
        config.apply();
    }

    /** Telegram as it comes. */
    public static Theme.ThemeInfo turnOff() {
        return follow(Theme.getTheme("Blue"), Theme.getTheme("Dark Blue"));
    }

    /** Light or dark with the system, the returned one has to be applied now. */
    static Theme.ThemeInfo follow(Theme.ThemeInfo day, Theme.ThemeInfo night) {
        final int mode = ApplicationLoader.applicationContext.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        Theme.setCurrentDayTheme(day);
        Theme.setCurrentNightTheme(night);
        remember(day, night);
        Theme.selectedAutoNightType = Build.VERSION.SDK_INT >= 29 ? Theme.AUTO_NIGHT_TYPE_SYSTEM : Theme.AUTO_NIGHT_TYPE_NONE;
        Theme.saveAutoNightThemeConfig();
        return mode == Configuration.UI_MODE_NIGHT_YES ? night : day;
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
                    final float light = 9 + 54 * puff(u - 0.84f, v - 0.11f, 0.60f, 0.24f)
                        + 32 * puff(u - 0.08f, v - 0.50f, 0.54f, 0.24f) + 54 * puff(u - 0.78f, v - 0.93f, 0.66f, 0.25f) + 2.4f * grain;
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
