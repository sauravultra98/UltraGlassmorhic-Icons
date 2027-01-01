package com.sauravultra.ultraglassmorphic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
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
import java.util.Random;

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

    /** The looks of the Shape widgets, matching the icon styles of the pack; see ShapeArt. */
    static final String[] SHAPE_THEMES = {"Shape Glass", "Duo Glass", "Milk Glass", "Frost Blur"};
    // clear, milky and dark frosted glass: top fill, bottom fill, glow, grain, edge light, sheen
    static final String[] GLASS = {"Clear", "Milky", "Dark"};
    private static final int[][] FROST = {
            {0x3DFFFFFF, 0x1FFFFFFF, 0x9EBDFF, 6, 0x2B, 0x1F}, {0x75F7F7FF, 0x52F7F7FF, 0xFFFFFF, 8, 0x34, 0x29},
            {0x5C1A1A24, 0x471A1A24, 0xCCA8FF, 5, 0x22, 0x1A},
    };
    private static Bitmap grain;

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

    /** Glass settings for the widget being drawn, from "Adjust a widget" in the app; 1 means as designed. */
    static final class Tune {
        float border = 1, inner = 1, radius = 1, blur = 1, frost = 1, pad = 1, circle = 1, edge = 1, shift = 0;
    }

    private static Tune tune = new Tune();
    private static Bitmap liquid;
    private static float liquidFrost = 1;

    static Tune tune(Context c, int kind) {
        Tune t = new Tune();
        t.border = Widgets.adjust(c, Widgets.ADJ_BORDER, kind, 0, 200) / 100f;
        t.inner = Widgets.adjust(c, Widgets.ADJ_INNER_BORDER, kind, 0, 200) / 100f;
        t.radius = Widgets.adjust(c, Widgets.ADJ_RADIUS, kind, 0, 100) / 100f;
        t.blur = Widgets.adjust(c, Widgets.ADJ_BLUR, kind, 0, 200) / 100f;
        t.frost = Widgets.adjust(c, Widgets.ADJ_FROST, kind, 0, 200) / 100f;
        t.pad = Widgets.adjust(c, Widgets.ADJ_PADDING, kind, 0, 200) / 100f;
        t.circle = Widgets.adjust(c, Widgets.ADJ_CIRCLE, kind, 50, 130) / 100f;
        int wide = Widgets.adjust(c, Widgets.ADJ_WIDTH, kind, 60, 120);
        t.edge = wide > 100 ? Math.max(0f, 1f - (wide - 100) / 20f) : 1f;   // past 100% the side gaps close up
        // Move up or down also moves the glass inside its row, so two widgets can sit right on top of each other
        t.shift = Math.max(-100, Math.min(100, Weather.prefs(c).getInt(Widgets.key(Widgets.ADJ_SHIFT_Y, kind), 0))) / 100f;
        return t;
    }

    static synchronized Bitmap panel(Context c, int wDp, int hDp, int look, int kind) {
        tune = tune(c, kind);
        float d = Math.min(4f, c.getResources().getDisplayMetrics().density);   // full screen sharpness, so edges stay crisp
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        liquid = Liquid.layer(c, kind, wDp, hDp);
        if (liquid != null) {                        // the glass layers above it get thinner so the picture shows
            liquidFrost = tune.frost;
            tune.frost *= 0.45f;
        }
        if (Widgets.isDuo(kind)) {
            duoPanel(cv, kind, d, w, h);
            return b;
        }
        if (Widgets.isPlain(kind)) {
            plain(cv, w, h, Widgets.glass(c), kind, d);
            return b;
        }
        int[] p = C[look].clone();
        List<Shape> under = new ArrayList<>();
        boolean fluid = kind == Widgets.FLUID_CLOCK || kind == Widgets.FLUID_STACK || kind == Widgets.FLUID_DIAL;
        if (fluid || kind == Widgets.RED_CLOCK || kind == Widgets.RED_DIAL) {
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
            dial(cv, under, w, h, p, d, false);
            return b;
        }
        if (kind == Widgets.FLUID_DIAL) {
            dial(cv, under, w, h, p, d, true);
            return b;
        }
        if (fluid) {
            boolean small = kind == Widgets.FLUID_STACK;
            float r = Math.min(h * 0.2f, 34 * d);
            orb(cv, under, w - r - 2 * d, r + 2 * d, r, p[2], p[3]);
            RectF box = new RectF(8 * d, 14 * d, w - 14 * d, h - 9 * d);
            if (small) {
                float half = (Math.min(w, h) - 22 * d) / 2f;
                box.set(w / 2f - half, h / 2f - half, w / 2f + half, h / 2f + half);
            }
            glass(cv, under, box, 34 * d, p[0], p[1], d);
            wave(cv, box, Math.min(34 * d, box.height() / 2f), small ? 0.50f : 0.60f, d);
            return b;
        }
        if (kind == Widgets.LIQUID_CLOCK || kind == Widgets.LIQUID_WEATHER) {
            float body = look == 0 ? 0.62f : 0.5f;
            int top = fade(p[0], body), bottom = fade(p[1], body);
            float r = Math.min(h * 0.25f, 42 * d);
            orb(cv, under, w - r - 6 * d, h - r - 4 * d, r, p[2], p[3]);
            orb(cv, under, 48 * d, 24 * d, 20 * d, p[4], p[5]);
            Path pane = new Path();
            pane.addRoundRect(new RectF(8 * d, 14 * d, w - 14 * d, h - 9 * d), 40 * d, 40 * d, Path.Direction.CW);
            liquid(cv, under, pane, top, bottom, d);
            if (kind == Widgets.LIQUID_CLOCK) {      // loose drops
                drop(cv, under, w - 66 * d, 44 * d, 14 * d, top, bottom, d);
                drop(cv, under, w - 94 * d, 62 * d, 7 * d, top, bottom, d);
                drop(cv, under, w - 40 * d, 74 * d, 9 * d, top, bottom, d);
            }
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
            glass(cv, under, new RectF(34 * d, 5 * d, w - 10 * d, h - 20 * d), 40 * d, thin(p[0]), thin(p[1]), d);
            glass(cv, under, new RectF(8 * d, 15 * d, w - 28 * d, h - 6 * d), 40 * d, p[0], p[1], d);
            return b;
        }

        boolean slim = hDp < 90;
        RectF pane = new RectF(8 * d, (slim ? 9 : 14) * d, w - (slim ? 8 : 14) * d, h - 9 * d);
        float r1 = slim ? pane.height() * 0.44f : Math.min(h * 0.27f, 44 * d), r2 = r1 * 0.66f;
        if (kind != Widgets.SEARCH && kind != Widgets.SEARCH_MINI && kind != Widgets.SEARCH_PLUS) {   // search bars stay plain
            orb(cv, under, w - r1 - 2 * d, r1 + 2 * d, r1, p[2], p[3]);
            orb(cv, under, pane.left + (slim ? 70 : 34) * d, h - r2 - 2 * d, r2, p[4], p[5]);
        }
        if (kind == Widgets.SEARCH_PLUS) {
            glass(cv, under, pane, 28 * d, thin(p[0]), thin(p[1]), d);
            glass(cv, under, new RectF(20 * d, 26 * d, w - 26 * d, 76 * d), 40 * d, p[0], p[1], d);
        } else {
            glass(cv, under, pane, 28 * d, p[0], p[1], d);
        }
        return b;
    }

    /** The sheet of glass behind a glass clock, in Clear, Milky or Dark (style), with the liquid background when set. */
    static synchronized Bitmap clockPanel(Context c, int wDp, int hDp, int kind, int style) {
        tune = tune(c, kind);
        float d = Math.min(3f, c.getResources().getDisplayMetrics().density);
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        liquid = Liquid.layer(c, kind, wDp, hDp);
        if (liquid != null) {
            liquidFrost = tune.frost;
            tune.frost *= 0.45f;
        }
        float in = 6 * d;
        RectF box = new RectF(in, in, w - in, h - in);
        float round = Math.min(Math.min(box.width(), box.height()) / 2f, 36 * d) * tune.radius;
        int glass = Math.max(0, Math.min(FROST.length - 1, style));
        if (liquid != null) {
            Liquid.paint(cv, liquid, new RectF(0, 0, w, h), box, round, liquidFrost, d, glass == FROST.length - 1);
        }
        frosted(cv, box, round, FROST[glass], 1f, 1f, d);
        return b;
    }

    /** The round glass at the right end that holds the weather: centre x, centre y and radius in dp. */
    static float[] weatherCircle(int kind, float w, float h, Tune t) {
        if (kind == Widgets.LIQUID_SEARCH || kind == Widgets.FROST_PILL) {
            boolean search = kind == Widgets.LIQUID_SEARCH;
            float round = Math.min((h - 8) / 2f, search ? 38 : 50);
            return new float[]{w - 6 * t.edge - round, h / 2f, (round - (search ? 4 : 6)) * t.circle};
        }
        float r = Math.max(24, Math.min(Math.min(54, h / 2f - 16), w * 0.17f));
        return new float[]{w - 20 - r, h / 2f, r};
    }

    /** A single sheet of frosted glass, with the weather in a smaller round sheet at its right end. */
    private static void plain(Canvas cv, int w, int h, int glass, int kind, float d) {
        RectF box = new RectF(6 * d * tune.edge, 6 * d, w - 6 * d * tune.edge, h - 6 * d);
        float round = Math.min(30 * d, box.height() / 2f);
        if (kind == Widgets.LIQUID_SEARCH || kind == Widgets.FROST_PILL) {
            round = Math.min((h - 8 * d) / 2f, (kind == Widgets.LIQUID_SEARCH ? 38 : 50) * d);
            box.set(box.left, h / 2f - round, box.right, h / 2f + round);
        } else if (kind == Widgets.FROST_DIAL) {
            round = Math.min(Math.min(box.width(), box.height()) / 2f, 138 * d);
            box.set(w / 2f - round, h / 2f - round, w / 2f + round, h / 2f + round);
        }
        float shape = Math.max(2 * d, round * tune.radius);
        if (liquid != null) {
            Liquid.paint(cv, liquid, new RectF(0, 0, w, h), box, shape, liquidFrost, d, false);
        }
        frosted(cv, box, shape, FROST[glass], 1f, 1f, d);
        if (Widgets.hasWeather(kind)) {
            float[] o = weatherCircle(kind, w / d, h / d, tune);
            float r = o[2] * d;
            if (kind == Widgets.LIQUID_SEARCH) {     // a second, inner layer of glass around the search part
                float pad = box.height() * 0.14f * tune.pad;
                RectF inner = new RectF(box.left + pad, box.top + pad, o[0] * d - r - pad * 0.8f, box.bottom - pad);
                frosted(cv, inner, Math.max(2 * d, inner.height() / 2f * tune.radius), FROST[glass], 0.55f, 0.6f, d);
            }
            frosted(cv, new RectF(o[0] * d - r, o[1] * d - r, o[0] * d + r, o[1] * d + r), Math.max(2 * d, r * tune.radius), FROST[glass], 0.30f, 0.22f, d);
        }
        if (kind == Widgets.FROST_DIAL) {
            marks(cv, w / 2f, h / 2f, round, round * 0.94f, 0xFFFFFFFF, 0xFFE3E6EE);
        }
    }

    private static void frosted(Canvas cv, RectF box, float round, int[] f, float body, float line, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean outer = line == 1f;
        body *= tune.frost;
        float edgeK = outer ? tune.border : tune.inner;
        line *= edgeK;
        if (outer) {                            // a faint glow around the glass, ring by ring
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeWidth(d);
            for (int i = 0; i < Math.round(7 * tune.blur); i++) {
                float out = (i + 0.5f) * d, a = 0.10f * (float) Math.exp(-i / 2.0) + 0.07f * (float) Math.exp(-i / 7.0);
                glow.setColor(Math.round(a * 255) << 24 | f[2]);
                RectF ring = new RectF(box);
                ring.inset(-out, -out);
                cv.drawRoundRect(ring, round + out, round + out, glow);
            }
        }
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, box.top, 0, box.bottom, fade(f[0], body), fade(f[1], body), Shader.TileMode.CLAMP));
        cv.drawRoundRect(box, round, round, p);

        Path clip = new Path();
        clip.addRoundRect(box, round, round, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        if (outer) {
            p.setShader(new BitmapShader(grain(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            p.setAlpha(Math.min(255, Math.round(f[3] * 8 * tune.blur)));     // the grain itself is at most an eighth opaque
            cv.drawRect(box, p);
            p.setAlpha(255);
        }
        p.setShader(new LinearGradient(0, box.top, 0, box.top + box.height() * 0.45f,
                fade(f[5] << 24 | 0xFFFFFF, line), 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawRect(box, p);
        Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);      // light gathering inside the edge, fading inwards
        edge.setStyle(Paint.Style.STROKE);
        edge.setColor(fade(f[4] << 24 | 0xFFFFFF, line * 0.25f));
        for (int i = 1; i <= 4; i++) {
            edge.setStrokeWidth(i * 2.5f * d);
            cv.drawRoundRect(box, round, round, edge);
        }
        cv.restore();

        // a thin rim, brightest at the top left and the bottom right
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(d * Math.max(0.5f, edgeK));
        rim.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                new int[]{fade(0x66FFFFFF, line), fade(0x26FFFFFF, line), fade(0x66FFFFFF, line)}, null, Shader.TileMode.CLAMP));
        RectF in = new RectF(box);
        in.inset(d / 2f, d / 2f);
        cv.drawRoundRect(in, round - d / 2f, round - d / 2f, rim);
    }

    /** Fine black and white noise, which makes clear glass look frosted. */
    private static synchronized Bitmap grain() {
        if (grain == null) {
            int n = 128;
            int[] px = new int[n * n];
            Random random = new Random(3);
            for (int i = 0; i < px.length; i++) {
                double v = random.nextGaussian();
                px[i] = (int) Math.min(80, Math.abs(v) * 32) << 24 | (v > 0 ? 0xFFFFFF : 0);
            }
            grain = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888);
        }
        return grain;
    }

    /** Two glass discs with hour marks; the mark at 12 is red. */
    private static void dial(Canvas cv, List<Shape> under, int w, int h, int[] p, float d, boolean fluid) {
        float cx = w / 2f, cy = h / 2f, r = Math.min(Math.min(w, h) / 2f - 8 * d, 138 * d), s = r * 0.34f;
        orb(cv, under, cx + r * 0.72f, cy - r * 0.70f, s, p[2], p[3]);
        orb(cv, under, cx - r * 0.78f, cy + r * 0.66f, s * 0.7f, p[4], p[5]);
        glass(cv, under, new RectF(cx - r, cy - r, cx + r, cy + r), r, thin(p[0]), thin(p[1]), d);
        float in = r * 0.80f;
        RectF face = new RectF(cx - in, cy - in, cx + in, cy + in);
        glass(cv, under, face, in, p[0], p[1], d);
        if (fluid) {
            wave(cv, face, in, 0.60f, d);
        }
        marks(cv, cx, cy, r, in, p[6], p[7]);
    }

    private static void marks(Canvas cv, float cx, float cy, float r, float in, int strong, int soft) {
        Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
        tick.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 12; i++) {
            boolean main = i % 3 == 0;
            tick.setStrokeWidth(r * (i == 0 ? 0.055f : main ? 0.035f : 0.02f));
            tick.setColor(i == 0 ? 0xFFFA1A2B : main ? strong : soft);
            cv.save();
            cv.rotate(i * 30, cx, cy);
            cv.drawLine(cx, cy - in * 0.90f, cx, cy - in * (main ? 0.76f : 0.82f), tick);
            cv.restore();
        }
    }

    /** Red liquid that fills the lower part of a sheet of glass, with a lit crest and a few drops. */
    private static void wave(Canvas cv, RectF box, float round, float level, float d) {
        Path clip = new Path();
        clip.addRoundRect(box, round, round, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        float w = box.width(), h = box.height(), amp = h * 0.085f;
        for (int i = 0; i < 2; i++) {
            float y = box.top + h * (level - (i == 0 ? 0.07f : 0f)), s = i == 0 ? -1f : 1f;
            Path crest = new Path();
            crest.moveTo(box.left, y + amp * s);
            crest.cubicTo(box.left + w * 0.20f, y - amp * 1.7f * s, box.left + w * 0.34f, y - amp * 1.5f * s, box.left + w * 0.52f, y);
            crest.cubicTo(box.left + w * 0.70f, y + amp * 1.5f * s, box.left + w * 0.84f, y + amp * 1.3f * s, box.right, y - amp * s);
            Path body = new Path(crest);
            body.lineTo(box.right, box.bottom);
            body.lineTo(box.left, box.bottom);
            body.close();
            Paint red = new Paint(Paint.ANTI_ALIAS_FLAG);
            red.setShader(new LinearGradient(box.left, y - amp, box.right, box.bottom,
                    i == 0 ? 0x80FF7A6A : 0xF2FF4A4A, i == 0 ? 0x80E0102B : 0xF2C40020, Shader.TileMode.CLAMP));
            cv.drawPath(body, red);
            Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
            shine.setStyle(Paint.Style.STROKE);
            shine.setStrokeWidth((i == 0 ? 1f : 1.6f) * d);
            shine.setShader(new LinearGradient(box.left, 0, box.right, 0, new int[]{0xD9FFFFFF, 0x40FFFFFF, 0xB3FFFFFF}, null, Shader.TileMode.CLAMP));
            cv.drawPath(crest, shine);
        }
        float[][] drops = {{0.80f, 0.20f, 0.045f}, {0.88f, 0.30f, 0.026f}, {0.73f, 0.33f, 0.020f}};
        for (float[] q : w > h * 1.5f ? drops : new float[0][]) {   // no room beside the digits or hands
            float r = Math.min(w, h) * q[2] * 1.3f, x = box.left + w * q[0], y = box.top + h * (level - q[1]);
            Paint red = new Paint(Paint.ANTI_ALIAS_FLAG);
            red.setShader(new LinearGradient(x - r, y - r, x + r, y + r, 0xFFFF6A5A, 0xFFC40020, Shader.TileMode.CLAMP));
            cv.drawCircle(x, y, r, red);
            red.setShader(null);
            red.setColor(0xB3FFFFFF);
            cv.drawCircle(x - r * 0.35f, y - r * 0.38f, r * 0.24f, red);
        }
        cv.restore();
    }

    private static void drop(Canvas cv, List<Shape> under, float x, float y, float r, int top, int bottom, float d) {
        Path p = new Path();
        p.addCircle(x, y, r, Path.Direction.CW);
        liquid(cv, under, p, top, bottom, d);
    }

    /** Clear liquid glass: nearly no frost, light gathering along a thick rounded edge. */
    private static void liquid(Canvas cv, List<Shape> under, Path shape, int top, int bottom, float d) {
        RectF box = new RectF();
        shape.computeBounds(box, true);
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setColor(0x400A0F2A);
        sh.setMaskFilter(new BlurMaskFilter(7 * d, BlurMaskFilter.Blur.NORMAL));
        cv.save();
        cv.translate(0, 2 * d);
        cv.drawPath(shape, sh);
        cv.restore();
        Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        cv.drawPath(shape, clear);

        cv.save();
        cv.clipPath(shape);
        cv.save();
        cv.scale(1.08f, 1.08f, box.centerX(), box.centerY());   // the glass magnifies what lies below
        for (Shape s : under) {
            Paint soft = new Paint(s.paint);
            soft.setMaskFilter(new BlurMaskFilter(4 * d, BlurMaskFilter.Blur.NORMAL));
            cv.drawRoundRect(s.box, s.round, s.round, soft);
        }
        cv.restore();
        Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
        body.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, top, bottom, Shader.TileMode.CLAMP));
        cv.drawPath(shape, body);
        // light and shade inside the edge
        float edge = Math.min(9 * d, box.height() * 0.16f);
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeWidth(edge * 2);
        glow.setMaskFilter(new BlurMaskFilter(edge * 0.7f, BlurMaskFilter.Blur.NORMAL));
        glow.setShader(new LinearGradient(box.left, box.top, box.left + box.height(), box.bottom,
                new int[]{0x8CFFFFFF, 0x1AFFFFFF, 0x4DFFFFFF}, null, Shader.TileMode.CLAMP));
        cv.drawPath(shape, glow);
        cv.restore();

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(1.5f * d);
        rim.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                new int[]{0xFFFFFFFF, 0x59FFFFFF, 0xE6FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        cv.drawPath(shape, rim);
    }

    private static int fade(int color, float k) {
        return (Math.min(255, Math.round((color >>> 24) * k)) << 24) | (color & 0xFFFFFF);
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

    // ---------------------------------------------------------------- search bar inside a glass frame
    /** Outer frame, inner search pill and weather circle, in dp: ox0 oy0 ox1 oy1  ix0 iy0 ix1 iy1  cx cy cr. */
    static float[] duo(float w, float h, Tune t) {
        float hh = Math.min(h - 8, 92), top = (h - hh) / 2f * (1 + t.shift), pad = hh * 0.15f * t.pad, m = 6 * t.edge;
        float cx = w - m - hh / 2f, base = hh * 0.37f, cr = base * t.circle;
        return new float[]{m, top, w - m, top + hh, m + pad, top + pad, cx - base - pad * 0.8f, top + hh - pad, cx, top + hh / 2f, cr};
    }

    private static final int[] RAINBOW = {0xFF7AF0E0, 0xFF6AA8FF, 0xFFC08CFF, 0xFFFF8AC0, 0xFFFFB86A, 0xFFFFF08A, 0xFF8AF0A0, 0xFF7AF0E0};
    private static final int[] PEARL = {0xFFE4F2FF, 0xFFF8CDE6, 0xFFFFF0BE, 0xFFC6F3EE, 0xFFD9CBFF, 0xFFF6D2F0};
    private static final int[] GOOGLE = {0xFF4285F4, 0xFFEA4335, 0xFFFBBC05, 0xFF34A853, 0xFF4285F4};

    /** A soft round patch of colour that fades out, seen through frosted glass. */
    private static void blob(Canvas cv, float x, float y, float r, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.RadialGradient(x, y, r, new int[]{0xD9 << 24 | (color & 0xFFFFFF), 0x66 << 24 | (color & 0xFFFFFF), color & 0xFFFFFF},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(x, y, r, p);
    }

    private static void duoPanel(Canvas cv, int kind, float d, int w, int h) {
        float[] g = duo(w / d, h / d, tune);
        RectF outer = new RectF(g[0] * d, g[1] * d, g[2] * d, g[3] * d), inner = new RectF(g[4] * d, g[5] * d, g[6] * d, g[7] * d);
        float ro = Math.max(2 * d, outer.height() / 2f * tune.radius), ri = Math.max(2 * d, inner.height() / 2f * tune.radius),
                cx = g[8] * d, cy = g[9] * d, rr = g[10] * d, cr = Math.max(2 * d, rr * tune.radius);
        RectF circle = new RectF(cx - rr, cy - rr, cx + rr, cy + rr);
        if (liquid != null) {
            Liquid.paint(cv, liquid, new RectF(0, 0, w, h), outer, ro, liquidFrost, d, kind != Widgets.SEARCH_HOLO);
        }
        if (kind == Widgets.SEARCH_PRISM) {
            rings(cv, outer, ro, new LinearGradient(outer.left, 0, outer.right, 0, RAINBOW, null, Shader.TileMode.CLAMP), 0.20f, 7, 0, d);
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.bottom, 0x9E3A4256, 0xA8202634, Shader.TileMode.CLAMP));
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.centerY(), 0x2EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            line(cv, outer, ro, new LinearGradient(outer.left, 0, outer.right, 0, RAINBOW, null, Shader.TileMode.CLAMP), 0xE6, 1.4f * d);
            rings(cv, inner, ri, null, 0.10f, 3, 1.5f * d, d);
            fill(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x66687088, 0x4D3E4658, Shader.TileMode.CLAMP));
            lineIn(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x52FFFFFF, 0x14FFFFFF, Shader.TileMode.CLAMP), 0xFF, d);
        } else if (kind == Widgets.SEARCH_HOLO) {
            rings(cv, outer, ro, new LinearGradient(outer.left, 0, outer.right, 0, PEARL, null, Shader.TileMode.CLAMP), 0.30f, 8, 0, d);
            fill(cv, outer, ro, new LinearGradient(outer.left, outer.top, outer.right, outer.bottom, PEARL, null, Shader.TileMode.CLAMP));
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.bottom, new int[]{0x8CFFFFFF, 0x00FFFFFF, 0x26FFFFFF}, null, Shader.TileMode.CLAMP));
            line(cv, outer, ro, null, 0xE6, 1.6f * d);
            rings(cv, inner, ri, null, 0.07f, 3, 1.5f * d, d);
            fill(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0xE0FFFFFF, 0xC7F1F3FA, Shader.TileMode.CLAMP));
            lineIn(cv, inner, ri, null, 0xF2, d);
            rings(cv, circle, cr, null, 0.08f, 3, 1.5f * d, d);
            fill(cv, circle, cr, new LinearGradient(0, circle.top, 0, circle.bottom, 0xEBFFFFFF, 0xD1EEF1F8, Shader.TileMode.CLAMP));
            lineIn(cv, circle, cr, null, 0xFF, d);
        } else if (kind == Widgets.SEARCH_GCOLOR) {     // frosted glass over soft Google blue, red, yellow and green
            rings(cv, outer, ro, null, 0.14f, 6, 1.5f * d, d);
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.bottom, 0x8C1E2230, 0x99141822, Shader.TileMode.CLAMP));
            Path clip = new Path();
            clip.addRoundRect(outer, ro, ro, Path.Direction.CW);
            cv.save();
            cv.clipPath(clip);
            float ow = outer.width(), oh = outer.height();
            blob(cv, outer.left + ow * 0.10f, outer.top + oh * 0.30f, oh * 0.95f, 0xFF4285F4);
            blob(cv, outer.left + ow * 0.38f, outer.bottom - oh * 0.05f, oh * 0.85f, 0xFFEA4335);
            blob(cv, outer.left + ow * 0.62f, outer.top + oh * 0.05f, oh * 0.85f, 0xFFFBBC05);
            blob(cv, outer.right - ow * 0.10f, outer.bottom - oh * 0.25f, oh * 0.95f, 0xFF34A853);
            Paint frost = new Paint();
            frost.setShader(new BitmapShader(grain(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            frost.setAlpha(Math.min(255, Math.round(60 * tune.blur)));
            cv.drawRect(outer, frost);
            cv.restore();
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.bottom, 0x47FFFFFF, 0x1FFFFFFF, Shader.TileMode.CLAMP));
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.centerY(), 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            line(cv, outer, ro, null, 0xB3, 1.2f * d);
            rings(cv, inner, ri, null, 0.10f, 3, 1.5f * d, d);
            fill(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x40FFFFFF, 0x1AFFFFFF, Shader.TileMode.CLAMP));
            lineIn(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x8CFFFFFF, 0x26FFFFFF, Shader.TileMode.CLAMP), 0xFF, d);
        } else if (kind == Widgets.SEARCH_GEDGE) {      // dark glass with a glowing Google colour rim
            rings(cv, outer, ro, new LinearGradient(outer.left, 0, outer.right, 0, GOOGLE, null, Shader.TileMode.CLAMP), 0.28f, 8, 0, d);
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.bottom, 0xB01A1D26, 0xBF101218, Shader.TileMode.CLAMP));
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.centerY(), 0x29FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            line(cv, outer, ro, new LinearGradient(outer.left, 0, outer.right, 0, GOOGLE, null, Shader.TileMode.CLAMP), 0xFF, 1.6f * d);
            rings(cv, inner, ri, null, 0.10f, 3, 1.5f * d, d);
            fill(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x5C5A6278, 0x4038404F, Shader.TileMode.CLAMP));
            lineIn(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x52FFFFFF, 0x14FFFFFF, Shader.TileMode.CLAMP), 0xFF, d);
        } else {                                     // the prism glass without the rainbow
            rings(cv, outer, ro, null, 0.14f, 6, 1.5f * d, d);
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.bottom, 0x9E3A4256, 0xA8202634, Shader.TileMode.CLAMP));
            fill(cv, outer, ro, new LinearGradient(0, outer.top, 0, outer.centerY(), 0x2EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            line(cv, outer, ro, null, 0x73, 1.2f * d);
            rings(cv, inner, ri, null, 0.10f, 3, 1.5f * d, d);
            fill(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x66687088, 0x4D3E4658, Shader.TileMode.CLAMP));
            lineIn(cv, inner, ri, new LinearGradient(0, inner.top, 0, inner.bottom, 0x52FFFFFF, 0x14FFFFFF, Shader.TileMode.CLAMP), 0xFF, d);
        }
    }

    private static void fill(Canvas cv, RectF box, float round, Shader shader) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(shader);
        p.setAlpha(Math.round(255 * Math.min(1f, tune.frost)));
        cv.drawRoundRect(box, round, round, p);
        if (tune.frost > 1f) {                       // thicker frost: the same layer again, partly
            p.setAlpha(Math.round(255 * Math.min(1f, tune.frost - 1f)));
            cv.drawRoundRect(box, round, round, p);
        }
    }

    /** The rim of an inner pill or the weather circle, which has its own border setting. */
    private static void lineIn(Canvas cv, RectF box, float round, Shader shader, int alpha, float width) {
        float keep = tune.border;
        tune.border = tune.inner;
        line(cv, box, round, shader, alpha, width);
        tune.border = keep;
    }

    /** A thin rim; without a shader it is white, brighter at the top. */
    private static void line(Canvas cv, RectF box, float round, Shader shader, int alpha, float width) {
        if (tune.border <= 0f) {
            return;
        }
        alpha = Math.min(255, Math.round(alpha * tune.border));
        width *= Math.max(0.5f, Math.min(2f, tune.border));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setShader(shader != null ? shader : new LinearGradient(0, box.top, 0, box.bottom, 0xFFFFFFFF, 0x80FFFFFF, Shader.TileMode.CLAMP));
        p.setAlpha(alpha);
        RectF in = new RectF(box);
        in.inset(width / 2f, width / 2f);
        cv.drawRoundRect(in, round - width / 2f, round - width / 2f, p);
    }

    /** Soft rings outside a shape: a coloured glow with a shader, or a dark shadow moved down by drop. */
    private static void rings(Canvas cv, RectF box, float round, Shader shader, float alpha, int count, float drop, float d) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        if (shader != null) {
            p.setShader(shader);
        }
        count = Math.round(count * tune.blur);
        for (int i = 0; i < count; i++) {
            float out = (i + 0.5f) * d, a = alpha * (float) Math.exp(-i / (count / 2.5f));
            if (shader != null) {
                p.setAlpha(Math.round(a * 255));
            } else {
                p.setColor(Math.round(a * 255) << 24 | 0x05060C);
            }
            RectF r = new RectF(box);
            r.inset(-out, -out);
            r.offset(0, drop);
            cv.drawRoundRect(r, round + out, round + out, p);
        }
    }
}
