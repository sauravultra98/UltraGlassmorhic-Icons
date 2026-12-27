package com.sauravultra.ultraglassmorphic;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Liquid glass background: the part of the wallpaper (or a picked picture) behind a widget, blurred.
 * A widget cannot see what is behind it, so it is cut from a copy of the picture at the place the
 * widget sits on the screen, which the user lines up with two sliders.
 */
final class Liquid {

    static final String SRC = "adj_liquid_src", AMOUNT = "adj_liquid", POS_X = "adj_liquid_x", POS_Y = "adj_liquid_y";
    static final String[] SOURCES = {"Off", "My wallpaper", "My picture"};
    static final int DEF_AMOUNT = 60, DEF_X = 50, DEF_Y = 20;
    private static final int SIDE = 720;              // the stored copy is at most this wide

    private static String cachedPath;
    private static long cachedTime;
    private static Bitmap cached;

    private Liquid() {
    }

    static boolean canHave(int kind) {
        return Widgets.isCard(kind) || Widgets.isDuo(kind) || Widgets.isPlain(kind) || Widgets.isGlassClock(kind);
    }

    static int source(Context c, int kind) {
        return Math.max(0, Math.min(2, Weather.prefs(c).getInt(Widgets.key(SRC, kind), 0)));
    }

    static File file(Context c, int source) {
        return new File(c.getFilesDir(), source == 1 ? "liquid_wall.jpg" : "liquid_pic.jpg");
    }

    private static int get(Context c, String key, int kind, int def) {
        return Math.max(0, Math.min(100, Weather.prefs(c).getInt(Widgets.key(key, kind), def)));
    }

    /** The blurred picture for the whole widget area, small (draw it scaled up), or null when off. */
    static synchronized Bitmap layer(Context c, int kind, float wDp, float hDp) {
        if (!canHave(kind)) {
            return null;
        }
        int src = source(c, kind);
        if (src == 0) {
            return null;
        }
        Bitmap pic = load(file(c, src));
        if (pic == null) {
            return null;
        }
        DisplayMetrics m = c.getResources().getDisplayMetrics();
        float sw = Math.min(m.widthPixels, m.heightPixels), sh = Math.max(m.widthPixels, m.heightPixels);
        float ww = Math.min(sw, wDp * m.density), wh = Math.min(sh, hDp * m.density);
        float x = get(c, POS_X, kind, DEF_X) / 100f, y = get(c, POS_Y, kind, DEF_Y) / 100f;
        float left = (sw - ww) * x, top = (sh - wh) * y;
        // the picture covers the screen, centred, as a launcher shows it
        float s = Math.max(sw / pic.getWidth(), sh / pic.getHeight());
        float ox = (sw - pic.getWidth() * s) / 2f, oy = (sh - pic.getHeight() * s) / 2f;
        Rect from = new Rect(Math.round((left - ox) / s), Math.round((top - oy) / s),
                Math.round((left + ww - ox) / s), Math.round((top + wh - oy) / s));

        float amount = get(c, AMOUNT, kind, DEF_AMOUNT) / 100f;
        float k = 1 / 6f;                             // work small: blur is cheap there and smooth when scaled up
        int bw = Math.max(4, Math.round(ww * k)), bh = Math.max(4, Math.round(wh * k));
        Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawBitmap(pic, from, new Rect(0, 0, bw, bh), new Paint(Paint.FILTER_BITMAP_FLAG));
        int radius = Math.round((2 + 34 * amount) * m.density * k);
        if (radius > 0) {
            blur(b, radius);
        }
        return b;
    }

