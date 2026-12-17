package app.atomicgram.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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
 * here are its colours, the waves behind it and the first start.
 * As in iOS only what floats is glass: panels, buttons, menus. Messages, lists and cards are flat.
 * The palette is assets/atomicgram.attheme, made by tools/own/theme.py.
 */
public final class OwnGlass {

    /** The name of the theme, also the key it is stored with. */
    public static final String THEME = "AtomicGram";
    public static final String ASSET = "atomicgram.attheme";

    private static final String APPLIED = "own_glass_applied";

    private static final int WAVES_W = 600, WAVES_H = 1260;
    private static Bitmap waves;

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
        // over black there is nothing to bend: the body of the glass has to be seen itself
        final int body = Math.max(Color.red(color), Math.max(Color.green(color), Color.blue(color))) < 0x2C ? 0x2C2C2E : color & 0x00FFFFFF;
        return body | Math.round(alpha * 0.68f) << 24;
    }

    /** The light on the edge, only where a panel has an edge. */
    public static int edgeTop(int color) {
        return OwnMaterial.active() ? 0 : Color.alpha(color) != 0 && active() ? 0x99FFFFFF : color;
    }

    public static int edgeBottom(int color) {
        return OwnMaterial.active() ? 0 : Color.alpha(color) != 0 && active() ? 0x66FFFFFF : color;
    }

    /** The chosen tab: the glass is light, so it is darker than the bar. */
    public static int chosenTab(int color, float alpha) {
        return active() ? Math.round(0x57 * Math.max(0, Math.min(1, alpha))) << 24 : color;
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
        return active() ? 0xFF3A3A3C : color;
    }

    private static final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path cardPath = new Path();
    private static final float[] cardRadii = new float[8];

    private static final int CARD = 0xFF1C1C1E;

    /** Buttons of a profile: light over whatever is under them, also over the colour a person has chosen. */
    public static void button(Canvas canvas, RectF rect, float radius, float alpha) {
        cardPaint.setColor(Color.argb(Math.round(0x20 * Math.max(0, Math.min(1, alpha))), 255, 255, 255));
        canvas.drawRoundRect(rect, radius, radius, cardPaint);
    }

    /** Cards of the settings and of the profile, its buttons: flat, glass is only what floats over the content. */
    public static void card(Canvas canvas, RectF rect, float topRadius, float bottomRadius, float alpha) {
        cardRadii[0] = cardRadii[1] = cardRadii[2] = cardRadii[3] = topRadius;
        cardRadii[4] = cardRadii[5] = cardRadii[6] = cardRadii[7] = bottomRadius;
        cardPath.rewind();
        cardPath.addRoundRect(rect, cardRadii, Path.Direction.CW);
        cardPaint.setColor(CARD);
        cardPaint.setAlpha(Math.round(255 * Math.max(0, Math.min(1, alpha))));
        canvas.drawPath(cardPath, cardPaint);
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
        final BitmapDrawable drawable = new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), waves());
        drawable.setFilterBitmap(true);
        return drawable;
    }

    private static synchronized Bitmap waves() {
        if (waves == null || waves.isRecycled()) {
            final Bitmap bitmap = Bitmap.createBitmap(WAVES_W, WAVES_H, Bitmap.Config.ARGB_8888);
            final Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(0xFF0C0C0D);
            canvas.scale(WAVES_W / 400f, WAVES_H / 840f);
            wave(canvas, 70, 60, 150, -40, 60, 50, 250, 160, true, 0.70f);
            wave(canvas, 250, 64, 340, 160, 250, 240, 420, 330, false, 0.50f);
            wave(canvas, 440, 50, 530, 350, 440, 420, 600, 510, true, 0.38f);
            wave(canvas, 660, 90, 750, 570, 660, 660, 860, 770, false, 0.75f);
            waves = bitmap;
        }
        return waves;
    }

    /** A band with a hard edge and a soft light across it: from y on the left over (c1, c2) to end, back under it. */
    private static void wave(Canvas canvas, float y, float width, float c1, float c2, float end, float c3, float c4, float back, boolean fromRight, float alpha) {
        final Path path = new Path();
        path.moveTo(-20, y);
        path.cubicTo(120, c1, 260, c2, 420, end);
        path.rLineTo(0, width);
        path.cubicTo(260, c3, 130, c4, -20, back);
        path.close();
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        final int[] colors = fromRight ? new int[] {0xFF0D0D0E, 0xFFB9B9BF, 0xFF404044, 0xFF0B0B0C} : new int[] {0xFF0D0D0E, 0xFF8F8F95, 0xFF3A3A3D, 0xFF0B0B0C};
        final float[] stops = fromRight ? new float[] {0, 0.35f, 0.55f, 1} : new float[] {0, 0.45f, 0.62f, 1};
        paint.setShader(new LinearGradient(fromRight ? 420 : -20, y, fromRight ? -20 : 420, y + 60, colors, stops, Shader.TileMode.CLAMP));
        paint.setAlpha(Math.round(255 * alpha));
        canvas.drawPath(path, paint);
    }
}
