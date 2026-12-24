package com.sauravultra.ultraglassmorphic;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.view.View;
import android.widget.RemoteViews;

/** The home screen widgets. The same views are used for the previews inside the app. */
public final class Widgets {

    static final int CLOCK = 0, WEATHER = 1, COMBO = 2, SEARCH = 3;
    static final String[] TITLES = {"Clock", "Weather", "Clock and weather", "Google search"};
    static final Class<?>[] PROVIDERS = {Clock.class, WeatherNow.class, Combo.class, Search.class};
    static final String ACTION_REFRESH = "com.sauravultra.ultraglassmorphic.REFRESH_WEATHER";

    private static final int[] DAY = {R.id.day1, R.id.day2, R.id.day3};
    private static final int[] DAY_ICON = {R.id.day1_icon, R.id.day2_icon, R.id.day3_icon};
    private static final int[] DAY_TEMP = {R.id.day1_temp, R.id.day2_temp, R.id.day3_temp};

    private Widgets() {
    }

    public static class Clock extends Base {
        public Clock() {
            super(CLOCK);
        }
    }

    public static class WeatherNow extends Base {
        public WeatherNow() {
            super(WEATHER);
        }
    }

    public static class Combo extends Base {
        public Combo() {
            super(COMBO);
        }
    }

    public static class Search extends Base {
        public Search() {
            super(SEARCH);
        }
    }

    abstract static class Base extends AppWidgetProvider {
        private final int kind;

        Base(int kind) {
            this.kind = kind;
        }

        @Override
        public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            for (int id : ids) {
                draw(c, m, id, kind);
            }
            if ((kind == WEATHER || kind == COMBO) && Weather.hasCity(c) && Weather.isStale(c)) {
                refresh(c);
            }
        }

        @Override
        public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
            draw(c, m, id, kind);
        }

        @Override
        public void onReceive(Context c, Intent i) {
            if (ACTION_REFRESH.equals(i.getAction())) {
                refresh(c);
            } else {
                super.onReceive(c, i);
            }
        }

        private void refresh(Context c) {
            final Context app = c.getApplicationContext();
            final PendingResult wait = goAsync();
            new Thread(() -> {
                try {
                    Weather.fetch(app);
                } catch (Exception ignored) {
                    // keep showing the last known weather
                }
                try {
                    updateAll(app);
                } finally {
                    if (wait != null) {
                        wait.finish();
                    }
                }
            }).start();
        }
    }

    static int look(Context c) {
        return Math.max(0, Math.min(WidgetArt.LOOKS.length - 1, Weather.prefs(c).getInt("look", 0)));
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) {
            return;
        }
        for (int k = 0; k < PROVIDERS.length; k++) {
            for (int id : m.getAppWidgetIds(new ComponentName(c, PROVIDERS[k]))) {
                draw(c, m, id, k);
            }
        }
    }

    private static void draw(Context c, AppWidgetManager m, int id, int kind) {
        Bundle o = m.getAppWidgetOptions(id);
        boolean wide = c.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        int w = o.getInt(wide ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int h = o.getInt(wide ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        m.updateAppWidget(id, views(c, kind, w > 0 ? w : 320, h > 0 ? h : kind == SEARCH ? 72 : 150));
    }

    static RemoteViews views(Context c, int kind, int wDp, int hDp) {
        int look = look(c), main = WidgetArt.textMain(look), soft = WidgetArt.textSoft(look);
        wDp = Math.min(wDp, 520);
        hDp = Math.min(hDp, 420);
        int[] layouts = {R.layout.widget_clock, R.layout.widget_weather, R.layout.widget_combo, R.layout.widget_search};
        RemoteViews v = new RemoteViews(c.getPackageName(), layouts[kind]);
        v.setImageViewBitmap(R.id.panel, WidgetArt.panel(c, wDp, hDp, look));

        if (kind == CLOCK || kind == COMBO) {
            v.setTextColor(R.id.time, main);
            v.setTextColor(R.id.date, soft);
            v.setOnClickPendingIntent(R.id.clock_area, activity(c, 10,
                    new Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
        }
        if (kind == WEATHER || kind == COMBO) {
            Weather.Now n = Weather.read(c);
            v.setTextColor(R.id.temp, main);
            v.setTextColor(R.id.place, soft);
            v.setImageViewResource(R.id.sky, n != null ? n.icon : R.drawable.wx_partly);
            v.setTextViewText(R.id.temp, n != null ? n.temp + "\u00B0" : "--\u00B0");
            v.setTextViewText(R.id.place, n != null ? n.city : Weather.hasCity(c) ? "Loading" : "Tap to set city");
            if (kind == WEATHER) {
                v.setTextColor(R.id.condition, main);
                v.setTextColor(R.id.range, soft);
                v.setTextViewText(R.id.condition, n != null ? n.text : "Weather");
                boolean today = n != null && !n.days.isEmpty();
                v.setTextViewText(R.id.range, today ? "High " + n.days.get(0).high + "\u00B0   Low " + n.days.get(0).low + "\u00B0" : "");
                boolean room = n != null && n.days.size() >= 4 && hDp >= 140;
                v.setViewVisibility(R.id.days, room ? View.VISIBLE : View.GONE);
                for (int i = 0; room && i < DAY.length; i++) {
                    Weather.Day d = n.days.get(i + 1);
                    v.setTextColor(DAY[i], soft);
                    v.setTextColor(DAY_TEMP[i], main);
                    v.setTextViewText(DAY[i], d.name);
                    v.setImageViewResource(DAY_ICON[i], d.icon);
                    v.setTextViewText(DAY_TEMP[i], d.high + "\u00B0 " + d.low + "\u00B0");
                }
            }
            PendingIntent tap = Weather.hasCity(c)
                    ? PendingIntent.getBroadcast(c, 20 + kind, new Intent(ACTION_REFRESH).setClass(c, PROVIDERS[kind]), flags())
                    : activity(c, 21, new Intent(c, MainActivity.class).setAction("widgets").putExtra("tab", MainActivity.TAB_WIDGETS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            v.setOnClickPendingIntent(R.id.weather_area, tap);
        }
        if (kind == SEARCH) {
            v.setTextColor(R.id.hint, soft);
            v.setInt(R.id.mic, "setColorFilter", main);
            v.setInt(R.id.lens, "setColorFilter", main);
            v.setOnClickPendingIntent(R.id.search_area, search(c, "text"));
            v.setOnClickPendingIntent(R.id.mic, search(c, "voice"));
            v.setOnClickPendingIntent(R.id.lens, search(c, "lens"));
        }
        return v;
    }

    private static PendingIntent search(Context c, String mode) {
        return activity(c, 30, new Intent(c, SearchActivity.class).setAction(mode)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private static PendingIntent activity(Context c, int code, Intent i) {
        return PendingIntent.getActivity(c, code, i, flags());
    }

    private static int flags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    }
}
