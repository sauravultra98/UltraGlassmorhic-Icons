package com.sauravultra.ultraglassmorphic;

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

/** Draws clock digits as see-through glass: a soft shadow, a clear body, a bright top rim and a darker bottom edge. */
final class GlassText {
    private GlassText() {
    }

    static final int RED = 0xFFEB0029;   // OnePlus brand red
    static final int ICE = 0xFFE4F3FF;

    private static Typeface bold() {
        Typeface base = Typeface.create("sans-serif", Typeface.NORMAL);
        return Build.VERSION.SDK_INT >= 28 ? Typeface.create(base, 800, false) : Typeface.create(base, Typeface.BOLD);
    }

    /**
     * One or two rows of glass text in a bitmap of the given size (in dp, drawn at d pixels per dp).
     * Each row is split into a red part and an icy part.
     */
    static Bitmap draw(float wDp, float hDp, float d, String[] red, String[] ice) {
        int bw = Math.max(1, Math.round(wDp * d)), bh = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        b.setDensity(Math.round(d * 160));
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(bold());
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
            glass(cv, pr, RED, true, capPx, base);
            glass(cv, pi, ICE, false, capPx, base);
        }
        return b;
    }

    private static void glass(Canvas cv, Path t, int tint, boolean red, float cap, float base) {
        if (t.isEmpty()) {
            return;
        }
        float topY = base - cap;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // soft shadow under the glass
        p.setColor(red ? 0x4A5A0010 : 0x38102438);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.05f), BlurMaskFilter.Blur.NORMAL));
        cv.save();
        cv.translate(0, cap * 0.035f);
        cv.drawPath(t, p);
        cv.restore();
        p.setMaskFilter(null);

        // clear body: stronger at the top, thinner at the bottom so the wallpaper shows through
        int c = tint & 0xFFFFFF;
        p.setShader(new LinearGradient(0, topY, 0, base,
                red ? 0xFFF0062E : (0xF5 << 24) | c,
                red ? 0xFFCC0022 : (0xD6 << 24) | c, Shader.TileMode.CLAMP));
        cv.drawPath(t, p);
        p.setShader(null);

        cv.save();
        cv.clipPath(t);
        // darker band along the bottom edges gives the glass its thickness
        Path low = new Path(t);
        Path up = new Path(t);
        up.offset(0, -cap * 0.05f);
        low.op(up, Path.Op.DIFFERENCE);
        p.setColor(red ? 0x59600010 : 0x40284A6A);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.02f), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(low, p);
        // bright rim along the top edges
        Path high = new Path(t);
        Path down = new Path(t);
        down.offset(0, cap * 0.04f);
        high.op(down, Path.Op.DIFFERENCE);
        p.setColor(red ? 0x59FFFFFF : 0xE6FFFFFF);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.012f), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(high, p);
        p.setMaskFilter(null);
        // faint inner glow on every edge
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(cap * 0.05f);
        p.setColor(red ? 0x14FFFFFF : 0x40FFFFFF);
        p.setMaskFilter(new BlurMaskFilter(Math.max(1, cap * 0.03f), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(t, p);
        p.setMaskFilter(null);
        // soft shine over the upper part
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, topY, 0, topY + cap * 0.55f, red ? 0x1AFFFFFF : 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawPath(t, p);
        p.setShader(null);
        cv.restore();

        // thin crisp outline
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1, cap * 0.008f));
        p.setColor(red ? 0x26FFFFFF : 0x4DFFFFFF);
        cv.drawPath(t, p);
    }
}
