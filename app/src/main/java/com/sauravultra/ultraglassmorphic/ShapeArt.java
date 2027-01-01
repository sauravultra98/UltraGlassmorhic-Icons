package com.sauravultra.ultraglassmorphic;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * The Shape widgets, drawn like the Glass Shapes icons: a vivid gradient object and a frosted,
 * see-through glass piece that comes from the object itself. Each theme draws the same object its own way.
 * Most objects are laid out on a 512 unit square, as the icon drawings are, then scaled to the widget.
 */
final class ShapeArt {

    static final String[] COLOR_NAMES = {"Auto", "Orange", "Blue", "Purple", "Green", "Pink", "Red", "Teal"};
    private static final int ORANGE = 0, BLUE = 1, PURPLE = 2, GREEN = 3, PINK = 4, RED = 5, TEAL = 6;
    private static final int[][] PAL = {
            {0xFFFFC25A, 0xFFFF8A12}, {0xFF4CC8FF, 0xFF2A63F0}, {0xFFB46CFF, 0xFF6A2BE0}, {0xFF4BF0A8, 0xFF12B868},
            {0xFFFF7AA6, 0xFFF2335E}, {0xFFFF6A6A, 0xFFE3262E}, {0xFF45E6E0, 0xFF0E9FB8}};
    /** The themes, in the order of WidgetArt.SHAPE_THEMES. */
    static final int SHAPE = 0, DUO = 1, MILK = 2, BLUR = 3;
    /** The choice for one widget: 0 follows the theme picked for all Shape widgets. */
    static final String[] THEME_CHOICES = {"Same as all", "Shape Glass", "Duo Glass", "Milk Glass", "Frost Blur"};
    private static final int WHITE = 0xFFFFFFFF;

    private final Context c;
    private final int kind, theme, sheet;
    private final WidgetArt.Tune t;
    private final Typeface bold, med, reg;
    private int a, b;                                 // the two colours of the gradient, light and deep