    /** Draws the liquid glass into box: the blurred picture, a light veil, a rainbow fringe on the edge. */
    static void paint(Canvas cv, Bitmap layer, RectF all, RectF box, float round, float frost, float unit, boolean dark) {
        Path clip = new Path();
        clip.addRoundRect(box, round, round, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        cv.drawBitmap(layer, null, all, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float f = Math.max(0f, Math.min(2f, frost));
        if (dark) {
            p.setColor(argb(0.42f * f, 0x0E0E10));
            cv.drawRect(box, p);
        } else {                                      // a soft milky layer, lighter at the top, a little shade at the bottom
            p.setShader(new LinearGradient(0, box.top, 0, box.bottom, new int[]{argb(0.22f * f, 0xFFFFFF), argb(0.08f * f, 0xFFFFFF), argb(0.10f * f, 0x000000)},
                    new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
            cv.drawRect(box, p);
        }
        cv.restore();
        // the rainbow fringe where light bends at the glass edge
        Paint e = new Paint(Paint.ANTI_ALIAS_FLAG);
        e.setStyle(Paint.Style.STROKE);
        e.setStrokeWidth(2.6f * unit);
        e.setMaskFilter(new BlurMaskFilter(1.4f * unit, BlurMaskFilter.Blur.NORMAL));
        e.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                new int[]{0x00FFFFFF, 0x00FFFFFF, 0x59FF7A7A, 0x59FFE070, 0x5970F0B0, 0x596A9CFF},
                new float[]{0, 0.55f, 0.72f, 0.82f, 0.91f, 1f}, Shader.TileMode.CLAMP));
        RectF in = new RectF(box);
        in.inset(2f * unit, 2f * unit);
        cv.drawRoundRect(in, Math.max(0, round - 2 * unit), Math.max(0, round - 2 * unit), e);
    }

    private static int argb(float a, int rgb) {
        return (Math.round(255 * Math.max(0f, Math.min(1f, a))) << 24) | (rgb & 0xFFFFFF);
    }

    private static Bitmap load(File f) {
        if (!f.exists()) {
            return null;
        }
        if (cached != null && f.getAbsolutePath().equals(cachedPath) && f.lastModified() == cachedTime) {
            return cached;
        }
        Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
        cached = b;
        cachedPath = f.getAbsolutePath();
        cachedTime = f.lastModified();
        return b;
    }

    /** Saves a copy of the home screen wallpaper. Needs storage access on newer Android; throws if not allowed. */
    static void copyWallpaper(Context c) throws Exception {
        Drawable d = WallpaperManager.getInstance(c).getDrawable();
        if (d == null) {
            throw new IllegalStateException("no wallpaper");
        }
        Bitmap b;
        if (d instanceof BitmapDrawable && ((BitmapDrawable) d).getBitmap() != null) {
            b = ((BitmapDrawable) d).getBitmap();
        } else {
            int w = Math.max(1, d.getIntrinsicWidth() > 0 ? d.getIntrinsicWidth() : 1080), h = Math.max(1, d.getIntrinsicHeight() > 0 ? d.getIntrinsicHeight() : 2400);
            b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            d.setBounds(0, 0, w, h);
            d.draw(cv);
        }
        save(c, b, file(c, 1));
        if (android.os.Build.VERSION.SDK_INT >= 24) {
            Weather.prefs(c).edit().putInt("liquid_wall_id", WallpaperManager.getInstance(c).getWallpaperId(WallpaperManager.FLAG_SYSTEM)).apply();
        }
    }

    /** Makes a new copy when the wallpaper was changed. Returns true when it did. */
    static boolean refreshIfChanged(Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT < 24) {
                return false;
            }
            int id = WallpaperManager.getInstance(c).getWallpaperId(WallpaperManager.FLAG_SYSTEM);
            if (id == Weather.prefs(c).getInt("liquid_wall_id", Integer.MIN_VALUE)) {
                return false;
            }
            copyWallpaper(c);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    static void save(Context c, Bitmap b, File to) throws Exception {
        float k = (float) SIDE / Math.min(b.getWidth(), b.getHeight());
        if (k < 1f) {
            b = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * k)), Math.max(1, Math.round(b.getHeight() * k)), true);
        }
        File tmp = new File(to.getParentFile(), to.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            b.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
        if (!tmp.renameTo(to)) {
            throw new IllegalStateException("could not save");
        }
    }

    /** Three box blurs, which look like a smooth blur. */
    private static void blur(Bitmap b, int r) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h], tmp = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        for (int pass = 0; pass < 3; pass++) {
            box(px, tmp, w, h, r, true);
            box(tmp, px, w, h, r, false);
        }
        b.setPixels(px, 0, w, 0, 0, w, h);
    }

    private static void box(int[] in, int[] out, int w, int h, int r, boolean rows) {
        int len = rows ? w : h, lines = rows ? h : w;
        for (int l = 0; l < lines; l++) {
            long a = 0, rr = 0, g = 0, bb = 0;
            for (int i = -r; i <= r; i++) {
                int c = in[idx(l, Math.max(0, Math.min(len - 1, i)), w, rows)];
                a += c >>> 24;
                rr += (c >> 16) & 255;
                g += (c >> 8) & 255;
                bb += c & 255;
            }
            int n = 2 * r + 1;
            for (int i = 0; i < len; i++) {
                out[idx(l, i, w, rows)] = (int) (a / n) << 24 | (int) (rr / n) << 16 | (int) (g / n) << 8 | (int) (bb / n);
                int add = in[idx(l, Math.min(len - 1, i + r + 1), w, rows)], sub = in[idx(l, Math.max(0, i - r), w, rows)];
                a += (add >>> 24) - (sub >>> 24);
                rr += ((add >> 16) & 255) - ((sub >> 16) & 255);
                g += ((add >> 8) & 255) - ((sub >> 8) & 255);
                bb += (add & 255) - (sub & 255);
            }
        }
    }

    private static int idx(int line, int i, int w, boolean rows) {
        return rows ? line * w + i : i * w + line;
    }
}
