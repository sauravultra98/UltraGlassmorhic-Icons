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

    static Bitmap panel(Context c, int wDp, int hDp, int look) {
        float d = Math.min(2.5f, c.getResources().getDisplayMetrics().density);
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        int[] p = C[look];
        boolean slim = hDp < 90;

        RectF pane = new RectF(8 * d, (slim ? 9 : 14) * d, w - (slim ? 8 : 14) * d, h - 9 * d);
        float round = Math.min(28 * d, pane.height() / 2f);
        float r1 = slim ? pane.height() * 0.44f : Math.min(h * 0.27f, 44 * d);
        float x1 = w - r1 - 2 * d, y1 = r1 + 2 * d;
        float r2 = r1 * 0.66f, x2 = pane.left + (slim ? 70 : 34) * d, y2 = h - r2 - 2 * d;

        // vivid shapes, sharp where they stick out from behind the glass
        Paint o1 = orb(x1, y1, r1, p[2], p[3]), o2 = orb(x2, y2, r2, p[4], p[5]);
        cv.drawCircle(x1, y1, r1, o1);
        cv.drawCircle(x2, y2, r2, o2);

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

        // the same shapes blurred, seen through the glass
        Path clip = new Path();
        clip.addRoundRect(pane, round, round, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        BlurMaskFilter blur = new BlurMaskFilter(Math.max(1, 13 * d), BlurMaskFilter.Blur.NORMAL);
        o1.setMaskFilter(blur);
        o2.setMaskFilter(blur);
        cv.drawCircle(x1, y1, r1, o1);
        cv.drawCircle(x2, y2, r2, o2);
        cv.restore();

        Paint glass = new Paint(Paint.ANTI_ALIAS_FLAG);
        glass.setShader(new LinearGradient(pane.left, pane.top, pane.right, pane.bottom, p[0], p[1], Shader.TileMode.CLAMP));
        cv.drawRoundRect(pane, round, round, glass);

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
        return b;
    }

    private static Paint orb(float x, float y, float r, int a, int b) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(x - r * .7f, y - r * .7f, x + r * .7f, y + r * .7f, a, b, Shader.TileMode.CLAMP));
        return p;
    }
}
