package com.sauravultra.ultraglassmorphic;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * The red glass OnePlus clocks: thin rounded OnePlus digits or a round dial made of glass, with the OnePlus red.
 * They follow the Shape theme: Shape (red plus white glass), Duo (a glass copy over a red layer),
 * Milk (milky glass with the red glowing inside) and Frost (heavy frost over a blurred red).
 */
final class RedGlassArt {

    private static final int RED_LIGHT = 0xFFFF6A6E, RED = 0xFFEE3B3B, RED_DEEP = 0xFFD0061E, WHITE = 0xFFFFFFFF;

    private final Context c;
    private final int theme, sheet;
    private final WidgetArt.Tune t;
    private final Typeface digits, med;

    private RedGlassArt(Context c, int kind) {
        this.c = c;
        theme = ShapeArt.theme(c, kind);
        sheet = Widgets.clockBg(c, kind);
        t = WidgetArt.tune(c, kind);
        Typeface f = Typeface.create("sans-serif-light", Typeface.NORMAL);
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                f = c.getResources().getFont(R.font.red_one_clock);
            } catch (Exception ignored) {
                // keep the thin system font
            }
        }
        digits = f;
        med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    static Bitmap draw(Context c, int kind, int wDp, int hDp) {
        float d = Math.min(2.75f, c.getResources().getDisplayMetrics().density);
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        RedGlassArt a = new RedGlassArt(c, kind);
        if (a.sheet > 0) {                            // no card unless one is picked in the app
            Bitmap back = WidgetArt.clockPanel(c, wDp, hDp, kind, a.sheet - 1);
            cv.drawBitmap(back, null, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        }
        cv.scale(d, d);
        float m = a.sheet > 0 ? 16 : 4;
        float iw = Math.max(10, wDp - 2 * m), ih = Math.max(10, hDp - 2 * m);
        if (kind == Widgets.RED_GLASS_DIAL) {
            float s = Math.min(iw, ih);
            cv.save();
            cv.translate(m + (iw - s) / 2f, m + (ih - s) / 2f);
            cv.scale(s / 512f, s / 512f);
            a.dial(cv);
            cv.restore();
        } else {
            a.clock(cv, m, m, iw, ih);
        }
        return bmp;
    }

    // ---------------------------------------------------------------- the digital clock

    private void clock(Canvas cv, float x, float y, float w, float h) {
        Calendar now = Calendar.getInstance();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(c);
        String time = new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", Locale.getDefault()).format(now.getTime());
        String date = new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now.getTime());

        // measure the real outline at size 100, then scale so the digits fill the width with even padding
        float padX = Math.max(10, w * 0.05f), padY = 6;
        RectF r0 = new RectF();
        textPath(time, 0, 0, 100).computeBounds(r0, true);
        float ds = Math.max(11, Math.min(18, h * 0.12f)), dateH = ds * 1.9f;
        float k = Math.max(0.05f, Math.min((w - 2 * padX) / Math.max(1, r0.width()), (h - 2 * padY - dateH) / Math.max(1, r0.height() * 1.10f)));
        float size = 100 * k;
        float blockH = r0.height() * k + dateH;
        float left = x + (w - r0.width() * k) / 2f - r0.left * k;
        float top = y + (h - blockH) / 2f + r0.height() * k * 0.03f;
        float base = top - r0.top * k;

        Paint p = paint(size, digits);
        Path first = new Path(), rest = new Path(), all = new Path();
        float cx = left;
        for (int i = 0; i < time.length(); i++) {    // the first hour digit in red, the rest in glass
            Path g = new Path();
            p.getTextPath(time, i, i + 1, cx, base, g);
            (i == 0 ? first : rest).addPath(g);
            all.addPath(g);
            cx += p.measureText(time, i, i + 1);
        }
        RectF box = bounds(all);
        float u = box.height() / 300f;
        if (theme == ShapeArt.DUO) {
            vivid(cv, all, u);
            Path copy = new Path(all);
            copy.offset(size * 0.045f, size * 0.045f);
            glass(cv, copy, all, u, 0.55f);
        } else if (theme == ShapeArt.MILK) {
            milk(cv, all, first, u);
        } else if (theme == ShapeArt.BLUR) {
            frost(cv, all, first, u);
        } else {
            vivid(cv, first, u);
            glass(cv, rest, first, u, 0.80f);
        }

        // the date under the digits, after the OnePlus red dash
        Paint dp = paint(ds, med);
        dp.setColor(sheet == 2 ? 0xF22A2F45 : 0xF2FFFFFF);
        if (sheet != 2) {
            dp.setShadowLayer(Math.max(1.5f, ds * 0.14f), 0, ds * 0.06f, 0x66000000);
        }
        float dw = dp.measureText(date), dash = ds * 1.05f, gap = ds * 0.5f;
        float total = Math.min(w - 2 * padX, dash + gap + dw);
        float dx = x + (w - total) / 2f, dy = box.bottom + ds * 1.55f;
        Paint red = new Paint(Paint.ANTI_ALIAS_FLAG);
        red.setColor(RED);
        cv.drawRoundRect(new RectF(dx, dy - ds * 0.42f, dx + dash, dy - ds * 0.42f + Math.max(2, ds * 0.2f)), 2, 2, red);
        cv.drawText(date, dx + dash + gap, dy, dp);
    }

    // ---------------------------------------------------------------- the dial, on 512 units

    private void dial(Canvas cv) {
        Calendar now = Calendar.getInstance();
        float hr = now.get(Calendar.HOUR) + now.get(Calendar.MINUTE) / 60f, mn = now.get(Calendar.MINUTE);
        float cx = 256, cy = 256;
        int tick = WHITE, minute = WHITE, hour = RED_DEEP;
        if (theme == ShapeArt.DUO) {                  // a red disc, a glass copy of the face laid over it shifted down right
            Path disc = circle(238, 238, 190);
            vivid(cv, disc, 1);
            Path face = circle(274, 274, 190);
            glass(cv, face, disc, 1, 0.42f);
            cx = 274;
            cy = 274;
        } else if (theme == ShapeArt.MILK) {          // milky glass, the red glowing from inside
            Path face = circle(256, 256, 204);
            milk(cv, face, circle(256, 256, 130), 1);
            tick = 0xB3D0061E;
            minute = 0xFF3A3F50;
        } else if (theme == ShapeArt.BLUR) {          // heavy frost over a red blur
            Path disc = circle(256, 256, 190);
            frost(cv, circle(256, 256, 204), disc, 1);
            tick = 0xE6FFFFFF;
        } else {                                     // a red disc glowing through a round frosted face, both centred
            Path disc = circle(256, 256, 214);
            vivid(cv, disc, 1);
            glass(cv, circle(256, 256, 188), disc, 1, 0.38f);
        }
        float r = theme == ShapeArt.DUO ? 190 : 188;
        for (int i = 0; i < 60; i++) {               // fine ticks, longer at the hours
            if (i == 0) {
                continue;
            }
            boolean major = i % 5 == 0;
            float ang = i * 6 - 90;
            line(cv, cx, cy, r - (major ? 34 : 22), r - 12, ang, major ? 7 : 3, alpha(tick, major ? 1f : 0.7f), true);
        }
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);  // the OnePlus red dot at 12
        dot.setShader(new LinearGradient(cx - 14, cy - r + 14, cx + 14, cy - r + 42, RED_LIGHT, RED_DEEP, Shader.TileMode.CLAMP));
        dot.setShadowLayer(6, 0, 2, 0x55000000);
        cv.drawCircle(cx, cy - r + 30, 14, dot);
        hand(cv, cx, cy, hr * 30 - 90, r * 0.52f, 16, hour);
        hand(cv, cx, cy, mn * 6 - 90, r * 0.80f, 6, minute);
        Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
        cap.setColor(WHITE);
        cap.setShadowLayer(5, 0, 2, 0x55000000);
        cv.drawCircle(cx, cy, 13, cap);
        cap.clearShadowLayer();
        cap.setColor(RED);
        cv.drawCircle(cx, cy, 6, cap);
    }

    // ---------------------------------------------------------------- materials

    private Shader redGrad(RectF r) {
        return new LinearGradient(r.left, r.top, r.left + r.width() * 0.55f, r.bottom, RED_LIGHT, RED_DEEP, Shader.TileMode.CLAMP);
    }

    /** Vivid red with a soft shadow, a shine on its top half and a light rim. */
    private void vivid(Canvas cv, Path p, float u) {
        RectF r = bounds(p);
        shadow(cv, p, RED_DEEP, 0.40f, 0, 14 * u, 14 * u);
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        f.setShader(redGrad(r));
        cv.drawPath(p, f);
        cv.save();
        cv.clipPath(p);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setShader(new LinearGradient(0, r.top, 0, r.top + r.height() * 0.5f, alpha(WHITE, 0.38f), 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawRect(r, s);
        cv.restore();
        rim(cv, p, u, 0.7f);
    }

    /** Frosted white glass: the red behind blurred through it, a shine inside, a thin light rim, a soft shadow. */
    private void glass(Canvas cv, Path p, Path behind, float u, float white) {
        float f = Math.min(2f, t.frost), k = Math.min(1f, f);
        RectF r = bounds(p);
        r.inset(-6 * u, -6 * u);
        shadow(cv, p, 0xFF30101A, 0.22f, 4 * u, 12 * u, 12 * u);
        cv.save();
        cv.clipPath(p);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setShader(new LinearGradient(0, r.top, 0, r.bottom, alpha(WHITE, white * f), alpha(WHITE, white * 0.72f * f), Shader.TileMode.CLAMP));
        cv.drawRect(r, fill);
        if (behind != null && !behind.isEmpty()) {
            Paint bl = new Paint(Paint.ANTI_ALIAS_FLAG);
            bl.setShader(redGrad(bounds(behind)));
            bl.setAlpha(200);
            bl.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 18 * u), BlurMaskFilter.Blur.NORMAL));
            cv.drawPath(behind, bl);
        }
        Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        shine.setShader(new LinearGradient(0, r.top, 0, r.top + r.height() * 0.48f, alpha(WHITE, 0.70f * k), 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawRect(r, shine);
        glow(cv, p, 10 * u, 4 * u, 0.40f);
        cv.restore();
        rim(cv, p, u, 1f);
    }

    /** Milk: milky white glass, the red glowing from inside it. */
    private void milk(Canvas cv, Path p, Path red, float u) {
        float f = Math.min(2f, t.frost);
        RectF r = bounds(p);
        r.inset(-8 * u, -8 * u);
        shadow(cv, p, 0xFF7A8299, 0.22f, 0, 14 * u, 14 * u);
        cv.save();
        cv.clipPath(p);
        Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
        base.setColor(0xFFF4F5F9);
        cv.drawRect(r, base);
        Paint bl = new Paint(Paint.ANTI_ALIAS_FLAG);
        bl.setShader(redGrad(bounds(red)));
        bl.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 26 * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(red, bl);
        Paint m = new Paint(Paint.ANTI_ALIAS_FLAG);
        float o = Math.min(1f, 0.30f + 0.18f * f);
        m.setShader(new LinearGradient(0, r.top, 0, r.bottom, alpha(WHITE, o + 0.12f), alpha(0xFFEEF0F6, o), Shader.TileMode.CLAMP));
        cv.drawRect(r, m);
        glow(cv, p, 22 * u, 7 * u, 0.95f);
        cv.restore();
    }

    /** Frost: a heavy pink-tinted frost with the red a soft blur behind and inside it; no hard rim. */
    private void frost(Canvas cv, Path p, Path red, float u) {
        float f = Math.min(2f, t.frost);
        int tint = 0xFFFDE4E6;
        Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);  // the red seen as a blur behind the frost
        halo.setShader(redGrad(bounds(red)));
        halo.setAlpha(Math.round(255 * Math.min(1f, 0.55f * Math.max(0.5f, t.blur))));
        halo.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 34 * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(red, halo);
        shadow(cv, p, RED_DEEP, 0.14f, 0, 12 * u, 14 * u);
        RectF r = bounds(p);
        r.inset(-8 * u, -8 * u);
        cv.save();
        cv.clipPath(p);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(alpha(tint, Math.min(1f, 0.55f + 0.25f * f)));
        cv.drawRect(r, tp);
        Paint bl = new Paint(Paint.ANTI_ALIAS_FLAG);
        bl.setShader(redGrad(bounds(red)));
        bl.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 30 * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(red, bl);
        Paint veil = new Paint(Paint.ANTI_ALIAS_FLAG);
        veil.setShader(new LinearGradient(0, r.top, 0, r.bottom, alpha(WHITE, 0.45f), alpha(tint, 0.15f), Shader.TileMode.CLAMP));
        cv.drawRect(r, veil);
        cv.restore();
        Paint e = new Paint(Paint.ANTI_ALIAS_FLAG);
        e.setStyle(Paint.Style.STROKE);
        e.setStrokeWidth(5 * u * Math.max(0.2f, Math.min(2f, t.border)));
        e.setColor(alpha(WHITE, 0.75f));
        e.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 2.5f * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(p, e);
    }

    private void rim(Canvas cv, Path p, float u, float strength) {
        if (t.border <= 0) {
            return;
        }
        RectF r = bounds(p);
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setStyle(Paint.Style.STROKE);
        rp.setStrokeJoin(Paint.Join.ROUND);
        rp.setStrokeWidth(Math.max(0.5f, 3.5f * u * t.border));
        rp.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{alpha(WHITE, 0.95f * strength), alpha(WHITE, 0.30f * strength), alpha(WHITE, 0.75f * strength)},
                new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        cv.drawPath(p, rp);
    }

    /** A soft light just inside the edge; the caller has clipped to the shape. */
    private void glow(Canvas cv, Path p, float width, float blur, float a) {
        if (t.inner <= 0) {
            return;
        }
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setStyle(Paint.Style.STROKE);
        g.setStrokeWidth(width * Math.min(2f, t.inner));
        g.setColor(alpha(WHITE, a));
        g.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, blur), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(p, g);
    }

    private void shadow(Canvas cv, Path p, int color, float strength, float dx, float dy, float blur) {
        if (t.blur <= 0 || p.isEmpty()) {
            return;
        }
        float k = Math.min(2f, t.blur);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setColor(alpha(color, strength * k));
        s.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, blur * Math.max(0.4f, k)), BlurMaskFilter.Blur.NORMAL));
        cv.save();
        cv.translate(dx, dy);
        cv.drawPath(p, s);
        cv.restore();
    }

    // ---------------------------------------------------------------- small parts

    private void line(Canvas cv, float cx, float cy, float r0, float r1, float deg, float width, int color, boolean shade) {
        double a = Math.toRadians(deg);
        float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width);
        p.setColor(color);
        if (shade) {
            p.setShadowLayer(3, 0, 1.5f, 0x40000000);
        }
        cv.drawLine(cx + r0 * cs, cy + r0 * sn, cx + r1 * cs, cy + r1 * sn, p);
    }

    private void hand(Canvas cv, float cx, float cy, float deg, float len, float width, int color) {
        double a = Math.toRadians(deg);
        float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width);
        p.setColor(color);
        p.setShadowLayer(6, 2, 4, 0x4D000000);
        cv.drawLine(cx - 20 * cs, cy - 20 * sn, cx + len * cs, cy + len * sn, p);
    }

    private Paint paint(float size, Typeface tf) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        return p;
    }

    private Path textPath(String s, float x, float base, float size) {
        Path path = new Path();
        paint(size, digits).getTextPath(s, 0, s.length(), x, base, path);
        return path;
    }

    private static Path circle(float cx, float cy, float r) {
        Path p = new Path();
        p.addCircle(cx, cy, r, Path.Direction.CW);
        return p;
    }

    private static RectF bounds(Path p) {
        RectF r = new RectF();
        p.computeBounds(r, true);
        if (r.width() <= 0 || r.height() <= 0) {
            r.set(r.left, r.top, r.left + 1, r.top + 1);
        }
        return r;
    }

    private static int alpha(int color, float f) {
        return (Math.round(255 * Math.max(0f, Math.min(1f, f))) << 24) | (color & 0xFFFFFF);
    }
}
