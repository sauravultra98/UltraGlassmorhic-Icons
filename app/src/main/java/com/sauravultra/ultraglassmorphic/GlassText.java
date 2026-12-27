package com.sauravultra.ultraglassmorphic;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;

/** Draws clock digits the OnePlus way: flat solid colour with a faint glassy edge and a light shadow. */
final class GlassText {
    private GlassText() {
    }

    static final int RED = 0xFFEE3B3B;   // the coral red of the OnePlus lock-screen clock
    static final int ICE = 0xFFA9DEF7;   // pale sky blue digits
    /** Not a colour: digits of clear liquid glass. */
    static final int GLASS = 0x00FFFFFE;

    /** How dark liquid glass is, 0 (milky) to 1 (smoked). Set by the caller around a drawing. */
    static final ThreadLocal<Float> SHADE = new ThreadLocal<>();
    /** How much coloured digits (the red) turn into see-through coloured glass, 0 (flat) to 1. */
    static final ThreadLocal<Float> TINT_GLASS = new ThreadLocal<>();

    /** Darkens glass already drawn inside the clip, lighter at the top so the shine still reads. */
    static void shade(Canvas cv, float left, float top, float right, float bottom, float amount) {
        if (amount <= 0) {
            return;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int a1 = Math.round(255 * Math.min(1f, 0.55f * amount)), a2 = Math.round(255 * Math.min(1f, 0.80f * amount));
        p.setShader(new android.graphics.LinearGradient(0, top, 0, bottom, a1 << 24 | 0x14141C, a2 << 24 | 0x0C0C12, android.graphics.Shader.TileMode.CLAMP));
        cv.drawRect(left, top, right, bottom, p);
    }

    private static Typeface bold(android.content.Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                return c.getResources().getFont(R.font.clock_bold);   // Montserrat Bold, close to the OnePlus clock face
            } catch (Exception ignored) {
                // fall back to the system bold
            }
        }
        Typeface base = Typeface.create("sans-serif", Typeface.NORMAL);
        return Build.VERSION.SDK_INT >= 28 ? Typeface.create(base, 800, false) : Typeface.create(base, Typeface.BOLD);
    }

    /**
     * One or two rows of glass text in a bitmap of the given size (in dp, drawn at d pixels per dp).
     * Each row is split into a red part and an icy part.
     */
    static Bitmap draw(android.content.Context c, float wDp, float hDp, float d, int hourTint, int minuteTint, String[] red, String[] ice) {
        return draw(c, wDp, hDp, d, hourTint, minuteTint, red, ice, null);
    }

    /** As above; liquid, when given, is the blurred wallpaper shown through liquid glass digits. */
    static Bitmap draw(android.content.Context c, float wDp, float hDp, float d, int hourTint, int minuteTint, String[] red, String[] ice, Bitmap liquid) {
        int bw = Math.max(1, Math.round(wDp * d)), bh = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        b.setDensity(Math.round(d * 160));
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(bold(c));
        p.setTextSize(100);
        int rows = red.length;
        // size the text so the widest row and the rows' height fit, leaving room for the shadow
        float widest = 0, cap;
        RectF r = new RectF();
        for (int i = 0; i < rows; i++) {
            Path t = new Path();
            p.getTextPath(red[i] + ice[i], 0, (red[i] + ice[i]).length(), 0, 0, t);
            t.computeBounds(r, true);
            widest = Math.max(widest, r.width());
        }
        Path z = new Path();
        p.getTextPath("0", 0, 1, 0, 0, z);
        z.computeBounds(r, true);
        cap = r.height();
        float gap = 0.16f;
        float rowH = bh * 0.90f / (rows + gap * (rows - 1));
        float scale = Math.min(bw * 0.94f / widest, rowH / cap);
        float size = 100 * scale;
        p.setTextSize(size);
        float capPx = cap * scale, block = capPx * rows + capPx * gap * (rows - 1);
        float top = (bh - block) / 2f;
        for (int i = 0; i < rows; i++) {
            float base = top + capPx * (i + 1) + capPx * gap * i;
            float wAll = p.measureText(red[i] + ice[i]);
            float x = (bw - wAll) / 2f;
            Path pr = new Path(), pi = new Path();
            if (!red[i].isEmpty()) {
                p.getTextPath(red[i], 0, red[i].length(), x, base, pr);
            }
            if (!ice[i].isEmpty()) {
                p.getTextPath(ice[i], 0, ice[i].length(), x + p.measureText(red[i]), base, pi);
            }
            glass(cv, pr, hourTint, true, capPx, base, liquid, bw, bh);
            glass(cv, pi, minuteTint, false, capPx, base, liquid, bw, bh);
        }
        return b;
    }

    static void glass(Canvas cv, Path t, int tint, boolean red, float cap, float base, Bitmap liquid, float bw, float bh) {
        if (t.isEmpty()) {
            return;
        }
        if (tint == GLASS) {
            liquidGlass(cv, t, cap, base, liquid, bw, bh);
            return;
        }
        Float tg = TINT_GLASS.get();
        if (tg != null && tg > 0) {
            tintedGlass(cv, t, tint, cap, base, Math.min(1f, tg));
            return;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // light shadow so the digits lift off any wallpaper
        p.setColor(0x1F0A1A2A);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.035f), BlurMaskFilter.Blur.NORMAL));
        cv.save();
        cv.translate(0, cap * 0.02f);
        cv.drawPath(t, p);
        cv.restore();
        p.setMaskFilter(null);
        // flat solid body
        p.setColor(tint);
        cv.drawPath(t, p);
        // faint lighter glow just inside every edge, like the edge of a glass plate
        cv.save();
        cv.clipPath(t);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(cap * 0.045f);
        p.setColor(red ? 0x1FFFFFFF : 0x33FFFFFF);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.025f), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(t, p);
        p.setMaskFilter(null);
        cv.restore();
    }

    /**
     * A line of text drawn as a picture so it can be liquid glass: each part has its own colour
     * (GLASS for glass). The picture is sizeDp tall text, at d pixels per dp.
     */
    static Bitmap label(android.content.Context c, String[] parts, int[] tints, float sizeDp, float d, Bitmap liquid) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        float size = sizeDp * d;
        p.setTextSize(size);
        float gap = size * 0.30f, w = 0;
        for (int i = 0; i < parts.length; i++) {
            w += p.measureText(parts[i]) + (i > 0 ? gap : 0);
        }
        float pad = size * 0.15f;
        int bw = Math.max(1, Math.round(w + 2 * pad)), bh = Math.max(1, Math.round(size * 1.30f));
        Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        b.setDensity(Math.round(d * 160));
        Canvas cv = new Canvas(b);
        Paint.FontMetrics fm = p.getFontMetrics();
        float base = (bh - (fm.descent - fm.ascent)) / 2f - fm.ascent, cap = size * 0.72f, x = pad;
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                x += gap;
            }
            Path t = new Path();
            p.getTextPath(parts[i], 0, parts[i].length(), x, base, t);
            glass(cv, t, tints[i], tints[i] == RED, cap, base, liquid, bw, bh);
            x += p.measureText(parts[i]);
        }
        return b;
    }

    /** Outline thickness of glass digits, 1 = normal. */
    static final ThreadLocal<Float> BORDER = new ThreadLocal<>();

    static float border() {
        Float b = BORDER.get();
        return b != null ? b : 1f;
    }

    private static int mix(int rgb, int to, float f) {
        f = Math.max(0f, Math.min(1f, f));
        int r = Math.round(((rgb >> 16) & 255) * (1 - f) + ((to >> 16) & 255) * f),
                g = Math.round(((rgb >> 8) & 255) * (1 - f) + ((to >> 8) & 255) * f),
                b = Math.round((rgb & 255) * (1 - f) + (to & 255) * f);
        return r << 16 | g << 8 | b;
    }

    /**
     * Coloured glass like a glossy jelly key: the colour stays vivid, lighter and shiny at the top, deeper at the
     * bottom, a soft light rim inside the edge and a glow of its own colour under it. amount is how strong the glass is.
     */
    private static void tintedGlass(Canvas cv, Path t, int tint, float cap, float base, float amount) {
        float top = base - cap, bd = border();
        int rgb = tint & 0xFFFFFF;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Math.round(0x70 * amount) << 24 | rgb);     // its own colour glowing softly under it
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.09f), BlurMaskFilter.Blur.NORMAL));
        cv.save();
        cv.translate(0, cap * 0.05f);
        cv.drawPath(t, p);
        cv.restore();
        p.setMaskFilter(null);
        RectF b = new RectF();
        t.computeBounds(b, true);
        p.setColor(0xFF000000);                       // full strength again: the shader below must not keep the glow's alpha
        int body = 255;                                   // the body stays solid so the colour is vivid
        p.setShader(new android.graphics.LinearGradient(0, top, 0, base, new int[]{body << 24 | mix(rgb, 0xFFFFFF, 0.14f * amount),
                body << 24 | rgb, body << 24 | mix(rgb, 0x000000, 0.30f * amount)}, new float[]{0, 0.45f, 1}, android.graphics.Shader.TileMode.CLAMP));
        cv.drawPath(t, p);
        cv.save();
        cv.clipPath(t);
        // gloss over the top part
        p.setShader(new android.graphics.LinearGradient(0, top, 0, top + cap * 0.38f, Math.round(0x40 * amount) << 24 | 0xFFFFFF, 0x00FFFFFF,
                android.graphics.Shader.TileMode.CLAMP));
        cv.drawRect(b.left - 2, top - cap, b.right + 2, top + cap * 0.5f, p);
        p.setShader(null);
        // soft light rim just inside every edge, like the edge of a thick glass key
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.min(cap * 0.05f * bd, cap * 0.09f));
        p.setColor(Math.round(0x80 * amount) << 24 | mix(rgb, 0xFFFFFF, 0.45f));
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.02f), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(t, p);
        p.setMaskFilter(null);
        cv.restore();
        if (bd > 0) {                                 // a fine light outline
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.6f, cap * 0.012f * bd));
            p.setColor(Math.round(0x80 * amount) << 24 | mix(rgb, 0xFFFFFF, 0.5f));
            cv.drawPath(t, p);
        }
    }

    /**
     * The time with its own colour for every character (GLASS for glass), one or more rows, in a bitmap of the
     * given size in dp at d pixels per dp.
     */
    static Bitmap drawTime(android.content.Context c, float wDp, float hDp, float d, String[] rows, int[][] tints, Bitmap liquid) {
        int bw = Math.max(1, Math.round(wDp * d)), bh = Math.max(1, Math.round(hDp * d));
        Bitmap bm = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        bm.setDensity(Math.round(d * 160));
        Canvas cv = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(bold(c));
        p.setTextSize(100);
        float widest = 0;
        RectF r = new RectF();
        for (String row : rows) {
            Path t = new Path();
            p.getTextPath(row, 0, row.length(), 0, 0, t);
            t.computeBounds(r, true);
            widest = Math.max(widest, r.width());
        }
        Path z = new Path();
        p.getTextPath("0", 0, 1, 0, 0, z);
        z.computeBounds(r, true);
        float cap = r.height(), gap = 0.16f;
        int n = rows.length;
        float rowH = bh * 0.90f / (n + gap * (n - 1));
        float scale = Math.min(bw * 0.94f / Math.max(1, widest), rowH / cap);
        p.setTextSize(100 * scale);
        float capPx = cap * scale, block = capPx * n + capPx * gap * (n - 1), top = (bh - block) / 2f;
        for (int i = 0; i < n; i++) {
            float base = top + capPx * (i + 1) + capPx * gap * i;
            float x = (bw - p.measureText(rows[i])) / 2f;
            for (int k = 0; k < rows[i].length(); k++) {
                Path ch = new Path();
                float at = x + p.measureText(rows[i], 0, k);
                p.getTextPath(rows[i], k, k + 1, at, base, ch);
                int tint = tints[i][k];
                glass(cv, ch, tint, tint == RED, capPx, base, liquid, bw, bh);
            }
        }
        return bm;
    }

    /** See-through frosted digits with a bright rim and a shine on top, like the OnePlus liquid glass clock. */
    private static void liquidGlass(Canvas cv, Path t, float cap, float base, Bitmap liquid, float bw, float bh) {
        float top = base - cap;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setColor(0x2E000000);                       // soft shadow under the glass
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.05f), BlurMaskFilter.Blur.NORMAL));
        cv.save();
        cv.translate(0, cap * 0.025f);
        cv.drawPath(t, p);
        cv.restore();
        p.setMaskFilter(null);

        cv.save();
        cv.clipPath(t);
        if (liquid != null) {                         // the wallpaper seen through the glass, blurred
            cv.drawBitmap(liquid, null, new RectF(0, 0, bw, bh), p);
            p.setShader(new android.graphics.LinearGradient(0, top, 0, base, 0x80FFFFFF, 0x40FFFFFF, android.graphics.Shader.TileMode.CLAMP));
        } else {                                      // milky glass that lets the wallpaper tint it
            p.setShader(new android.graphics.LinearGradient(0, top, 0, base, new int[]{0xB8FFFFFF, 0x8CF6F2F6, 0x99FFFFFF},
                    new float[]{0, 0.6f, 1}, android.graphics.Shader.TileMode.CLAMP));
        }
        cv.drawRect(0, top - cap, bw, base + cap, p);
        Float sh = SHADE.get();
        shade(cv, 0, top - cap * 0.1f, bw, base + cap * 0.3f, sh != null ? sh : 0f);
        // shine across the top, deeper at the bottom
        p.setShader(new android.graphics.LinearGradient(0, top, 0, top + cap * 0.45f, 0x66FFFFFF, 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP));
        cv.drawRect(0, top - cap, bw, top + cap * 0.45f, p);
        p.setShader(null);
        // a soft light band just inside every edge
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(cap * 0.07f * border());
        p.setColor(0x4DFFFFFF);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.03f), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(t, p);
        p.setMaskFilter(null);
        cv.restore();
        // the bright outline, strongest at the top
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(0.6f, cap * 0.012f * border()));
        p.setShader(new android.graphics.LinearGradient(0, top, 0, base, 0xE6FFFFFF, 0x59FFFFFF, android.graphics.Shader.TileMode.CLAMP));
        cv.drawPath(t, p);
    }
}
