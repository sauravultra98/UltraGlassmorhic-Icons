package com.sauravultra.ultraglassmorphic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.List;

/** Draws the layered frosted glass panel that sits behind every widget, at the widget's exact size. */
final class WidgetArt {

    static final String[] LOOKS = {"Frost", "Dark Frost", "Aurora", "Sunset"};

    // glass top, glass bottom, first orb (2 colours), second orb (2 colours), main text, second text
    private static final int[][] C = {
            {0xD9FFFFFF, 0xA8F1F4FF, 0xFF4FA8FF, 0xFF5B3BFF, 0xFFFFB84A, 0xFFFF5A7A, 0xFF14172B, 0xFF454D6B},
            {0xB31A1E30, 0xCC0C0E19, 0xFF7A8CFF, 0xFF2A2BE8, 0xFFFF7A4A, 0xFFE0206A, 0xFFFFFFFF, 0xFFC9CFE6},
            {0x8C1B2A6B, 0xA6123A5A, 0xFF4FF0C0, 0xFF0A9FE8, 0xFFB06AFF, 0xFF5A2BFF, 0xFFFFFFFF, 0xFFDCE8FF},
            {0x99A02A5A, 0xA6702048, 0xFFFFD04A, 0xFFFF6A1A, 0xFFFF6AB0, 0xFFC02AE0, 0xFFFFFFFF, 0xFFFFE3E6},
    };

    private WidgetArt() {
    }

    static int textMain(int look) {
        return C[look][6];
    }

    static int textSoft(int look) {
        return C[look][7];
    }

    /** Something lying under a sheet of glass: drawn sharp around the glass and blurred through it. */
    private static final class Shape {
        final RectF box;
        final float round;
        final Paint paint;

        Shape(RectF box, float round, Paint paint) {
            this.box = box;
            this.round = round;
            this.paint = paint;
        }
    }

    static Bitmap panel(Context c, int wDp, int hDp, int look, int kind) {
        float d = Math.min(2.5f, c.getResources().getDisplayMetrics().density);
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        int[] p = C[look].clone();
        List<Shape> under = new ArrayList<>();
        if (kind == Widgets.RED_CLOCK || kind == Widgets.RED_DIAL) {
            p[2] = 0xFFFF4A55;
            p[3] = 0xFFE0001B;
            p[4] = 0xFFFF6A5A;
            p[5] = 0xFFC8001E;
            if (look == 3) {                         // red needs a darker glass than the pink one
                p[0] = 0xB32E0F20;
                p[1] = 0xCC1C0914;
            }
        }
        if (kind == Widgets.RED_DIAL) {
            dial(cv, under, w, h, p, d);
            return b;
        }
        if (kind == Widgets.RED_CLOCK) {
            float r = Math.min(h * 0.24f, 40 * d);
            orb(cv, under, w - r - 2 * d, h - r - 14 * d, r, p[2], p[3]);
            orb(cv, under, 40 * d, 20 * d, 17 * d, p[4], p[5]);
            glass(cv, under, new RectF(46 * d, 10 * d, w - 12 * d, h - 28 * d), 26 * d, thin(p[0]), thin(p[1]), d);
            glass(cv, under, new RectF(8 * d, 26 * d, w - 32 * d, h - 8 * d), 28 * d, p[0], p[1], d);
            return b;
        }
        if (kind == Widgets.SEARCH_STACK) {
            float r = h * 0.26f;
            orb(cv, under, w - r - 2 * d, h - r - 5 * d, r, p[2], p[3]);
            orb(cv, under, 62 * d, 14 * d, 12 * d, p[4], p[5]);
            glass(cv, under, new RectF(34 * d, 5 * d, w - 10 * d, h - 20 * d), 40 * d, thin(p[0]), thin(p[1]), d);
            glass(cv, under, new RectF(8 * d, 15 * d, w - 28 * d, h - 6 * d), 40 * d, p[0], p[1], d);
            return b;
        }

        boolean slim = hDp < 90;
        RectF pane = new RectF(8 * d, (slim ? 9 : 14) * d, w - (slim ? 8 : 14) * d, h - 9 * d);
        float r1 = slim ? pane.height() * 0.44f : Math.min(h * 0.27f, 44 * d), r2 = r1 * 0.66f;
        orb(cv, under, w - r1 - 2 * d, r1 + 2 * d, r1, p[2], p[3]);
        orb(cv, under, pane.left + (slim ? 70 : 34) * d, h - r2 - 2 * d, r2, p[4], p[5]);
        if (kind == Widgets.SEARCH_PLUS) {
            glass(cv, under, pane, 28 * d, thin(p[0]), thin(p[1]), d);
            glass(cv, under, new RectF(20 * d, 26 * d, w - 26 * d, 76 * d), 40 * d, p[0], p[1], d);
        } else {
            glass(cv, under, pane, 28 * d, p[0], p[1], d);
        }
        return b;
    }