    private ShapeArt(Context c, int kind) {
        this.c = c;
        this.kind = kind;
        theme = theme(c, kind);
        sheet = kind == Widgets.SHAPE_SEARCH ? 0 : Widgets.clockBg(c, kind);
        t = WidgetArt.tune(c, kind);
        Typeface bt = Typeface.DEFAULT_BOLD;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                bt = c.getResources().getFont(R.font.clock_bold);
            } catch (Exception ignored) {
                // keep the system bold
            }
        }
        bold = bt;
        med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        reg = Typeface.create("sans-serif", Typeface.NORMAL);
        setPal(BLUE);
    }

    static int theme(Context c, int kind) {
        int own = Weather.prefs(c).getInt(Widgets.key(Widgets.ADJ_SHAPE_THEME, kind), 0);
        if (own > 0 && own < THEME_CHOICES.length) {
            return own - 1;
        }
        return globalTheme(c);
    }

    static int globalTheme(Context c) {
        return Math.max(0, Math.min(WidgetArt.SHAPE_THEMES.length - 1, Weather.prefs(c).getInt("shape_theme", 0)));
    }

    static int colorChoice(Context c, int kind) {
        return Math.max(0, Math.min(COLOR_NAMES.length - 1, Weather.prefs(c).getInt(Widgets.key(Widgets.ADJ_SHAPE_COLOR, kind), 0)));
    }

    /** The colour picked in the app, or the widget's own when it is on Auto. */
    private void setPal(int auto) {
        int ch = colorChoice(c, kind);
        int[] p = PAL[ch > 0 ? ch - 1 : auto];
        a = p[0];
        b = p[1];
    }

    static Bitmap draw(Context c, int kind, int wDp, int hDp) {
        float d = Math.min(2.75f, c.getResources().getDisplayMetrics().density);
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        ShapeArt s = new ShapeArt(c, kind);
        if (s.sheet > 0) {                            // an optional sheet of glass behind, as the glass clocks have
            Bitmap back = WidgetArt.clockPanel(c, wDp, hDp, kind, s.sheet - 1);
            cv.drawBitmap(back, null, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        }
        cv.scale(d, d);                               // from here on, dp
        float m = s.sheet > 0 ? 16 : 4;
        float x = m, y = m, iw = Math.max(10, wDp - 2 * m), ih = Math.max(10, hDp - 2 * m);
        if (kind == Widgets.SHAPE_CLOCK) {
            s.clock(cv, x, y, iw, ih);
        } else if (kind == Widgets.SHAPE_DIGITAL) {
            s.digital(cv, x, y, iw, ih);
        } else if (kind == Widgets.SHAPE_WEATHER) {
            s.weather(cv, x, y, iw, ih);
        } else if (kind == Widgets.SHAPE_CALENDAR) {
            s.calendar(cv, x, y, iw, ih);
        } else if (kind == Widgets.SHAPE_SEARCH) {
            s.search(cv, wDp, hDp);
        } else {
            s.battery(cv, x, y, iw, ih);
        }
        return bmp;
    }

    // ---------------------------------------------------------------- the widgets

    private void clock(Canvas cv, float x, float y, float w, float h) {
        setPal(BLUE);
        enter(cv, x, y, w, h, 512, 512);
        Path body = circle(256, 284, 178);
        Path parts = union(rot(rrc(134, 112, 120, 64, 32), -38, 134, 112), rot(rrc(378, 112, 120, 64, 32), 38, 378, 112),
                rot(rrc(150, 458, 34, 70, 17), 35, 150, 458), rot(rrc(362, 458, 34, 70, 17), -35, 362, 458),
                rrc(256, 88, 64, 30, 12), rrc(256, 104, 22, 26, 6));
        Path back = union(body, parts);
        Path face = circle(256, 284, 140);
        // Duo: a glass copy of the face shifted down right; Milk and Frost: a milky body, the vivid bells and feet reaching out
        obj(cv, back, face, 1, move(face, 44, 44), body, parts);

        int ink = b;
        for (int i = 0; i < 12; i++) {
            boolean major = i % 3 == 0;
            float ang = i * 30 - 90;
            line(cv, 256, 284, major ? 98 : 108, 124, ang, major ? 16 : 10, alpha(ink, major ? 0.95f : 0.75f));
        }
        Calendar now = Calendar.getInstance();
        int hr = now.get(Calendar.HOUR), mn = now.get(Calendar.MINUTE);
        String day = new SimpleDateFormat("EEE d", Locale.getDefault()).format(now.getTime()).toUpperCase(Locale.getDefault());
        Paint dp = textPaint(fit(day, 30, med, 150), med, alpha(ink, 0.85f));
        dp.setTextAlign(Paint.Align.CENTER);
        cv.drawText(day, 256, 366, dp);
        hand(cv, 256, 284, (hr + mn / 60f) * 30 - 90, 76, 22, mix(b, 0xFF000000, 0.25f));
        hand(cv, 256, 284, mn * 6 - 90, 114, 13, ink);
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(WHITE);
        cv.drawCircle(256, 284, 17, dot);
        dot.setStyle(Paint.Style.STROKE);
        dot.setStrokeWidth(8);
        dot.setColor(ink);
        cv.drawCircle(256, 284, 17, dot);
        cv.restore();
    }

    private void digital(Canvas cv, float x, float y, float w, float h) {
        setPal(PURPLE);
        Calendar now = Calendar.getInstance();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(c);
        String time = new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", Locale.getDefault()).format(now.getTime());
        String ampm = h24 ? null : new SimpleDateFormat("a", Locale.US).format(now.getTime()).toUpperCase(Locale.US);
        String date = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now.getTime());
        // measure the real outline of the digits at size 100, then scale so the digits, the band and the date all fit
        float pad = 8;
        RectF r0 = bounds(textPath(time, 0, 0, 100, bold, -1));
        float aw0 = ampm != null ? width(ampm, 24, bold) + 6 : 0;
        float ds = Math.max(9, Math.min(20, h * 0.12f)), dateH = ds * 1.8f;
        float k = Math.max(0.05f, Math.min((w - 2 * pad) / (r0.width() + aw0), (h - 2 * pad - dateH) / (r0.height() * 1.12f)));
        float size = 100 * k, blockW = (r0.width() + aw0) * k, blockH = r0.height() * k + dateH;
        float left = x + (w - blockW) / 2f - r0.left * k, top = y + (h - blockH) / 2f + r0.height() * k * 0.04f;
        float base = top - r0.top * k;
        Path digits = textPath(time, left, base, size, bold, -1);
        RectF db = bounds(digits);
        // the glass band spans just the digits, tilted a little, its round ends inside them
        float bh = db.height() * 0.30f, cx = db.centerX(), cy = db.top + db.height() * 0.60f;
        Path band = rot(rrc(cx, cy, db.width() * 0.98f, bh, bh / 2f), -4, cx, cy);
        float u = db.height() / 300f;
        obj(cv, digits, band, u, move(band, 0, db.height() * 0.22f), digits, band);
        if (ampm != null) {
            gradText(cv, ampm, db.right + 6 * k, db.top + 24 * k * 0.74f, 24 * k, bold, -1);
        }
        gradText(cv, date, x + w / 2f, db.bottom + ds * 1.45f, fit(date, ds, med, w - 2 * pad), med, 0);
    }

    private void weather(Canvas cv, float x, float y, float w, float h) {
        Weather.Now n = Weather.read(c);
        int j = 2;
        for (int i = 0; n != null && i < Widgets.WX.length; i++) {
            if (Widgets.WX[i] == n.icon) {
                j = i;
            }
        }
        int[] auto = {ORANGE, PURPLE, ORANGE, PURPLE, BLUE, ORANGE, BLUE, ORANGE, TEAL};
        setPal(auto[j]);
        String temp = n != null ? n.temp + "\u00B0" : "--\u00B0";
        String cond = n != null ? n.text : Weather.hasCity(c) ? "Loading" : "Tap to set city";
        String place = n != null && n.city != null ? n.city : "";
        boolean today = n != null && !n.days.isEmpty();
        String range = today ? "H " + n.days.get(0).high + "\u00B0   L " + n.days.get(0).low + "\u00B0" : "";
        if (w / h >= 1.45f) {                         // the object at the left, the weather beside it
            enter(cv, x, y, h, h, 512, 512);
            weatherObject(cv, j);
            cv.restore();
            float tx = x + h * 1.04f, room = Math.max(10, x + w - tx);
            float ls = Math.max(8, h * 0.105f);
            gradText(cv, temp, tx, y + h * 0.46f, fit(temp, h * 0.40f, bold, room), bold, -1);
            label(cv, cond, tx, y + h * 0.46f + ls * 1.7f, fit(cond, ls * 1.05f, med, room), med, -1, true);
            label(cv, place, tx, y + h * 0.46f + ls * 3.1f, fit(place, ls * 0.95f, reg, room), reg, -1, false);
            label(cv, range, tx, y + h * 0.46f + ls * 4.4f, fit(range, ls * 0.9f, reg, room), reg, -1, false);
        } else {                                      // the object on top, the temperature and place under it
            float os = Math.min(w, h * 0.64f);
            enter(cv, x + (w - os) / 2f, y, os, os, 512, 512);
            weatherObject(cv, j);
            cv.restore();
            float ts = fit(temp, h * 0.21f, bold, w * 0.9f), ls = Math.max(8, h * 0.085f);
            float tb = y + os + ts * 0.74f;
            gradText(cv, temp, x + w / 2f, tb, ts, bold, 0);
            String under = place.isEmpty() ? cond : place;
            label(cv, under, x + w / 2f, tb + ls * 1.45f, fit(under, ls, med, w * 0.94f), med, 0, true);
        }
    }

    /** The weather as an object: a vivid sun, moon, cloud or bolt with a glass cloud, drops, flakes or fog over it. */
    private void weatherObject(Canvas cv, int j) {
        Path sun = circle(300, 210, 100);
        for (int i = 0; i < 8; i++) {
            sun = union(sun, rot(rrc(300, 210 - 150, 26, 48, 13), i * 45, 300, 210));
        }
        Path moon = new Path();
        moon.op(circle(290, 210, 130), circle(352, 160, 110), Path.Op.DIFFERENCE);
        Path back, front, duo = null, big = null, small = null;
        switch (j) {
            case 0:
                back = sun;
                front = cloud(36, 214, 300);
                break;
            case 1:
                back = moon;
                front = cloud(40, 236, 270);
                break;
            case 3:
                back = moon;
                front = cloud(24, 176, 380);
                break;
            case 4:
                back = cloud(170, 56, 310);
                front = cloud(24, 176, 380);
                break;
            case 5:
                back = sun;
                front = union(rrc(236, 330, 392, 50, 25), rrc(276, 404, 352, 50, 25));
                break;
            case 6:
                back = cloud(56, 24, 400);
                front = union(drop(160, 404, 32), drop(262, 444, 36), drop(364, 404, 32));
                duo = union(move(cloud(56, 24, 400), 28, 40), front);
                big = back;                           // a milky cloud, the vivid drops falling out of it
                small = front;
                break;
            case 7: {
                Path bolt = poly(298, 44, 124, 284, 238, 284, 210, 468, 392, 216, 276, 216);
                Matrix mx = new Matrix();
                mx.setScale(0.85f, 0.85f, 256, 256);
                mx.postTranslate(0, 44);
                bolt.transform(mx);
                back = bolt;
                front = cloud(56, 24, 400);
                break;
            }
            case 8:
                back = cloud(56, 24, 400);
                front = union(star(160, 410, 40, 17, 6), star(262, 448, 44, 18, 6), star(364, 410, 40, 17, 6));
                duo = union(move(cloud(56, 24, 400), 28, 40), front);
                big = back;
                small = front;
                break;
            default:
                back = sun;
                front = cloud(24, 176, 380);
                break;
        }
        // otherwise Duo moves the glass cloud a little in front of the sun, and Milk and Frost make the cloud
        // of milk or frost with the vivid sun, moon or bolt glowing through it and reaching out round it
        obj(cv, back, front, 1, duo, big, small);
    }

    private void calendar(Canvas cv, float x, float y, float w, float h) {
        setPal(RED);
        enter(cv, x, y, w, h, 512, 512);
        Path body = union(rr(64, 100, 384, 372, 64), rrc(164, 96, 44, 96, 22), rrc(348, 96, 44, 96, 22));
        Path cut = poly(322, 456, 426, 456, 426, 352);
        Path page = new Path();
        page.op(rr(100, 184, 312, 260, 34), cut, Path.Op.DIFFERENCE);
        Path under = rot(rr(112, 178, 300, 250, 30), 4, 112, 428);
        Path pages = union(under, page);
        Path slab = rr(64, 100, 384, 372, 64);
        Path rings = union(rrc(164, 96, 44, 96, 22), rrc(348, 96, 44, 96, 22), rr(80, 112, 352, 64, 30));
        // Duo: the glass pages lifted off the body; Milk and Frost: a milky body with the vivid rings and header through it
        obj(cv, body, pages, 1, rot(move(pages, 16, -16), -4, 256, 310), slab, rings);

        Calendar now = Calendar.getInstance();
        Locale here = Locale.getDefault();
        String wd = new SimpleDateFormat("EEEE", here).format(now.getTime()).toUpperCase(here);
        String day = String.valueOf(now.get(Calendar.DAY_OF_MONTH));
        String month = new SimpleDateFormat("MMMM", here).format(now.getTime()).toUpperCase(here);
        Paint wp = textPaint(fit(wd, 52, bold, 300), bold, light());
        wp.setTextAlign(Paint.Align.CENTER);
        if (theme == SHAPE || theme == DUO) {
            wp.setShadowLayer(6, 0, 2, alpha(b, 0.6f));
        }
        cv.drawText(wd, 256, 162, wp);
        gradText(cv, day, 250, 384, fit(day, 178, bold, 270), bold, 0);
        Paint mp = textPaint(fit(month, 32, med, 190), med, alpha(b, 0.88f));
        mp.setTextAlign(Paint.Align.CENTER);
        cv.drawText(month, 236, 428, mp);

        // the page corner turning over
        Path curl = poly(332, 444, 412, 364, 344, 376);
        shadowPath(cv, curl, b, 0.35f, -4, 6, 8);
        Paint cp = new Paint(Paint.ANTI_ALIAS_FLAG);
        cp.setShader(new LinearGradient(344, 376, 380, 412, alpha(WHITE, 0.95f), alpha(WHITE, 0.65f), Shader.TileMode.CLAMP));
        cv.drawPath(curl, cp);
        rim(cv, curl, 1);
        cv.restore();
    }

    private void search(Canvas cv, float W, float H) {
        RectF pill = new RectF(4, 4, W - 4, H - 4);
        float ph = pill.height();
        float r = Math.max(6, ph / 2f * t.radius);
        pill(cv, pill, r);
        float os = ph * 0.78f;

        setPal(BLUE);                                 // the magnifier: a vivid ring and handle, the lens is the glass
        float lx = pill.left + ph * 0.22f;
        enter(cv, lx, pill.top + (ph - os) / 2f, os, os, 512, 512);
        Path back = union(ring(216, 216, 170, 118), rot(rrc(216, 452, 80, 200, 40), -45, 216, 216));
        obj(cv, back, circle(216, 216, 128), 1, circle(252, 252, 128), null, null);
        Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glint.setStyle(Paint.Style.STROKE);
        glint.setStrokeCap(Paint.Cap.ROUND);
        glint.setStrokeWidth(16);
        glint.setColor(alpha(light(), 0.85f));
        cv.drawArc(new RectF(216 - 84, 216 - 84, 216 + 84, 216 + 84), 195, 60, false, glint);
        cv.restore();

        setPal(PINK);                                 // the mic: a vivid core and stand inside a glass capsule
        float mx = pill.right - ph * 0.22f - os;
        enter(cv, mx, pill.top + (ph - os) / 2f, os, os, 512, 512);
        Path mic = union(rr(212, 92, 88, 180, 44), arcband(256, 236, 118, 146, 0, 180), rr(242, 376, 28, 62, 14), rr(170, 426, 172, 32, 16));
        obj(cv, mic, rr(176, 52, 160, 264, 80), 1, rr(204, 80, 160, 264, 80), null, null);
        for (int i = 0; i < 3; i++) {
            line(cv, 222, 140 + i * 44, 290, 140 + i * 44, 12, alpha(light(), 0.85f));
        }
        cv.restore();

        setPal(BLUE);
        String hint = c.getString(R.string.search_hint);
        float hx = lx + os + ph * 0.14f, room = mx - 8 - hx;
        if (room > 24) {
            float hs = fit(hint, ph * 0.30f, med, room);
            int col = theme == MILK ? 0xFF4A5068 : theme == BLUR ? mix(b, 0xFF000000, 0.35f) : 0xF2FFFFFF;
            Paint hp = textPaint(hs, med, col);
            if (theme == SHAPE || theme == DUO) {
                hp.setShadowLayer(Math.max(1.5f, hs * 0.12f), 0, hs * 0.05f, 0x59000000);
            }
            cv.drawText(hint, hx, pill.centerY() + hs * 0.36f, hp);
        }
    }

    /** The search bar itself, in the material of the theme. */
    private void pill(Canvas cv, RectF r, float rad) {
        float f = Math.min(2f, t.frost);
        Path p = new Path();
        p.addRoundRect(r, rad, rad, Path.Direction.CW);
        shadowPath(cv, p, 0xFF000000, 0.18f, 0, 4, 10);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (theme == MILK) {
            fill.setShader(new LinearGradient(0, r.top, 0, r.bottom, alpha(WHITE, 0.62f + 0.18f * f), alpha(0xFFEEF0F6, 0.50f + 0.18f * f), Shader.TileMode.CLAMP));
            cv.drawPath(p, fill);
            glow(cv, p, r.height() * 0.22f, r.height() * 0.08f, 0.9f);
            return;
        }
        if (theme == BLUR) {
            setPal(BLUE);
            int tint = mix(a, WHITE, 0.82f);
            fill.setShader(new LinearGradient(0, r.top, 0, r.bottom, alpha(tint, 0.55f + 0.2f * f), alpha(tint, 0.35f + 0.2f * f), Shader.TileMode.CLAMP));
            cv.drawPath(p, fill);
            softEdge(cv, p, 2.2f, 1.2f);
            return;
        }
        fill.setShader(new LinearGradient(r.left, r.top, r.right * 0.6f, r.bottom, alpha(WHITE, 0.42f * f), alpha(WHITE, 0.26f * f), Shader.TileMode.CLAMP));
        cv.drawPath(p, fill);
        fill.setShader(new LinearGradient(0, r.top, 0, r.centerY(), alpha(WHITE, 0.18f * Math.min(1f, f)), 0x00FFFFFF, Shader.TileMode.CLAMP));
        cv.drawPath(p, fill);
        if (t.inner > 0) {
            glow(cv, p, 6 * t.inner, 3, 0.45f);
        }
        if (t.border > 0) {
            Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
            rp.setStyle(Paint.Style.STROKE);
            rp.setStrokeWidth(1.4f * t.border);
            rp.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                    new int[]{alpha(WHITE, 0.95f), alpha(WHITE, 0.35f), alpha(WHITE, 0.8f)}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
            cv.drawPath(p, rp);
        }
    }

    private void battery(Canvas cv, float x, float y, float w, float h) {
        int level = -1;
        boolean charging = false;
        try {                                        // the last battery broadcast; reading it needs no permission
            Intent i = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int lv = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                level = lv >= 0 && sc > 0 ? Math.round(lv * 100f / sc) : -1;
                int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
                        || i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            }
        } catch (Exception ignored) {
            // shown as unknown
        }
        int shown = Math.max(0, Math.min(100, level));
        setPal(level < 0 ? GREEN : shown <= 20 ? RED : shown <= 50 ? ORANGE : GREEN);
        float vw = w / h >= 1.3f ? 768 : 512;
        enter(cv, x, y, w, h, vw, 512);
        Path casing = rr(48, 100, 184, 360, 52);
        Path cap = rr(100, 60, 80, 52, 16);
        float fh = level < 0 ? 0 : Math.max(shown > 0 ? 24 : 0, 304 * shown / 100f);
        Path cells = new Path();
        if (fh > 0) {
            Path box = new Path();
            box.addRect(74, 432 - fh, 206, 432, Path.Direction.CW);
            cells.op(rr(74, 128, 132, 304, 30), box, Path.Op.INTERSECT);
        }
        Path back = union(cap, cells);
        obj(cv, back, casing, 1, move(casing, 20, 18), casing, back);
        if (charging) {
            Path bolt = poly(156, 188, 104, 300, 142, 300, 128, 392, 186, 272, 148, 272);
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bp.setColor(light());
            bp.setShadowLayer(8, 0, 3, alpha(b, 0.6f));
            cv.drawPath(bolt, bp);
        }
        String pct = level < 0 ? "--%" : shown + "%";
        float room = vw - 24 - 262;
        gradText(cv, pct, 262, 300, fit(pct, 124, bold, room), bold, -1);
        String what = charging ? "Charging" : "Battery";
        label(cv, what, 266, 362, fit(what, 40, med, room), med, -1, true);
        cv.restore();
    }

    // ---------------------------------------------------------------- the themes

    /**
     * Draws one object in the theme. back: the vivid shape; front: its glass piece.
     * duo: the Duo Glass piece, a glass copy of part of the object laid over it, offset (front moved down right unless given).
     * big, small: for Milk Glass and Frost Blur, the part made of milk or frost and the vivid part of the object that
     * glows through it or reaches out of it (front and back unless given). Every piece comes from the object itself.
     */
    private void obj(Canvas cv, Path back, Path front, float u, Path duo, Path big, Path small) {
        if (theme == DUO) {
            RectF box = bounds(union(back, front));
            vivid(cv, back, u);
            glass(cv, duo != null ? duo : move(front, box.width() * 0.10f, box.height() * 0.10f), back, u);
        } else if (theme == MILK) {
            milk(cv, big != null ? big : front, small != null ? small : back, u);
        } else if (theme == BLUR) {
            frostBlur(cv, big != null ? big : front, small != null ? small : back, u);
        } else {
            vivid(cv, back, u);
            glass(cv, front, back, u);
        }
    }

    private void vivid(Canvas cv, Path p, float u) {
        shadowPath(cv, p, b, 0.38f, 0, 16 * u, 14 * u);
        fill(cv, p, bounds(p));
    }

    /** Shape Glass: see-through white glass with the vivid shape blurred behind it, a shine, a light rim. */
    private void glass(Canvas cv, Path front, Path back, float u) {
        float f = Math.min(2f, t.frost), k = Math.min(1f, f);
        RectF fb = bounds(front);
        fb.inset(-6 * u, -6 * u);
        shadowPath(cv, front, b, 0.30f, 6 * u, 14 * u, 9 * u);
        cv.save();
        cv.clipPath(front);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(alpha(WHITE, 0.55f * f));
        cv.drawRect(fb, p);
        if (back != null && !back.isEmpty()) {
            Paint bl = new Paint(Paint.ANTI_ALIAS_FLAG);
            bl.setShader(grad(bounds(back)));
            bl.setAlpha(217);
            bl.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 16 * u), BlurMaskFilter.Blur.NORMAL));
            cv.drawPath(back, bl);
        }
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setShader(new LinearGradient(0, fb.top, 0, fb.bottom,
                new int[]{alpha(WHITE, 0.75f * k), alpha(WHITE, 0.35f * k), alpha(WHITE, 0.22f * k)}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP));
        cv.drawRect(fb, sh);
        cv.restore();
        rim(cv, front, u);
    }

    /** Milk Glass: a milky white body with a soft shine inside its edge; the vivid piece sits behind it. */
    private void milk(Canvas cv, Path big, Path small, float u) {
        float f = Math.min(2f, t.frost);
        shadowPath(cv, small, b, 0.30f, 0, 14 * u, 14 * u);
        fill(cv, small, bounds(small));
        shadowPath(cv, big, 0xFF7A8299, 0.16f, 0, 16 * u, 14 * u);
        RectF bb = bounds(big);
        bb.inset(-8 * u, -8 * u);
        cv.save();
        cv.clipPath(big);
        Paint bl = new Paint(Paint.ANTI_ALIAS_FLAG);
        bl.setShader(grad(bounds(small)));
        bl.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 24 * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(small, bl);
        Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG);
        float m = Math.min(1.35f, 0.55f + 0.45f * f);
        mp.setShader(new LinearGradient(0, bb.top, 0, bb.bottom, alpha(WHITE, 0.66f * m), alpha(0xFFEEF0F6, 0.52f * m), Shader.TileMode.CLAMP));
        cv.drawRect(bb, mp);
        glow(cv, big, 22 * u, 7 * u, 0.95f);
        cv.restore();
    }

    /** Frost Blur: a big frosted shape tinted with the colour, the vivid piece behind it heavily blurred, no hard rim. */
    private void frostBlur(Canvas cv, Path big, Path small, float u) {
        float f = Math.min(2f, t.frost);
        int tint = mix(a, WHITE, 0.82f);
        shadowPath(cv, small, b, 0.30f, 0, 12 * u, 12 * u);
        fill(cv, small, bounds(small));
        shadowPath(cv, big, b, 0.12f, 0, 12 * u, 12 * u);
        RectF bb = bounds(big);
        bb.inset(-8 * u, -8 * u);
        cv.save();
        cv.clipPath(big);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(alpha(tint, Math.min(1f, 0.6f + 0.3f * f)));
        cv.drawRect(bb, tp);
        Paint bl = new Paint(Paint.ANTI_ALIAS_FLAG);
        bl.setShader(grad(bounds(small)));
        bl.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, 28 * u), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(small, bl);
        Paint veil = new Paint(Paint.ANTI_ALIAS_FLAG);
        veil.setShader(new LinearGradient(0, bb.top, 0, bb.bottom, alpha(WHITE, 0.45f), alpha(tint, 0.2f), Shader.TileMode.CLAMP));
        cv.drawRect(bb, veil);
        cv.restore();
        softEdge(cv, big, 5 * u, 2.5f * u);
    }

    /** The thin light rim of a glass piece. */
    private void rim(Canvas cv, Path p, float u) {
        if (t.border <= 0) {
            return;
        }
        RectF r = bounds(p);
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setStyle(Paint.Style.STROKE);
        rp.setStrokeWidth(4 * u * t.border);
        rp.setStrokeJoin(Paint.Join.ROUND);
        rp.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                new int[]{alpha(WHITE, 0.95f), alpha(WHITE, 0.35f), alpha(WHITE, 0.8f)}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        cv.drawPath(p, rp);
    }

    /** A soft white glow along the edge; clipped to the shape by the caller, so it sits just inside. */
    private void glow(Canvas cv, Path p, float width, float blur, float alpha) {
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setStyle(Paint.Style.STROKE);
        g.setStrokeWidth(width);
        g.setColor(alpha(WHITE, alpha));
        g.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, blur), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(p, g);
    }

    /** The blurred light outline Frost Blur has instead of a rim. */
    private void softEdge(Canvas cv, Path p, float width, float blur) {
        Paint e = new Paint(Paint.ANTI_ALIAS_FLAG);
        e.setStyle(Paint.Style.STROKE);
        e.setStrokeWidth(width * Math.max(0.2f, Math.min(2f, t.border)));
        e.setColor(alpha(WHITE, 0.8f));
        e.setMaskFilter(new BlurMaskFilter(Math.max(0.5f, blur), BlurMaskFilter.Blur.NORMAL));
        cv.drawPath(p, e);
    }

    private void shadowPath(Canvas cv, Path p, int color, float strength, float dx, float dy, float blur) {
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

    private Shader grad(RectF r) {
        return new LinearGradient(r.left, r.top, r.left + r.width() * 0.55f, r.bottom, a, b, Shader.TileMode.CLAMP);
    }

    private void fill(Canvas cv, Path p, RectF r) {
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        f.setShader(grad(r));
        cv.drawPath(p, f);
    }

    /** Light details (glints, bolts): white on vivid, the deep colour on the pale milk and frost. */
    private int light() {
        return theme == MILK || theme == BLUR ? b : WHITE;
    }

    // ---------------------------------------------------------------- details

    private void line(Canvas cv, float cx, float cy, float r0, float r1, float deg, float width, int color) {
        double t0 = Math.toRadians(deg);
        float cs = (float) Math.cos(t0), sn = (float) Math.sin(t0);
        line(cv, cx + r0 * cs, cy + r0 * sn, cx + r1 * cs, cy + r1 * sn, width, color);
    }

    private void line(Canvas cv, float x0, float y0, float x1, float y1, float width, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width + 8);                 // a faint light halo keeps it readable on the vivid parts
        p.setColor(alpha(WHITE, 0.35f));
        cv.drawLine(x0, y0, x1, y1, p);
        p.setStrokeWidth(width);
        p.setColor(color);
        cv.drawLine(x0, y0, x1, y1, p);
    }

    private void hand(Canvas cv, float cx, float cy, float deg, float len, float width, int color) {
        double t0 = Math.toRadians(deg);
        float cs = (float) Math.cos(t0), sn = (float) Math.sin(t0);
        float x0 = cx - 18 * cs, y0 = cy - 18 * sn, x1 = cx + len * cs, y1 = cy + len * sn;
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeWidth(width);
        s.setColor(0x40000000);
        s.setMaskFilter(new BlurMaskFilter(6, BlurMaskFilter.Blur.NORMAL));
        cv.drawLine(x0 + 3, y0 + 5, x1 + 3, y1 + 5, s);
        line(cv, x0, y0, x1, y1, width, color);
    }

    /** Text filled with the vivid gradient and a soft shadow, readable on dark and light wallpapers. */
    private void gradText(Canvas cv, String s, float x, float base, float size, Typeface tf, int align) {
        if (s == null || s.isEmpty()) {
            return;
        }
        Path p = textPath(s, x, base, size, tf, align);
        shadowPath(cv, p, b, 0.35f, 0, size * 0.05f, size * 0.06f);
        fill(cv, p, bounds(p));
    }

    /** Plain text: white with a shadow, or dark on the milky sheet. */
    private void label(Canvas cv, String s, float x, float base, float size, Typeface tf, int align, boolean strong) {
        if (s == null || s.isEmpty()) {
            return;
        }
        boolean dark = sheet == 2;
        Paint p = textPaint(size, tf, dark ? (strong ? 0xF22A2F45 : 0xC02A2F45) : (strong ? 0xFFFFFFFF : 0xE6FFFFFF));
        p.setTextAlign(align < 0 ? Paint.Align.LEFT : align > 0 ? Paint.Align.RIGHT : Paint.Align.CENTER);
        if (!dark) {
            p.setShadowLayer(Math.max(1.5f, size * 0.12f), 0, size * 0.05f, 0x59000000);
        }
        cv.drawText(s, x, base, p);
    }

    private Paint textPaint(float size, Typeface tf, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    private Path textPath(String s, float x, float base, float size, Typeface tf, int align) {
        Paint p = textPaint(size, tf, WHITE);
        float w = p.measureText(s);
        float sx = align == 0 ? x - w / 2f : align > 0 ? x - w : x;
        Path path = new Path();
        p.getTextPath(s, 0, s.length(), sx, base, path);
        return path;
    }

    private float width(String s, float size, Typeface tf) {
        return textPaint(size, tf, WHITE).measureText(s);
    }

    /** The text size that keeps s within room, never above size. */
    private float fit(String s, float size, Typeface tf, float room) {
        if (s == null || s.isEmpty()) {
            return size;
        }
        float w = width(s, size, tf);
        return w <= room || w <= 0 ? size : Math.max(6, size * room / w);
    }

    /** Lays out a vw x vh drawing in the middle of the box; call cv.restore() after. */
    private static void enter(Canvas cv, float x, float y, float w, float h, float vw, float vh) {
        float s = Math.min(w / vw, h / vh);
        cv.save();
        cv.translate(x + (w - vw * s) / 2f, y + (h - vh * s) / 2f);
        cv.scale(s, s);
    }

    // ---------------------------------------------------------------- shapes

    private static Path rr(float x, float y, float w, float h, float r) {
        Path p = new Path();
        p.addRoundRect(new RectF(x, y, x + w, y + h), r, r, Path.Direction.CW);
        return p;
    }

    private static Path rrc(float cx, float cy, float w, float h, float r) {
        return rr(cx - w / 2f, cy - h / 2f, w, h, r);
    }

    private static Path circle(float cx, float cy, float r) {
        Path p = new Path();
        p.addCircle(cx, cy, r, Path.Direction.CW);
        return p;
    }

    private static Path ring(float cx, float cy, float ro, float ri) {
        Path p = new Path();
        p.addCircle(cx, cy, ro, Path.Direction.CW);
        p.addCircle(cx, cy, ri, Path.Direction.CW);
        p.setFillType(Path.FillType.EVEN_ODD);
        return p;
    }

    private static Path rot(Path src, float deg, float px, float py) {
        Path p = new Path(src);
        Matrix m = new Matrix();
        m.setRotate(deg, px, py);
        p.transform(m);
        return p;
    }

    private static Path move(Path src, float dx, float dy) {
        Path p = new Path(src);
        p.offset(dx, dy);
        return p;
    }

    private static Path poly(float... xy) {
        Path p = new Path();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 1 < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        p.close();
        return p;
    }

    /** One outline for several shapes, so a rim never shows the joins. */
    private static Path union(Path... ps) {
        Path r = new Path();
        for (Path p : ps) {
            if (p != null && !p.isEmpty()) {
                r.op(p, Path.Op.UNION);
            }
        }
        return r;
    }

    private static RectF bounds(Path p) {
        RectF r = new RectF();
        p.computeBounds(r, true);
        if (r.width() <= 0 || r.height() <= 0) {
            r.set(r.left, r.top, r.left + 1, r.top + 1);
        }
        return r;
    }

    /** The cloud of the icon drawings, s wide, its top left near x, y. */
    private static Path cloud(float x, float y, float s) {
        float k = s / 200f;
        Path bottom = new Path();
        bottom.addRoundRect(new RectF(x + 16 * k, y + 80 * k, x + 198 * k, y + 128 * k),
                new float[]{0, 0, 0, 0, 29 * k, 29 * k, 29 * k, 29 * k}, Path.Direction.CW);
        return union(circle(x + 62 * k, y + 70 * k, 46 * k), circle(x + 118 * k, y + 53 * k, 58 * k),
                circle(x + 160 * k, y + 84 * k, 38 * k), bottom);
    }

    private static Path drop(float cx, float cy, float r) {
        Path p = new Path();
        p.moveTo(cx, cy - 2.1f * r);
        p.quadTo(cx + r * 1.05f, cy - 0.75f * r, cx + r, cy);
        p.arcTo(new RectF(cx - r, cy - r, cx + r, cy + r), 0, 180);
        p.quadTo(cx - r * 1.05f, cy - 0.75f * r, cx, cy - 2.1f * r);
        p.close();
        return p;
    }

    private static Path star(float cx, float cy, float ro, float ri, int n) {
        Path p = new Path();
        for (int i = 0; i < n * 2; i++) {
            float r = i % 2 == 0 ? ro : ri;
            double ang = Math.toRadians(-90 + 180.0 * i / n);
            float px = cx + r * (float) Math.cos(ang), py = cy + r * (float) Math.sin(ang);
            if (i == 0) {
                p.moveTo(px, py);
            } else {
                p.lineTo(px, py);
            }
        }
        p.close();
        return p;
    }

    /** A thick arc with round ends; degrees, clockwise on screen, 0 = right. */
    private static Path arcband(float cx, float cy, float r1, float r2, float a0, float a1) {
        float sweep = a1 - a0, w = (r2 - r1) / 2f, rm = (r1 + r2) / 2f;
        double s0 = Math.toRadians(a0), s1 = Math.toRadians(a1);
        float ex = cx + rm * (float) Math.cos(s1), ey = cy + rm * (float) Math.sin(s1);
        float sx = cx + rm * (float) Math.cos(s0), sy = cy + rm * (float) Math.sin(s0);
        Path p = new Path();
        p.arcTo(new RectF(cx - r2, cy - r2, cx + r2, cy + r2), a0, sweep, true);
        p.arcTo(new RectF(ex - w, ey - w, ex + w, ey + w), a1, 180);
        p.arcTo(new RectF(cx - r1, cy - r1, cx + r1, cy + r1), a1, -sweep);
        p.arcTo(new RectF(sx - w, sy - w, sx + w, sy + w), a0 + 180, 180);
        p.close();
        return p;
    }

    // ---------------------------------------------------------------- colour

    private static int alpha(int color, float f) {
        return (Math.round(255 * Math.max(0f, Math.min(1f, f))) << 24) | (color & 0xFFFFFF);
    }

    private static int mix(int x, int y, float f) {
        int r = Math.round(((x >> 16) & 0xFF) * (1 - f) + ((y >> 16) & 0xFF) * f);
        int g = Math.round(((x >> 8) & 0xFF) * (1 - f) + ((y >> 8) & 0xFF) * f);
        int bl = Math.round((x & 0xFF) * (1 - f) + (y & 0xFF) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
