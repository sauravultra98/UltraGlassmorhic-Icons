package com.sauravultra.ultraglassmorphic;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The wide glass cards: clock, forecast, glass weather and dark forecast. Each is drawn as one picture. */
final class CardArt {

    private final Context c;
    private final int kind;
    private final WidgetArt.Tune t;
    private final Weather.Now n;
    private final Typeface bold, reg, med;
    private final float iconScale, textScale;
    private final Map<String, Drawable> art = new HashMap<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private boolean shadowText = true;

    private static final float M = 6;                 // room around the card for its shadow

    private CardArt(Context c, int kind) {
        this.c = c;
        this.kind = kind;
        t = WidgetArt.tune(c, kind);
        n = Weather.read(c);
        Typeface b = Typeface.DEFAULT_BOLD;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                b = c.getResources().getFont(R.font.clock_bold);
            } catch (Exception ignored) {
                // keep the system bold
            }
        }
        bold = b;
        reg = Typeface.create("sans-serif", Typeface.NORMAL);
        med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        iconScale = Widgets.adjust(c, Widgets.ADJ_WEATHER, kind, 50, 150) / 100f;
        textScale = Widgets.adjust(c, Widgets.ADJ_WEATHER_TEXT, kind, 50, 200) / 100f;
    }

    static Bitmap draw(Context c, int kind, int wDp, int hDp) {
        float d = Math.min(2.75f, c.getResources().getDisplayMetrics().density);
        int w = Math.max(1, Math.round(wDp * d)), h = Math.max(1, Math.round(hDp * d));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        float k = Math.max(0.35f, Math.min(hDp / 170f, wDp / 300f));   // laid out for 300 x 170, then scaled
        cv.scale(d * k, d * k);
        float W = wDp / k, H = hDp / k;
        CardArt a = new CardArt(c, kind);
        if (kind == Widgets.FROST_CLOCK_CARD) {
            a.clockCard(cv, W, H);
        } else if (kind == Widgets.FROST_FORECAST) {
            a.forecastCard(cv, W, H);
        } else if (kind == Widgets.GLASS_WEATHER) {
            a.glassWeather(cv, W, H);
        } else {
            a.darkForecast(cv, W, H);
        }
        return b;
    }

    // ---------------------------------------------------------------- cards

    private RectF frame(float W, float H) {
        return new RectF(M, M, W - M, H - M);
    }

    /** Milky frosted glass with a bright rim, as in the reference picture. */
    private void frost(Canvas cv, RectF r, float rad) {
        float f = Math.min(2f, t.frost);
        shadow(cv, r, rad, 0x22000000, 3, 10);
        paint.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                white(0.46f * f), white(0.26f * f), Shader.TileMode.CLAMP));
        cv.drawRoundRect(r, rad, rad, paint);
        paint.setShader(null);
        rims(cv, r, rad, 0xD9FFFFFF, 0x40FFFFFF);
    }

    /** Clear glass that lets the wallpaper show, a little darker at the bottom so the text reads. */
    private void clear(Canvas cv, RectF r, float rad) {
        float f = Math.min(2f, t.frost);
        shadow(cv, r, rad, 0x30000000, 4, 14);
        paint.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                new int[]{white(0.26f * f), white(0.10f * f), alpha(0xFF000000, 0.16f * f)}, new float[]{0, 0.45f, 1}, Shader.TileMode.CLAMP));
        cv.drawRoundRect(r, rad, rad, paint);
        paint.setShader(null);
        rims(cv, r, rad, 0x99FFFFFF, 0x26FFFFFF);
    }

    private void dark(Canvas cv, RectF r, float rad) {
        shadow(cv, r, rad, 0x55000000, 6, 16);
        float f = Math.min(1f, 0.80f + 0.10f * t.frost);
        paint.setShader(new LinearGradient(0, r.top, 0, r.bottom, alpha(0xFF222225, f), alpha(0xFF0E0E10, f), Shader.TileMode.CLAMP));
        cv.drawRoundRect(r, rad, rad, paint);
        paint.setShader(null);
        rims(cv, r, rad, 0x1FFFFFFF, 0);
    }

    private void shadow(Canvas cv, RectF r, float rad, int color, float dy, float blur) {
        if (t.blur <= 0) {
            return;
        }
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setColor(color);
        s.setMaskFilter(new BlurMaskFilter(Math.max(1, blur * Math.min(2f, t.blur)), BlurMaskFilter.Blur.NORMAL));
        RectF o = new RectF(r);
        o.offset(0, dy);
        o.inset(2, 2);
        cv.drawRoundRect(o, rad, rad, s);
    }

    /** The outside rim, and a soft glow just inside it. */
    private void rims(Canvas cv, RectF r, float rad, int outer, int inner) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        if (inner != 0 && t.inner > 0) {
            p.setColor(inner);
            p.setStrokeWidth(5 * t.inner);
            p.setMaskFilter(new BlurMaskFilter(3, BlurMaskFilter.Blur.NORMAL));
            RectF i = new RectF(r);
            i.inset(3.5f, 3.5f);
            cv.drawRoundRect(i, Math.max(0, rad - 3.5f), Math.max(0, rad - 3.5f), p);
            p.setMaskFilter(null);
        }
        if (t.border > 0) {
            float sw = 1.5f * t.border;
            p.setColor(outer);
            p.setStrokeWidth(sw);
            RectF o = new RectF(r);
            o.inset(sw / 2, sw / 2);
            cv.drawRoundRect(o, rad, rad, p);
        }
    }

    private void clockCard(Canvas cv, float W, float H) {
        RectF r = frame(W, H);
        frost(cv, r, 24 * t.radius);
        float p = 16 * t.pad;
        float dia = Math.max(40, Math.min(r.height() - 2 * p, W * 0.40f));
        float cx = r.left + p + dia / 2, cy = H / 2;
        dial(cv, cx, cy, dia / 2);

        float x = cx + dia / 2 + 18, room = r.right - p - x;
        Calendar now = Calendar.getInstance();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(c);
        String date = new SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now.getTime());
        String time = new SimpleDateFormat(h24 ? "HH : mm" : "h : mm", Locale.getDefault()).format(now.getTime());
        String ampm = h24 ? null : new SimpleDateFormat("a", Locale.US).format(now.getTime()).toUpperCase(Locale.US);
        boolean weather = n != null || Weather.hasCity(c);

        float block = 15 + 6 + 38 + (ampm != null ? 20 : 0) + (weather ? 12 + 30 : 0);
        float y = cy - block / 2;
        y += 14;
        text(cv, date, x, y, fit(date, 14, reg, room), reg, 0xF2FFFFFF, Paint.Align.LEFT);
        y += 6 + 36;
        text(cv, time, x, y, fit(time, 40, bold, room), bold, 0xFFFFFFFF, Paint.Align.LEFT);
        if (ampm != null) {
            y += 20;
            text(cv, ampm, x + 2, y, 17, bold, 0xFFFFFFFF, Paint.Align.LEFT);
        }
        if (weather) {
            y += 12;
            float is = 30 * iconScale;
            icon(cv, n != null ? n.icon : R.drawable.wx_partly, true, x + is / 2, y + 15, is);
            float tx = x + is + 8;
            text(cv, temp(), tx, y + 14, fit(temp(), 16 * textScale, bold, r.right - p - tx), bold, 0xFFFFFFFF, Paint.Align.LEFT);
            String cond = condition();
            text(cv, cond, tx, y + 28, fit(cond, 11 * textScale, reg, r.right - p - tx), reg, 0xF2FFFFFF, Paint.Align.LEFT);
        }
    }

    /** A white clock face like a wall clock: numbers, ticks, dark hands and a red centre. */
    private void dial(Canvas cv, float cx, float cy, float rad) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x33000000);
        p.setMaskFilter(new BlurMaskFilter(rad * 0.08f, BlurMaskFilter.Blur.NORMAL));
        cv.drawCircle(cx, cy + rad * 0.04f, rad, p);
        p.setMaskFilter(null);
        p.setShader(new LinearGradient(cx, cy - rad, cx, cy + rad, 0xFFFFFFFF, 0xFFD9D9E3, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, rad, p);
        float face = rad * 0.88f;
        p.setShader(new LinearGradient(cx, cy - face, cx, cy + face, 0xFFE4E4EC, 0xFFFFFFFF, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, face, p);
        p.setShader(null);
        p.setColor(0xFFFAFAFD);
        cv.drawCircle(cx, cy, face * 0.97f, p);

        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 60; i++) {
            boolean hour = i % 5 == 0;
            double a = Math.toRadians(i * 6);
            float o = face * 0.93f, in = face * (hour ? 0.84f : 0.88f);
            p.setColor(hour ? 0xFF55555F : 0xFFB4B4BE);
            p.setStrokeWidth(hour ? rad * 0.022f : rad * 0.012f);
            cv.drawLine(cx + (float) Math.sin(a) * in, cy - (float) Math.cos(a) * in, cx + (float) Math.sin(a) * o, cy - (float) Math.cos(a) * o, p);
        }
        Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
        num.setTypeface(reg);
        num.setColor(0xFF2A2A33);
        num.setTextSize(rad * 0.19f);
        num.setTextAlign(Paint.Align.CENTER);
        for (int i = 1; i <= 12; i++) {
            double a = Math.toRadians(i * 30);
            float nr = face * 0.68f;
            cv.drawText(String.valueOf(i), cx + (float) Math.sin(a) * nr, cy - (float) Math.cos(a) * nr + num.getTextSize() * 0.36f, num);
        }
        Calendar now = Calendar.getInstance();
        float mins = now.get(Calendar.MINUTE), hrs = now.get(Calendar.HOUR) + mins / 60f;
        hand(cv, cx, cy, hrs * 30, face * 0.50f, rad * 0.075f, 0xFF1F1F26);
        hand(cv, cx, cy, mins * 6, face * 0.76f, rad * 0.05f, 0xFF1F1F26);
        p.setColor(0xFFE53935);
        cv.drawCircle(cx, cy, rad * 0.065f, p);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(cx, cy, rad * 0.025f, p);
    }

    private void hand(Canvas cv, float cx, float cy, float deg, float len, float width, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width);
        double a = Math.toRadians(deg);
        float sx = (float) Math.sin(a), sy = (float) -Math.cos(a);
        p.setColor(0x30000000);
        cv.drawLine(cx - sx * len * 0.12f + width * 0.3f, cy - sy * len * 0.12f + width * 0.5f, cx + sx * len + width * 0.3f, cy + sy * len + width * 0.5f, p);
        p.setColor(color);
        cv.drawLine(cx - sx * len * 0.12f, cy - sy * len * 0.12f, cx + sx * len, cy + sy * len, p);
    }

    private void forecastCard(Canvas cv, float W, float H) {
        RectF r = frame(W, H);
        frost(cv, r, 24 * t.radius);
        float p = 18 * t.pad;
        boolean days = n != null && n.days.size() >= 2 && H >= 140;
        float is = 56 * iconScale;
        float top = days ? r.top + p - 4 : H / 2 - is / 2;
        icon(cv, n != null ? n.icon : R.drawable.wx_partly, true, r.left + p + is / 2, top + is / 2, is);
        float tx = r.left + p + is + 14, room = r.right - p - 20 - tx;
        text(cv, temp(), tx, top + is * 0.50f, fit(temp(), 32 * textScale, bold, room), bold, 0xFFFFFFFF, Paint.Align.LEFT);
        String cond = condition();
        text(cv, cond, tx, top + is * 0.50f + 22, fit(cond, 15 * textScale, reg, room), reg, 0xF2FFFFFF, Paint.Align.LEFT);
        chevron(cv, r.right - p - 4, top + 12, 7);
        if (!days) {
            return;
        }
        int count = Math.min(4, n.days.size() - 1);
        float left = r.left + p - 4, right = r.right - p + 4, bottom = r.bottom - p + 4, h = 64;
        float cw = (right - left) / count;
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setColor(0x80FFFFFF);
        line.setStrokeWidth(1);
        for (int i = 0; i < count; i++) {
            Weather.Day d = n.days.get(i + 1);
            float x = left + cw * i + cw / 2;
            if (i > 0) {
                cv.drawLine(left + cw * i, bottom - h + 8, left + cw * i, bottom - 4, line);
            }
            float di = 28 * Math.min(1.2f, iconScale);
            icon(cv, d.icon, false, x, bottom - h + di / 2, di);
            text(cv, d.name, x, bottom - h + di + 14, 12, reg, 0xF2FFFFFF, Paint.Align.CENTER);
            text(cv, d.high + "\u00B0", x, bottom - h + di + 29, 12, bold, 0xFFFFFFFF, Paint.Align.CENTER);
        }
    }

    private void glassWeather(Canvas cv, float W, float H) {
        RectF r = frame(W, H);
        clear(cv, r, 30 * t.radius);
        float p = 18 * t.pad;
        float x = r.left + p, colW = (r.width() - 2 * p) * 0.38f;
        String city = n != null && n.city != null && !n.city.isEmpty() ? n.city : Weather.hasCity(c) ? "Loading" : "Set city";
        text(cv, city, x, r.top + p + 16, fit(city, 20, bold, colW), bold, 0xFFFFFFFF, Paint.Align.LEFT);
        text(cv, "Today", x, r.top + p + 36, 13, med, 0xE6FFFFFF, Paint.Align.LEFT);
        text(cv, temp(), x, r.bottom - p - 22, fit(temp(), 46 * textScale, bold, colW), bold, 0xFFFFFFFF, Paint.Align.LEFT);
        String cond = condition();
        text(cv, cond, x, r.bottom - p - 2, fit(cond, 13 * textScale, med, colW), med, 0xF2FFFFFF, Paint.Align.LEFT);

        float is = Math.min(r.height() - 2 * p, r.width() * 0.30f) * iconScale;
        float icx = r.left + p + colW + (r.width() - 2 * p) * 0.17f;
        icon(cv, n != null ? n.icon : R.drawable.wx_partly, true, icx, H / 2, is);

        float sx = r.left + p + (r.width() - 2 * p) * 0.70f, row = (r.height() - 2 * p) / 3f;
        String[] vals = {n != null && n.wind >= 0 ? n.wind + (Weather.prefs(c).getBoolean("fahrenheit", false) ? " mph" : " km/h") : "--",
                n != null && n.rain >= 0 ? n.rain + "%" : "--", n != null && n.humidity >= 0 ? n.humidity + "%" : "--"};
        for (int i = 0; i < 3; i++) {
            float cy = r.top + p + row * i + row / 2;
            if (i == 0) {
                wind(cv, sx + 10, cy, 10);
            } else if (i == 1) {
                icon(cv, R.drawable.wx_rain, false, sx + 10, cy, 22);
            } else {
                drop(cv, sx + 10, cy, 9);
            }
            text(cv, vals[i], sx + 28, cy + 5, fit(vals[i], 15, med, r.right - p - sx - 28), med, 0xFFFFFFFF, Paint.Align.LEFT);
        }
    }

    private void darkForecast(Canvas cv, float W, float H) {
        shadowText = false;
        RectF r = frame(W, H);
        dark(cv, r, Math.min(r.height() * 0.30f, 40) * t.radius);
        float p = 18 * t.pad;
        float is = 46 * iconScale, top = r.top + p - 4;
        icon(cv, n != null ? n.icon : R.drawable.wx_partly, true, r.left + p + is / 2, top + is / 2, is);

        // the temperature at the right, with today's high and low beside it
        float hiX = r.right - p;
        boolean today = n != null && !n.days.isEmpty();
        float col = today ? 46 : 0;
        String big = temp();
        float bs = fit(big, 40 * textScale, bold, r.width() * 0.30f);
        paint.setTypeface(bold);
        paint.setTextSize(bs);
        float bw = paint.measureText(big);
        float bx = hiX - col - bw;
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setTypeface(bold);
        g.setTextSize(bs);
        g.setShader(new LinearGradient(0, top, 0, top + bs, 0xFFFFFFFF, 0xFFB8B8C0, Shader.TileMode.CLAMP));
        cv.drawText(big, bx, top + bs * 0.86f, g);
        if (today) {
            Weather.Day d = n.days.get(0);
            text(cv, d.high + "\u00B0", hiX - 14, top + 16, 15, bold, 0xFF8E8E96, Paint.Align.RIGHT);
            text(cv, d.low + "\u00B0", hiX - 14, top + 36, 15, bold, 0xFF8E8E96, Paint.Align.RIGHT);
            arrow(cv, hiX - 5, top + 11, true, 0xFFFF8A65);
            arrow(cv, hiX - 5, top + 31, false, 0xFF4FA3D9);
        }
        float tx = r.left + p + is + 12, room = bx - 10 - tx;
        String city = n != null && n.city != null && !n.city.isEmpty() ? n.city : Weather.hasCity(c) ? "Loading" : "Set city";
        text(cv, city, tx, top + is / 2 - 1, fit(city, 19, bold, room), bold, 0xFFF2F2F4, Paint.Align.LEFT);
        String cond = condition().toUpperCase(Locale.getDefault());
        text(cv, cond, tx, top + is / 2 + 17, fit(cond, 11 * textScale, med, room), med, 0xFFA2A2AA, Paint.Align.LEFT);

        float div = top + Math.max(is, 44) + 8;
        Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
        dash.setStyle(Paint.Style.STROKE);
        dash.setColor(0x40FFFFFF);
        dash.setStrokeWidth(1);
        dash.setPathEffect(new DashPathEffect(new float[]{4, 4}, 0));
        Path dl = new Path();
        dl.moveTo(r.left + p, div);
        dl.lineTo(r.right - p, div);
        cv.drawPath(dl, dash);

        if (n == null || n.days.isEmpty()) {
            return;
        }
        float ctop = div + 9, cbot = r.bottom - p + 6, avail = r.width() - 2 * p + 8;
        int count = Math.min(Math.min(6, n.days.size()), (int) (avail / 40));
        if (count <= 0 || cbot - ctop < 40) {
            return;
        }
        float cw = Math.min(50, avail / count - 8), gap = (avail - cw * count) / Math.max(1, count - 1);
        float ch = cbot - ctop, x0 = r.left + p - 4;
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeWidth(1);
        s.setColor(0x2EFFFFFF);
        for (int i = 0; i < count; i++) {
            Weather.Day d = n.days.get(i);
            float x = count == 1 ? r.centerX() - cw / 2 : x0 + i * (cw + gap);
            RectF cap = new RectF(x, ctop, x + cw, cbot);
            if (d.rain >= 40) {                      // rain likely: the capsule fills up from the bottom
                Path clip = new Path();
                clip.addRoundRect(cap, cw / 2, cw / 2, Path.Direction.CW);
                cv.save();
                cv.clipPath(clip);
                float fill = ch * Math.min(0.55f, d.rain / 100f * 0.55f);
                Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
                f.setShader(new LinearGradient(0, cbot - fill, 0, cbot, 0xA0236E84, 0xC01B5D70, Shader.TileMode.CLAMP));
                cv.drawRect(cap.left, cbot - fill, cap.right, cbot, f);
                cv.restore();
            }
            cv.drawRoundRect(cap, cw / 2, cw / 2, s);
            float cx = cap.centerX();
            text(cv, d.name, cx, ctop + 17, fit(d.name, 12, reg, cw - 6), reg, 0xFF9A9AA2, Paint.Align.CENTER);
            float di = Math.min(cw - 10, ch * 0.34f) * Math.min(1.2f, iconScale);
            icon(cv, d.icon, false, cx, ctop + ch * 0.52f, di);
            text(cv, d.high + "\u00B0", cx, cbot - 10, 13, bold, 0xFFFFFFFF, Paint.Align.CENTER);
        }
    }

    // ---------------------------------------------------------------- small parts

    private String temp() {
        return n != null ? n.temp + "\u00B0" : "--\u00B0";
    }

    private String condition() {
        return n != null ? n.text : Weather.hasCity(c) ? "Loading" : "Tap to set city";
    }

    private void text(Canvas cv, String s, float x, float y, float size, Typeface tf, int color, Paint.Align al) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(al);
        if (shadowText) {                            // white text stays readable on light wallpapers
            p.setShadowLayer(Math.max(1.5f, size * 0.10f), 0, size * 0.04f, 0x4D000000);
        }
        cv.drawText(s, x, y, p);
    }

    /** The text size that keeps s within room, never above size. */
    private float fit(String s, float size, Typeface tf, float room) {
        Paint p = new Paint();
        p.setTypeface(tf);
        p.setTextSize(size);
        float w = p.measureText(s);
        return w <= room || w <= 0 ? size : Math.max(6, size * room / w);
    }

    /** Draws a weather icon: ours, or the one picked for this weather in the app. */
    private void icon(Canvas cv, int res, boolean current, float cx, float cy, float size) {
        Drawable d = wx(res, current);
        if (d == null) {
            return;
        }
        d.setBounds(Math.round(cx - size / 2), Math.round(cy - size / 2), Math.round(cx + size / 2), Math.round(cy + size / 2));
        d.draw(cv);
    }

    private Drawable wx(int res, boolean current) {
        SharedPreferences p = Weather.prefs(c);
        String s = null;
        for (int j = 0; j < Widgets.WX.length; j++) {
            if (Widgets.WX[j] == res) {
                s = p.getString(Widgets.key("icon_sky_" + Widgets.WX_KEYS[j], kind), null);
            }
        }
        if (s == null && current) {
            s = p.getString(Widgets.key("icon_sky", kind), null);
        }
        String id = s != null ? s : "res:" + res;
        if (art.containsKey(id)) {
            return art.get(id);
        }
        Drawable d = null;
        try {
            if (s != null && s.startsWith("pack:")) {
                int r = c.getResources().getIdentifier(s.substring(5), "drawable", c.getPackageName());
                d = r != 0 ? c.getDrawable(r) : null;
            } else if (s != null && s.startsWith("file:")) {
                Bitmap b = BitmapFactory.decodeFile(s.substring(5));
                d = b != null ? new BitmapDrawable(c.getResources(), b) : null;
            }
            if (d == null) {
                d = c.getDrawable(res);
            }
        } catch (Exception e) {
            d = null;
        }
        art.put(id, d);
        return d;
    }

    private void chevron(Canvas cv, float x, float y, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(0xF2FFFFFF);
        Path a = new Path();
        a.moveTo(x - s / 2, y - s);
        a.lineTo(x + s / 2, y);
        a.lineTo(x - s / 2, y + s);
        cv.drawPath(a, p);
    }

    private void arrow(Canvas cv, float x, float y, boolean up, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        Path a = new Path();
        float s = 4.5f, dy = up ? 2.2f : -2.2f;
        a.moveTo(x - s, y + dy);
        a.lineTo(x, y - dy);
        a.lineTo(x + s, y + dy);
        cv.drawPath(a, p);
    }

    /** Three breezy lines with curled ends. */
    private void wind(Canvas cv, float cx, float cy, float s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xF2FFFFFF);
        float[][] lines = {{-0.5f, 1.0f, -1.0f}, {0f, 0.7f, -1.0f}, {0.5f, 0.85f, -0.6f}};
        for (float[] l : lines) {
            float y = cy + l[0] * s, x1 = cx + l[2] * s, x2 = cx + l[1] * s * 0.8f;
            Path w = new Path();
            w.moveTo(x1, y);
            w.lineTo(x2, y);
            w.arcTo(new RectF(x2 - s * 0.25f, y - s * 0.5f, x2 + s * 0.25f, y), 90, -270);
            cv.drawPath(w, p);
        }
    }

    /** A blue water drop for humidity. */
    private void drop(Canvas cv, float cx, float cy, float s) {
        Path d = new Path();
        d.moveTo(cx, cy - s * 1.25f);
        d.cubicTo(cx + s * 0.35f, cy - s * 0.55f, cx + s, cy - s * 0.05f, cx + s, cy + s * 0.35f);
        d.arcTo(new RectF(cx - s, cy - s * 0.65f, cx + s, cy + s * 1.35f), 0, 180);
        d.cubicTo(cx - s, cy - s * 0.05f, cx - s * 0.35f, cy - s * 0.55f, cx, cy - s * 1.25f);
        d.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(cx - s, cy - s, cx + s, cy + s, 0xFF7CC8FF, 0xFF1E88E5, Shader.TileMode.CLAMP));
        cv.drawPath(d, p);
        p.setShader(null);
        p.setColor(0x99FFFFFF);
        cv.drawCircle(cx - s * 0.35f, cy + s * 0.35f, s * 0.18f, p);
    }

    private static int white(float a) {
        return alpha(0xFFFFFFFF, a);
    }

    private static int alpha(int color, float a) {
        return (Math.round(255 * Math.max(0f, Math.min(1f, a))) << 24) | (color & 0xFFFFFF);
    }
}