    /** Two glass discs with hour marks; the mark at 12 is red. */
    private static void dial(Canvas cv, List<Shape> under, int w, int h, int[] p, float d) {
        float cx = w / 2f, cy = h / 2f, r = Math.min(Math.min(w, h) / 2f - 8 * d, 138 * d), s = r * 0.34f;
        orb(cv, under, cx + r * 0.72f, cy - r * 0.70f, s, p[2], p[3]);
        orb(cv, under, cx - r * 0.78f, cy + r * 0.66f, s * 0.7f, p[4], p[5]);
        glass(cv, under, new RectF(cx - r, cy - r, cx + r, cy + r), r, thin(p[0]), thin(p[1]), d);
        float in = r * 0.80f;
        glass(cv, under, new RectF(cx - in, cy - in, cx + in, cy + in), in, p[0], p[1], d);
        Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
        tick.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 12; i++) {
            boolean main = i % 3 == 0;
            tick.setStrokeWidth(r * (i == 0 ? 0.055f : main ? 0.035f : 0.02f));
            tick.setColor(i == 0 ? 0xFFFA1A2B : main ? p[6] : p[7]);
            cv.save();
            cv.rotate(i * 30, cx, cy);
            cv.drawLine(cx, cy - in * 0.90f, cx, cy - in * (main ? 0.76f : 0.82f), tick);
            cv.restore();
        }
    }

    /** The same glass with less body, for a sheet that lies behind another one. */
    private static int thin(int color) {
        return (Math.round((color >>> 24) * 0.55f) << 24) | (color & 0xFFFFFF);
    }

    private static void orb(Canvas cv, List<Shape> under, float x, float y, float r, int a, int b) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(x - r * .7f, y - r * .7f, x + r * .7f, y + r * .7f, a, b, Shader.TileMode.CLAMP));
        Shape s = new Shape(new RectF(x - r, y - r, x + r, y + r), r, p);
        cv.drawRoundRect(s.box, r, r, p);
        under.add(s);
    }

    private static void glass(Canvas cv, List<Shape> under, RectF pane, float maxRound, int top, int bottom, float d) {
        float round = Math.min(maxRound, pane.height() / 2f);
        // soft shadow around the glass, then clear its area
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setColor(0x4D0A0F2A);
        sh.setMaskFilter(new BlurMaskFilter(7 * d, BlurMaskFilter.Blur.NORMAL));
        RectF low = new RectF(pane);
        low.offset(0, 2 * d);
        cv.drawRoundRect(low, round, round, sh);
        Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        cv.drawRoundRect(pane, round, round, clear);

        // everything below, blurred, seen through the glass
        Path clip = new Path();
        clip.addRoundRect(pane, round, round, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        for (Shape s : under) {
            Paint soft = new Paint(s.paint);
            soft.setMaskFilter(new BlurMaskFilter(Math.max(1, 13 * d), BlurMaskFilter.Blur.NORMAL));
            cv.drawRoundRect(s.box, s.round, s.round, soft);
        }
        cv.restore();

        Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
        body.setShader(new LinearGradient(pane.left, pane.top, pane.right, pane.bottom, top, bottom, Shader.TileMode.CLAMP));
        cv.drawRoundRect(pane, round, round, body);

        // light along the top half and a bright thin rim
        Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        sheen.setShader(new LinearGradient(0, pane.top, 0, pane.centerY(), 0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawRoundRect(pane, round, round, sheen);
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(1.3f * d);
        rim.setShader(new LinearGradient(pane.left, pane.top, pane.right, pane.bottom,
                new int[]{0xF2FFFFFF, 0x40FFFFFF, 0xA6FFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        float in = 0.65f * d;
        cv.drawRoundRect(new RectF(pane.left + in, pane.top + in, pane.right - in, pane.bottom - in), round - in, round - in, rim);
        under.add(new Shape(pane, round, body));
    }
}
