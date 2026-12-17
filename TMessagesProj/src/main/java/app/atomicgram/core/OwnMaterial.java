package app.atomicgram.core;

import android.R.color;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Build;
import android.util.SparseIntArray;
import android.view.View;

import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeColors;
import org.telegram.ui.Cells.HeaderCell;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;

/**
 * Material 3 as in the plain Android 16: colours of the wallpaper, cards with gaps, messages without tails,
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
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(ApplicationLoader.applicationContext.getAssets().open("material.tokens")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("@")) {
                    if (line.startsWith(dark ? "@dark " : "@light ")) {
                        for (String role : line.substring(line.indexOf(' ') + 1).split(" ")) {
                            final int eq = role.indexOf('=');
                            roles.put(role.substring(0, eq), (int) Long.parseLong(role.substring(eq + 1), 16));
                        }
                        if (Build.VERSION.SDK_INT >= 31) {
                            fromWallpaper(roles, dark);
                        }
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

    @RequiresApi(31)
    private static void fromWallpaper(HashMap<String, Integer> roles, boolean dark) {
        final Resources r = ApplicationLoader.applicationContext.getResources();
        final int n900 = r.getColor(color.system_neutral1_900, null), n800 = r.getColor(color.system_neutral1_800, null);
        final int n50 = r.getColor(color.system_neutral1_50, null), n100 = r.getColor(color.system_neutral1_100, null);
        final int a600 = r.getColor(color.system_accent1_600, null), a700 = r.getColor(color.system_accent1_700, null);
        final int b600 = r.getColor(color.system_accent2_600, null), b700 = r.getColor(color.system_accent2_700, null);
        final int c600 = r.getColor(color.system_accent3_600, null), c700 = r.getColor(color.system_accent3_700, null);
        if (dark) {
            roles.put("bg", ColorUtils.blendARGB(n900, 0xFF000000, 0.35f));
            roles.put("s1", ColorUtils.blendARGB(n900, n800, 0.25f));
            roles.put("s2", ColorUtils.blendARGB(n900, n800, 0.65f));
            roles.put("s3", ColorUtils.blendARGB(n800, r.getColor(color.system_neutral1_700, null), 0.25f));
            roles.put("on", n100);
            roles.put("on2", r.getColor(color.system_neutral2_200, null));
            roles.put("mu", ColorUtils.blendARGB(r.getColor(color.system_neutral2_400, null), r.getColor(color.system_neutral2_300, null), 0.3f));
            roles.put("p", r.getColor(color.system_accent1_200, null));
            roles.put("op", r.getColor(color.system_accent1_800, null));
            roles.put("pc", a700);
            roles.put("opc", r.getColor(color.system_accent1_100, null));
            roles.put("pf", ColorUtils.blendARGB(a600, a700, 0.4f));
            roles.put("sf", ColorUtils.blendARGB(b600, b700, 0.4f));
            roles.put("tf", ColorUtils.blendARGB(c600, c700, 0.4f));
            roles.put("tc", c700);
            roles.put("otc", r.getColor(color.system_accent3_100, null));
        } else {
            roles.put("bg", ColorUtils.blendARGB(n50, n100, 0.2f));
            roles.put("s1", r.getColor(color.system_neutral1_10, null));
            roles.put("s2", ColorUtils.blendARGB(r.getColor(color.system_neutral1_10, null), n50, 0.5f));
            roles.put("s3", r.getColor(color.system_neutral2_100, null));
            roles.put("on", n900);
            roles.put("on2", r.getColor(color.system_neutral2_700, null));
            roles.put("mu", r.getColor(color.system_neutral2_600, null));
            roles.put("p", a600);
            roles.put("op", 0xFFFFFFFF);
            roles.put("pc", r.getColor(color.system_accent1_100, null));
            roles.put("opc", r.getColor(color.system_accent1_900, null));
            roles.put("pf", a600);
            roles.put("sf", b600);
            roles.put("tf", c600);
            roles.put("tc", r.getColor(color.system_accent3_100, null));
            roles.put("otc", r.getColor(color.system_accent3_900, null));
        }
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
