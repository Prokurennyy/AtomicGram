package app.atomicgram.core;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.util.SparseIntArray;
import android.view.View;

import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;
import org.telegram.ui.Cells.HeaderCell;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;

/**
 * Material 3 as in the plain Android 16: one colour for everything, cards with gaps, messages without tails,
 * avatars of different shapes. Which colour goes where is in assets/material.tokens, made by tools/own/material.py.
 */
public final class OwnMaterial {

    public static final String LIGHT = "Material 3";
    public static final String DARK = "Material 3 Dark";
    /** Instead of the name of a file in assets, see Theme.getThemeFileValues. */
    private static final String SCHEME = "material:";
    public static final String LIGHT_ASSET = SCHEME + "light", DARK_ASSET = SCHEME + "dark";

    private OwnMaterial() {}

    public static boolean active() {
        final Theme.ThemeInfo theme = Theme.getActiveTheme();
        return theme != null && (LIGHT.equals(theme.name) || DARK.equals(theme.name));
    }

    public static boolean isOurs(String asset) {
        return asset != null && asset.startsWith(SCHEME);
    }

    public static SparseIntArray colors(String asset) {
        final boolean dark = DARK_ASSET.equals(asset);
        final SparseIntArray result = new SparseIntArray();
        final HashMap<String, Integer> roles = new HashMap<>();
        final int chosen = chosen();
        final float[] seed = chosen == WALLPAPER ? wallpaper() : new float[] {HUES[chosen], chosen == WHITE ? 0 : CHROMA};
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(ApplicationLoader.applicationContext.getAssets().open("material.tokens")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("@")) {
                    if (line.startsWith(dark ? "@dark " : "@light ")) {
                        for (String role : line.substring(line.indexOf(' ') + 1).split(" ")) {
                            final int eq = role.indexOf('=');
                            final String[] v = role.substring(eq + 1).split(","); // lightness, share of the chroma, turn of the hue
                            roles.put(role.substring(0, eq), oklch(Float.parseFloat(v[0]), Float.parseFloat(v[1]) * seed[1], Float.parseFloat(v[2]) + seed[0]));
                        }
                        roles.put("err", dark ? 0xFFFFB4AB : 0xFFBA1A1A);
                    }
                    continue;
                }
                final int eq = line.indexOf('=');
                final int key = eq > 0 ? ThemeColors.stringKeyToInt(line.substring(0, eq)) : -1;
                if (key >= 0) {
                    result.put(key, color(roles, line.substring(eq + 1)));
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        result.put(Theme.key_wallpaperFileOffset, -1);
        return result;
    }

    private static int color(HashMap<String, Integer> roles, String token) {
        if (token.startsWith("#")) {
            return (int) Long.parseLong(token.substring(1), 16);
        }
        final int colon = token.indexOf(':');
        final Integer base = roles.get(colon < 0 ? token : token.substring(0, colon));
        if (base == null) {
            return 0xFFFF00FF;
        }
        return colon < 0 ? base : ColorUtils.setAlphaComponent(base, Integer.parseInt(token.substring(colon + 1), 16));
    }

    /** Black and white, from the wallpaper, then the hues to choose from. */
    public static final int WHITE = 0, WALLPAPER = 1;
    public static final float[] HUES = {0, 0, 265, 145, 75, 355, 305};
    private static final float CHROMA = 0.1f;
    private static final String COLOR = "own_material_color";

    public static int chosen() {
        final int color = MessagesController.getGlobalMainSettings().getInt(COLOR, WHITE);
        return color < 0 || color >= HUES.length ? WHITE : color;
    }

    public static void choose(int color) {
        MessagesController.getGlobalMainSettings().edit().putInt(COLOR, color).apply();
    }

    /** Hue and chroma of the main colour of the picture on the home screen, a grey picture gives a grey look. */
    private static float[] wallpaper() {
        try {
            if (Build.VERSION.SDK_INT >= 27) {
                final WallpaperColors colors = WallpaperManager.getInstance(ApplicationLoader.applicationContext).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                if (colors != null) {
                    final int c = colors.getPrimaryColor().toArgb();
                    final double r = linear(c >> 16 & 0xFF), g = linear(c >> 8 & 0xFF), b = linear(c & 0xFF);
                    final double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
                    final double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
                    final double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
                    final double x = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s;
                    final double y = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s;
                    final double chroma = Math.hypot(x, y);
                    // a dark picture has little chroma even when its colour is plain to see
                    return new float[] {(float) Math.toDegrees(Math.atan2(y, x)), chroma < 0.012 ? 0 : (float) Math.min(CHROMA, 0.04 + chroma)};
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return new float[] {0, 0};
    }

    private static double linear(int channel) {
        final double v = channel / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static int oklch(double lightness, double chroma, double hue) {
        final double a = chroma * Math.cos(Math.toRadians(hue)), b = chroma * Math.sin(Math.toRadians(hue));
        final double l = Math.pow(lightness + 0.3963377774 * a + 0.2158037573 * b, 3);
        final double m = Math.pow(lightness - 0.1055613458 * a - 0.0638541728 * b, 3);
        final double s = Math.pow(lightness - 0.0894841775 * a - 1.291485548 * b, 3);
        return 0xFF000000 | channel(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s) << 16
            | channel(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s) << 8
            | channel(-0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s);
    }

    private static int channel(double v) {
        return (int) Math.max(0, Math.min(255, Math.round(255 * (v <= 0.0031308 ? 12.92 * v : 1.055 * Math.pow(v, 1 / 2.4) - 0.055))));
    }

    /** Panels are plain surfaces here, not glass. */
    public static int panel(int color) {
        return color >>> 24 < 0x99 ? color : color | 0xFF000000;
    }

    private static final Paint gapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static Path corner; // the background in the top left corner of a row

    private static void corners(Canvas canvas, float left, float right, float y, boolean above) {
        for (int side = 0; side < 2; side++) {
            canvas.save();
            canvas.translate(side == 0 ? left : right, y);
            canvas.scale(side == 0 ? 1 : -1, above ? -1 : 1);
            canvas.drawPath(corner, gapPaint);
            canvas.restore();
        }
    }

    /** Rows of a card are apart from each other, as in the settings of Android 16. */
    public static void gaps(Canvas canvas, RecyclerView list, Utilities.CallbackReturn<View, Boolean> isRow) {
        if (!active()) {
            return;
        }
        gapPaint.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        final float half = AndroidUtilities.dpf2(1f);
        if (corner == null) {
            final float radius = AndroidUtilities.dpf2(4f);
            corner = new Path();
            corner.moveTo(0, 0);
            corner.lineTo(radius, 0);
            corner.arcTo(new android.graphics.RectF(0, 0, radius * 2, radius * 2), 270, -90);
            corner.close();
        }
        for (int i = 0; i < list.getChildCount(); i++) {
            final View row = list.getChildAt(i);
            if (row.getVisibility() != View.VISIBLE || row instanceof HeaderCell || !isRow.run(row)) { // a header is one with its first row
                continue;
            }
            final float bottom = row.getY() + row.getHeight();
            for (int j = 0; j < list.getChildCount(); j++) {
                final View next = list.getChildAt(j);
                if (next != row && next.getVisibility() == View.VISIBLE && Math.abs(next.getY() - bottom) <= 1 && isRow.run(next)) {
                    canvas.drawRect(row.getLeft(), bottom - half, row.getRight(), bottom + half, gapPaint);
                    corners(canvas, row.getLeft(), row.getRight(), bottom - half, true);
                    corners(canvas, row.getLeft(), row.getRight(), bottom + half, false);
                    break;
                }
            }
        }
    }

    private static final int[][] SHAPES = {{0, 0}, {4, 11}, {0, 0}, {8, 5}, {6, 7}, {0, 0}, {9, 4}}; // petals, depth in %
    private static final Path[] shapePaths = new Path[SHAPES.length];
    private static final Path shape = new Path();
    private static final android.graphics.Matrix shapeMatrix = new android.graphics.Matrix();

    /** Draws an avatar without a photo, false leaves it round. */
    public static boolean avatar(Canvas canvas, float size, int index, Paint paint) {
        if (index < 0 || !active()) {
            return false;
        }
        final int kind = index % SHAPES.length;
        if (SHAPES[kind][0] == 0) {
            return false;
        }
        if (shapePaths[kind] == null) {
            final Path path = new Path();
            final float depth = SHAPES[kind][1] / 200f;
            for (int i = 0; i <= 120; i++) {
                final double a = i / 60.0 * Math.PI;
                final double r = 0.5 * (1 - depth + depth * Math.cos(SHAPES[kind][0] * a));
                final float x = (float) (0.5 + r * Math.cos(a)), y = (float) (0.5 + r * Math.sin(a));
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.close();
            shapePaths[kind] = path;
        }
        shapeMatrix.setScale(size, size);
        shapePaths[kind].transform(shapeMatrix, shape);
        canvas.drawPath(shape, paint);
        return true;
    }

    /** Both our themes follow the system. */
    public static Theme.ThemeInfo turnOn() {
        return OwnGlass.follow(Theme.getTheme(LIGHT), Theme.getTheme(DARK));
    }
}
