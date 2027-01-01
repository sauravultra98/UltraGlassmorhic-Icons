package com.sauravultra.ultraglassmorphic;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

/** The home screen widgets. The same views are used for the previews inside the app. */
public final class Widgets {

    static final int CLOCK = 0, WEATHER = 1, COMBO = 2, SEARCH = 3,
            RED_CLOCK = 4, RED_DIAL = 5, SEARCH_STACK = 6, SEARCH_PLUS = 7, SEARCH_MINI = 8,
            FLUID_CLOCK = 9, FLUID_STACK = 10, FLUID_DIAL = 11, LIQUID_CLOCK = 12, LIQUID_SEARCH = 13, LIQUID_WEATHER = 14,
            FROST_CLOCK = 15, FROST_WEATHER = 16, FROST_COMBO = 17, FROST_DIAL = 18, FROST_PILL = 19,
            SEARCH_PRISM = 20, SEARCH_HOLO = 21, SEARCH_TACTILE = 22,
            GLASS_CLOCK = 23, GLASS_CLOCK_WIDE = 24, GLASS_CLOCK_SQUARE = 25,
            SEARCH_GCOLOR = 26, SEARCH_GEDGE = 27,
            FROST_CLOCK_CARD = 28, FROST_FORECAST = 29, GLASS_WEATHER = 30, DARK_FORECAST = 31,
            SHAPE_CLOCK = 32, SHAPE_DIGITAL = 33, SHAPE_WEATHER = 34, SHAPE_CALENDAR = 35, SHAPE_SEARCH = 36, SHAPE_BATTERY = 37,
            RED_GLASS_CLOCK = 38, RED_GLASS_DIAL = 39;
    static final String[] TITLES = {"Clock", "Weather", "Clock and weather", "Google search",
            "OnePlus style clock", "OnePlus style dial", "Layered Google search", "Google search and apps", "Small Google search",
            "Fluid red clock", "Fluid red clock, small", "Fluid red dial", "Liquid glass clock", "Frosted search and weather", "Liquid glass weather",
            "Frosted clock", "Frosted weather", "Frosted clock and weather", "Frosted dial", "Frosted weather pill",
            "Prism glass search", "Hologram glass search", "Dark glass search",
            "Red hour glass clock", "Red hour glass clock, wide", "Red hour glass clock, square",
            "Google colour glass search", "Google glow glass search",
            "Frosted clock card", "Frosted forecast", "Glass weather", "Dark forecast",
            "Shape clock", "Shape digital clock", "Shape weather", "Shape calendar", "Shape search", "Shape battery",
            "Red glass clock", "Red glass dial"};
    /** The order in the app, and the size of each preview in dp (0 = full width). */
    // only these are offered; the older widgets were retired in 5.4.1
    static final int[] ORDER = {RED_GLASS_CLOCK, RED_GLASS_DIAL, SHAPE_CLOCK, SHAPE_DIGITAL, SHAPE_WEATHER, SHAPE_CALENDAR, SHAPE_SEARCH, SHAPE_BATTERY,
            FROST_CLOCK_CARD, FROST_FORECAST, GLASS_WEATHER, DARK_FORECAST, GLASS_CLOCK, GLASS_CLOCK_WIDE, GLASS_CLOCK_SQUARE, SEARCH_GCOLOR, SEARCH_GEDGE,
            SEARCH_PRISM, SEARCH_HOLO, SEARCH_TACTILE, LIQUID_SEARCH};
    static final int[] WIDTH = {0, 0, 0, 0, 0, 170, 0, 0, 190, 0, 170, 170, 0, 0, 0, 0, 0, 0, 170, 0, 0, 0, 0, 0, 0, 170, 0, 0, 0, 0, 0, 0,
            170, 0, 0, 170, 0, 170, 0, 170};
    static final int[] HEIGHT = {156, 156, 156, 74, 156, 170, 80, 170, 74, 156, 170, 170, 156, 96, 156, 156, 156, 156, 170, 116, 110, 110, 110, 170, 96, 170, 110, 110, 170, 170, 170, 180,
            170, 150, 160, 170, 74, 170, 160, 170};
    static final Class<?>[] PROVIDERS = {Clock.class, WeatherNow.class, Combo.class, Search.class,
            RedClock.class, RedDial.class, SearchStack.class, SearchPlus.class, SearchMini.class,
            FluidClock.class, FluidStack.class, FluidDial.class, LiquidClock.class, LiquidSearch.class, LiquidWeather.class,
            FrostClock.class, FrostWeather.class, FrostCombo.class, FrostDial.class, FrostPill.class,
            SearchPrism.class, SearchHolo.class, SearchTactile.class,
            GlassClock.class, GlassClockWide.class, GlassClockSquare.class, SearchGColor.class, SearchGEdge.class,
            FrostClockCard.class, FrostForecast.class, GlassWeather.class, DarkForecast.class,
            ShapeClock.class, ShapeDigital.class, ShapeWeather.class, ShapeCalendar.class, ShapeSearch.class, ShapeBattery.class,
            RedGlassClock.class, RedGlassDial.class};
    static final String ACTION_REFRESH = "com.sauravultra.ultraglassmorphic.REFRESH_WEATHER";
    static final String ACTION_TICK = "com.sauravultra.ultraglassmorphic.CLOCK_TICK";

    // settings from "Adjust widgets" in the app, all percentages except the colours
    static final String ADJ_WIDTH = "adj_width", ADJ_HEIGHT = "adj_height", ADJ_DIGITS = "adj_digits",
            ADJ_WEATHER = "adj_weather", ADJ_HOUR_COLOR = "adj_hour_color", ADJ_MINUTE_COLOR = "adj_minute_color";
    static final String ADJ_INNER_BORDER = "adj_inner_border";
    static final String ADJ_CIRCLE = "adj_circle";
    static final String ADJ_BORDER = "adj_border", ADJ_RADIUS = "adj_radius", ADJ_BLUR = "adj_blur", ADJ_FROST = "adj_frost", ADJ_PADDING = "adj_padding";
    static final String[] ICON_SLOTS = {"logo", "lens", "mic", "sky"};
    static final String[] ICON_NAMES = {"Google logo", "Lens button", "Mic button", "Weather icon"};
    static final int[] ICON_VIEWS = {R.id.logo, R.id.lens, R.id.mic, R.id.sky};
    static final int[] ICON_BGS = {R.id.logo_bg, R.id.lens_bg, R.id.mic_bg, 0};
    static final int[] ICON_BOXES = {R.id.logo_box, R.id.lens_box, R.id.mic_box, 0};
    static final int ICON_SIZE = 24;                         // icon size in dp, as in the layouts
    // each weather the forecast can show, so every one can get its own icon
    static final int[] WX = {R.drawable.wx_sun, R.drawable.wx_moon, R.drawable.wx_partly, R.drawable.wx_partly_night, R.drawable.wx_cloud,
            R.drawable.wx_fog, R.drawable.wx_rain, R.drawable.wx_storm, R.drawable.wx_snow};
    static final String[] WX_KEYS = {"sun", "moon", "partly", "partly_night", "cloud", "fog", "rain", "storm", "snow"};
    static final String[] WX_NAMES = {"Sunny", "Clear night", "Partly cloudy", "Partly cloudy night", "Cloudy", "Fog", "Rain", "Storm", "Snow"};
    static final int[] ICON_BOX = {36, 42, 42, 0};          // size in dp of each button, which is also its pill
    static final String[] ICON_BACKS = {"None", "Light glass", "Dark glass", "Light, no border", "Dark, no border", "Border only", "Double border"};
    static final int[] ICON_BACK_ART = {0, R.drawable.icon_pill_light, R.drawable.icon_pill_dark, R.drawable.icon_pill_light_clean,
            R.drawable.icon_pill_dark_clean, R.drawable.icon_pill_ring, R.drawable.icon_pill_double};
    static final String ADJ_WEATHER_TEXT = "adj_weather_text";
    /** The Shape widgets: their colour (0 = their own) and theme (0 = the one picked for all of them). */
    static final String ADJ_SHAPE_COLOR = "adj_shape_color", ADJ_SHAPE_THEME = "adj_shape_theme";

    /** Search widgets whose button icons can be swapped. */
    static boolean canChangeIcons(int kind) {
        return kind == LIQUID_SEARCH || isDuo(kind);
    }

    /** Puts in the icons picked in the app: "pack:name" for an icon from this pack, "file:path" for a picture. */
    private static void icons(Context c, RemoteViews v, int kind) {
        for (int i = 0; i < ICON_SLOTS.length; i++) {
            boolean sky = "sky".equals(ICON_SLOTS[i]);
            if (!canChangeIcons(kind) && !sky) {
                continue;                            // the clocks only have the weather icon
            }
            if (!sky) {                              // the weather icon keeps the size set by its own slider
                int back = Weather.prefs(c).getInt(key("icon_bg_" + ICON_SLOTS[i], kind), 0);
                v.setInt(ICON_BGS[i], "setBackgroundResource", ICON_BACK_ART[Math.max(0, Math.min(ICON_BACK_ART.length - 1, back))]);
                if (Build.VERSION.SDK_INT >= 31) {   // pill size, icon size and the space either side (may be negative)
                    float pill = Math.max(0, Math.min(80, Weather.prefs(c).getInt(key("icon_box_" + ICON_SLOTS[i], kind), ICON_BOX[i])));
                    float icon = Math.max(8, Math.min(80, Weather.prefs(c).getInt(key("icon_size_" + ICON_SLOTS[i], kind), ICON_SIZE)));
                    v.setViewLayoutWidth(ICON_BGS[i], pill, TypedValue.COMPLEX_UNIT_DIP);
                    v.setViewLayoutHeight(ICON_BGS[i], pill, TypedValue.COMPLEX_UNIT_DIP);
                    v.setViewLayoutWidth(ICON_VIEWS[i], icon, TypedValue.COMPLEX_UNIT_DIP);
                    v.setViewLayoutHeight(ICON_VIEWS[i], icon, TypedValue.COMPLEX_UNIT_DIP);
                    v.setViewLayoutMargin(ICON_BOXES[i], RemoteViews.MARGIN_START,
                            Math.max(-40, Math.min(40, Weather.prefs(c).getInt(key("icon_left_" + ICON_SLOTS[i], kind), 0))), TypedValue.COMPLEX_UNIT_DIP);
                    v.setViewLayoutMargin(ICON_BOXES[i], RemoteViews.MARGIN_END,
                            Math.max(-40, Math.min(40, Weather.prefs(c).getInt(key("icon_right_" + ICON_SLOTS[i], kind), 0))), TypedValue.COMPLEX_UNIT_DIP);
                }
            }
            String app = Weather.prefs(c).getString(key("tap_" + ICON_SLOTS[i], kind), null);
            if (app != null) {                       // this button opens an app picked in the settings
                v.setOnClickPendingIntent(sky ? R.id.sky : ICON_BOXES[i], search(c, "app:" + app));
            }
            String s = Weather.prefs(c).getString(key("icon_" + ICON_SLOTS[i], kind), null);
            if (sky) {                               // an icon picked for the weather showing now wins over the one for all weather
                Weather.Now now = Weather.read(c);
                int shown = now != null ? now.icon : R.drawable.wx_partly;
                for (int j = 0; j < WX.length; j++) {
                    String one = WX[j] == shown ? Weather.prefs(c).getString(key("icon_sky_" + WX_KEYS[j], kind), null) : null;
                    if (one != null) {
                        s = one;
                    }
                }
            }
            if (s == null) {
                continue;
            }
            if (s.startsWith("pack:")) {
                int id = c.getResources().getIdentifier(s.substring(5), "drawable", c.getPackageName());
                if (id != 0) {
                    v.setImageViewResource(ICON_VIEWS[i], id);
                    v.setInt(ICON_VIEWS[i], "setColorFilter", 0);
                }
            } else if (s.startsWith("file:")) {
                android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeFile(s.substring(5));
                if (b != null) {
                    v.setImageViewBitmap(ICON_VIEWS[i], b);
                    v.setInt(ICON_VIEWS[i], "setColorFilter", 0);
                }
            }
        }
    }
    static final String[] COLOR_NAMES = {"OnePlus red", "Sky blue", "White", "Gold", "Mint", "Pink", "Lilac", "Liquid glass"};
    static final int[] COLORS = {0xFFEE3B3B, 0xFFA9DEF7, 0xFFF4F7FF, 0xFFFFC24A, 0xFF7EE8C4, 0xFFFF86B8, 0xFFC5B4FF, GlassText.GLASS};
    static final int LIQUID_COLOR = 7;
    /** Text next to liquid glass digits: soft see-through white. */
    static final int GLASS_TEXT = 0xD9ECE8EE;
    static final String ADJ_RED_PART = "adj_red_part";
    static final String ADJ_TOP_STYLE = "adj_top_style", ADJ_TOP_SIZE = "adj_top_size";
    static final String ADJ_GLASS_SHADE = "adj_glass_shade", ADJ_RED_GLASS = "adj_red_glass";
    static final String ADJ_RED_MASK = "adj_red_mask", ADJ_DIGIT_BORDER = "adj_digit_border";
    /** The parts of the time that can each be red. */
    static final int PART_H1 = 1, PART_H2 = 2, PART_COLON = 4, PART_M1 = 8, PART_M2 = 16;
    static final int[] PARTS = {PART_H1, PART_H2, PART_COLON, PART_M1, PART_M2};
    static final String[] PART_NAMES = {"Hour 1st digit", "Hour 2nd digit", "Colon", "Minute 1st digit", "Minute 2nd digit"};

    /** Which parts are in the hour colour; before 5.6.2 there was only first digit or whole hour. */
    static int redMask(Context c, int kind) {
        android.content.SharedPreferences p = Weather.prefs(c);
        if (p.contains(key(ADJ_RED_MASK, kind))) {
            return p.getInt(key(ADJ_RED_MASK, kind), PART_H1);
        }
        return p.getInt(key(ADJ_RED_PART, kind), 0) == 1 ? PART_H1 | PART_H2 : PART_H1;
    }

    /** The part of the time the character at i is, in "hh:mm" or "h:mm" with the colon at colon. */
    static int timePart(int i, int colon, int length) {
        if (i == colon) {
            return PART_COLON;
        }
        if (i < colon) {
            return colon - i == 2 ? PART_H1 : colon == 1 ? PART_H1 : PART_H2;
        }
        return i == colon + 1 ? PART_M1 : PART_M2;
    }

    static float digitBorder(Context c, int kind) {
        return Math.max(0, Math.min(300, Weather.prefs(c).getInt(key(ADJ_DIGIT_BORDER, kind), 100))) / 100f;
    }

    /** How see-through the coloured (red) digits are, 0 to 1. */
    static float redGlass(Context c, int kind) {
        return Math.max(0, Math.min(100, Weather.prefs(c).getInt(key(ADJ_RED_GLASS, kind), 0))) / 100f;
    }

    /** How dark the liquid glass digits are, 0 to 1. */
    static float glassShade(Context c, int kind) {
        return Math.max(0, Math.min(100, Weather.prefs(c).getInt(key(ADJ_GLASS_SHADE, kind), 0))) / 100f;
    }
    /** Where a smaller widget sits in its space: -100 (top or left) to 100 (bottom or right), 0 in the middle. */
    static final String ADJ_SHIFT_X = "adj_shift_x", ADJ_SHIFT_Y = "adj_shift_y";
    static final String[] TOP_STYLES = {"Plain text", "Liquid glass"};
    /** A sheet of glass behind a glass clock, like the weather widgets have. */
    static final String ADJ_CLOCK_BG = "adj_clock_bg";
    static final String[] CLOCK_BGS = {"None", "Clear glass", "Milky glass", "Dark glass"};

    static int clockBg(Context c, int kind) {
        return Math.max(0, Math.min(CLOCK_BGS.length - 1, Weather.prefs(c).getInt(key(ADJ_CLOCK_BG, kind), 0)));
    }

    /** Widgets with a digital clock whose colours, red part and date line can be changed. */
    static boolean hasDigits(int kind) {
        return isGlassClock(kind) || kind == FROST_CLOCK_CARD;
    }

    static boolean glassTop(Context c, int kind) {
        return Weather.prefs(c).getInt(key(ADJ_TOP_STYLE, kind), 0) == 1;
    }

    static boolean firstDigitRed(Context c, int kind) {
        return Weather.prefs(c).getInt(key(ADJ_RED_PART, kind), 0) == 0;
    }
    static final String[] RED_PARTS = {"First digit", "Whole hour"};

    /** Each widget kind keeps its own copy of every setting. */
    static String key(String setting, int kind) {
        String own = INSTANCE.get();
        return setting + (own != null ? own : "_" + kind);
    }

    /** Set while drawing a widget saved as its own customised copy, so its settings are read instead. */
    static final ThreadLocal<String> INSTANCE = new ThreadLocal<>();
    static final String ACTION_PINNED = "com.sauravultra.ultraglassmorphic.WIDGET_PINNED";
    private static final String[] SAVED = {"adj_", "icon_", "tap_"};

    /** Copies a widget kind's current settings (or a saved widget's, from "_p<n>") onto one placed widget, which then keeps them. */
    static void saveCopy(Context c, int kind, int id, String from) {
        copySettings(c, from != null ? from : "_" + kind, "_w" + id);
        android.content.SharedPreferences.Editor e = Weather.prefs(c).edit().putBoolean("custom_w" + id, true);
        if (from != null && from.startsWith("_p")) {  // remember which saved widget it came from, so edits reach it
            e.putString("from_w" + id, from);
        }
        e.apply();
    }

    /** After a saved widget is edited: its copies on the home screen take the new settings. */
    static void syncPreset(Context c, int presetId) {
        String from = "_p" + presetId;
        android.content.SharedPreferences p = Weather.prefs(c);
        for (java.util.Map.Entry<String, ?> en : p.getAll().entrySet()) {
            if (!en.getKey().startsWith("from_w") || !from.equals(en.getValue())) {
                continue;
            }
            String to = "_w" + en.getKey().substring(6);
            android.content.SharedPreferences.Editor e = p.edit();
            for (String k : p.getAll().keySet()) {
                boolean ours = false;
                for (String s : SAVED) {
                    ours |= k.startsWith(s);
                }
                if (ours && k.endsWith(to)) {
                    e.remove(k);
                }
            }
            e.commit();
            copySettings(c, from, to);
        }
    }

    static final String PRESETS = "saved_widgets";

    /** The widgets saved in the app: [{id, kind, name}]. */
    static org.json.JSONArray presets(Context c) {
        try {
            return new org.json.JSONArray(Weather.prefs(c).getString(PRESETS, "[]"));
        } catch (Exception e) {
            return new org.json.JSONArray();
        }
    }

    static void putPresets(Context c, org.json.JSONArray a) {
        Weather.prefs(c).edit().putString(PRESETS, a.toString()).apply();
    }

    /** Saves the kind's current settings under a name; returns the new saved widget's id. */
    static int savePreset(Context c, int kind, String name) {
        int id = Weather.prefs(c).getInt("preset_next", 1);
        Weather.prefs(c).edit().putInt("preset_next", id + 1).apply();
        copySettings(c, key("", kind), "_p" + id);   // from what is being adjusted: a widget kind or another saved widget
        org.json.JSONArray a = presets(c);
        try {
            a.put(new org.json.JSONObject().put("id", id).put("kind", kind).put("name", name));
        } catch (Exception ignored) {
            // cannot happen with these values
        }
        putPresets(c, a);
        return id;
    }

    static void deletePreset(Context c, int id) {
        org.json.JSONArray a = presets(c), keep = new org.json.JSONArray();
        for (int i = 0; i < a.length(); i++) {
            if (a.optJSONObject(i) != null && a.optJSONObject(i).optInt("id") != id) {
                keep.put(a.optJSONObject(i));
            }
        }
        putPresets(c, keep);
        android.content.SharedPreferences.Editor e = Weather.prefs(c).edit();
        for (String k : Weather.prefs(c).getAll().keySet()) {
            if (k.endsWith("_p" + id)) {
                e.remove(k);
            }
        }
        e.apply();
    }

    static void renamePreset(Context c, int id, String name) {
        org.json.JSONArray a = presets(c);
        for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.optJSONObject(i);
            if (o != null && o.optInt("id") == id) {
                try {
                    o.put("name", name);
                } catch (Exception ignored) {
                    // cannot happen
                }
            }
        }
        putPresets(c, a);
    }

    private static void copySettings(Context c, String tail, String toTail) {
        android.content.SharedPreferences p = Weather.prefs(c);
        android.content.SharedPreferences.Editor e = p.edit();
        for (java.util.Map.Entry<String, ?> en : p.getAll().entrySet()) {
            String k = en.getKey();
            boolean ours = false;
            for (String s : SAVED) {
                ours |= k.startsWith(s);
            }
            if (!ours || !k.endsWith(tail)) {
                continue;
            }
            String to = k.substring(0, k.length() - tail.length()) + toTail;
            Object val = en.getValue();
            if (val instanceof Integer) {
                e.putInt(to, (Integer) val);
            } else if (val instanceof String) {
                e.putString(to, (String) val);
            }
        }
        e.apply();
    }

    static int adjust(Context c, String setting, int kind, int min, int max) {
        return Math.max(min, Math.min(max, Weather.prefs(c).getInt(key(setting, kind), 100)));
    }

    static int hourColor(Context c, int kind) {
        return Math.max(0, Math.min(COLORS.length - 1, Weather.prefs(c).getInt(key(ADJ_HOUR_COLOR, kind), isGlassClock(kind) ? 0 : LIQUID_COLOR)));
    }

    static int minuteColor(Context c, int kind) {
        return Math.max(0, Math.min(COLORS.length - 1, Weather.prefs(c).getInt(key(ADJ_MINUTE_COLOR, kind), LIQUID_COLOR)));
    }

    /** Widgets whose weather icon size can be changed. */
    static boolean canSizeWeather(int kind) {
        return isCard(kind) || isGlassClock(kind) || isDuo(kind) || (isPlain(kind) && hasWeather(kind));
    }

    /** Shrinks the weather icon inside its box; the box itself stays where the art expects it. */
    private static void weatherIcon(Context c, RemoteViews v, int kind, float boxDp) {
        float s = adjust(c, ADJ_WEATHER, kind, 50, 150) / 100f;
        int pad = s < 1 ? px(c, boxDp * (1 - s) / 2f) : 0;
        v.setViewPadding(R.id.sky, pad, pad, pad, pad);
    }

    private static final int[] DAY = {R.id.day1, R.id.day2, R.id.day3};
    private static final int[] DAY_ICON = {R.id.day1_icon, R.id.day2_icon, R.id.day3_icon};
    private static final int[] DAY_TEMP = {R.id.day1_temp, R.id.day2_temp, R.id.day3_temp};

    private static final int[] APP = {R.id.app1, R.id.app2, R.id.app3, R.id.app4, R.id.app5};
    private static final String[] APP_PACKAGE = {"com.google.android.gm", "com.google.android.apps.maps",
            "com.google.android.youtube", "com.google.android.apps.photos", "com.google.android.apps.translate"};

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

    public static class RedClock extends Base {
        public RedClock() {
            super(RED_CLOCK);
        }
    }

    public static class RedDial extends Base {
        public RedDial() {
            super(RED_DIAL);
        }
    }

    public static class SearchStack extends Base {
        public SearchStack() {
            super(SEARCH_STACK);
        }
    }

    public static class SearchPlus extends Base {
        public SearchPlus() {
            super(SEARCH_PLUS);
        }
    }

    public static class SearchMini extends Base {
        public SearchMini() {
            super(SEARCH_MINI);
        }
    }

    public static class FluidClock extends Base {
        public FluidClock() {
            super(FLUID_CLOCK);
        }
    }

    public static class FluidStack extends Base {
        public FluidStack() {
            super(FLUID_STACK);
        }
    }

    public static class FluidDial extends Base {
        public FluidDial() {
            super(FLUID_DIAL);
        }
    }

    public static class LiquidClock extends Base {
        public LiquidClock() {
            super(LIQUID_CLOCK);
        }
    }

    public static class LiquidSearch extends Base {
        public LiquidSearch() {
            super(LIQUID_SEARCH);
        }
    }

    public static class LiquidWeather extends Base {
        public LiquidWeather() {
            super(LIQUID_WEATHER);
        }
    }

    public static class FrostClock extends Base {
        public FrostClock() {
            super(FROST_CLOCK);
        }
    }

    public static class FrostWeather extends Base {
        public FrostWeather() {
            super(FROST_WEATHER);
        }
    }

    public static class FrostCombo extends Base {
        public FrostCombo() {
            super(FROST_COMBO);
        }
    }

    public static class FrostDial extends Base {
        public FrostDial() {
            super(FROST_DIAL);
        }
    }

    public static class FrostPill extends Base {
        public FrostPill() {
            super(FROST_PILL);
        }
    }

    public static class SearchPrism extends Base {
        public SearchPrism() {
            super(SEARCH_PRISM);
        }
    }

    public static class SearchHolo extends Base {
        public SearchHolo() {
            super(SEARCH_HOLO);
        }
    }

    public static class SearchTactile extends Base {
        public SearchTactile() {
            super(SEARCH_TACTILE);
        }
    }

    public static class GlassClock extends Base {
        public GlassClock() {
            super(GLASS_CLOCK);
        }
    }

    public static class GlassClockWide extends Base {
        public GlassClockWide() {
            super(GLASS_CLOCK_WIDE);
        }
    }

    public static class GlassClockSquare extends Base {
        public GlassClockSquare() {
            super(GLASS_CLOCK_SQUARE);
        }
    }

    public static class SearchGColor extends Base {
        public SearchGColor() {
            super(SEARCH_GCOLOR);
        }
    }

    public static class SearchGEdge extends Base {
        public SearchGEdge() {
            super(SEARCH_GEDGE);
        }
    }

    public static class FrostClockCard extends Base {
        public FrostClockCard() {
            super(FROST_CLOCK_CARD);
        }
    }

    public static class FrostForecast extends Base {
        public FrostForecast() {
            super(FROST_FORECAST);
        }
    }

    public static class GlassWeather extends Base {
        public GlassWeather() {
            super(GLASS_WEATHER);
        }
    }

    public static class DarkForecast extends Base {
        public DarkForecast() {
            super(DARK_FORECAST);
        }
    }

    public static class ShapeClock extends Base {
        public ShapeClock() {
            super(SHAPE_CLOCK);
        }
    }

    public static class ShapeDigital extends Base {
        public ShapeDigital() {
            super(SHAPE_DIGITAL);
        }
    }

    public static class ShapeWeather extends Base {
        public ShapeWeather() {
            super(SHAPE_WEATHER);
        }
    }

    public static class ShapeCalendar extends Base {
        public ShapeCalendar() {
            super(SHAPE_CALENDAR);
        }
    }

    public static class ShapeSearch extends Base {
        public ShapeSearch() {
            super(SHAPE_SEARCH);
        }
    }

    public static class ShapeBattery extends Base {
        public ShapeBattery() {
            super(SHAPE_BATTERY);
        }
    }

    public static class RedGlassClock extends Base {
        public RedGlassClock() {
            super(RED_GLASS_CLOCK);
        }
    }

    public static class RedGlassDial extends Base {
        public RedGlassDial() {
            super(RED_GLASS_DIAL);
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
            if (isTicking(kind)) {
                tick(c);
            }
            if (hasWeather(kind) && Weather.hasCity(c) && Weather.isStale(c)) {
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
            } else if (ACTION_PINNED.equals(i.getAction())) {   // a customised copy was just placed
                int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
                if (id != 0) {
                    saveCopy(c, kind, id, i.getStringExtra("from"));
                    AppWidgetManager m = AppWidgetManager.getInstance(c);
                    if (m != null) {
                        draw(c, m, id, kind);
                    }
                }
            } else if (isTicking(kind) && i.getAction() != null && (ACTION_TICK.equals(i.getAction())
                    || Intent.ACTION_TIME_CHANGED.equals(i.getAction()) || Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction())
                    || Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))) {
                tick(c);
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

    static boolean hasWeather(int kind) {
        return kind == WEATHER || kind == COMBO || kind == LIQUID_WEATHER || kind == FROST_WEATHER || kind == FROST_COMBO
                || kind == LIQUID_SEARCH || kind == FROST_PILL || isDuo(kind) || isGlassClock(kind) || isCard(kind) || kind == SHAPE_WEATHER;
    }

    /** One sheet of frosted glass with white text; it follows the glass choice instead of the look. */
    static boolean isPlain(int kind) {
        return kind == LIQUID_SEARCH || (kind >= FROST_CLOCK && kind <= FROST_PILL);
    }

    /** A search bar inside a glass frame, with the weather at the right end. */
    static boolean isDuo(int kind) {
        return (kind >= SEARCH_PRISM && kind <= SEARCH_TACTILE) || kind == SEARCH_GCOLOR || kind == SEARCH_GEDGE;
    }

    /** The wide glass cards drawn whole by CardArt. */
    static boolean isCard(int kind) {
        return kind >= FROST_CLOCK_CARD && kind <= DARK_FORECAST;
    }

    /** The Shape widgets drawn whole by ShapeArt, in the look of the Glass Shapes icons. */
    static boolean isShape(int kind) {
        return kind >= SHAPE_CLOCK && kind <= SHAPE_BATTERY;
    }

    /** The red glass OnePlus clocks drawn whole by RedGlassArt; they follow the Shape theme too. */
    static boolean isRedGlass(int kind) {
        return kind == RED_GLASS_CLOCK || kind == RED_GLASS_DIAL;
    }

    /** Widgets redrawn every minute. */
    static boolean isTicking(int kind) {
        return isGlassClock(kind) || kind == FROST_CLOCK_CARD
                || kind == SHAPE_CLOCK || kind == SHAPE_DIGITAL || kind == SHAPE_CALENDAR || kind == SHAPE_BATTERY || isRedGlass(kind);
    }

    /** Big frosted digits with no panel, the hour and the day in OnePlus red. */
    static boolean isGlassClock(int kind) {
        return kind >= GLASS_CLOCK && kind <= GLASS_CLOCK_SQUARE;
    }

    static int look(Context c) {
        return Math.max(0, Math.min(WidgetArt.LOOKS.length - 1, Weather.prefs(c).getInt("look", 0)));
    }

    static int glass(Context c) {
        return Math.max(0, Math.min(WidgetArt.GLASS.length - 1, Weather.prefs(c).getInt("glass", 0)));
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
        String before = INSTANCE.get();              // the app may be editing a saved widget on this thread
        INSTANCE.set(Weather.prefs(c).getBoolean("custom_w" + id, false) ? "_w" + id : null);
        try {
            m.updateAppWidget(id, views(c, kind, w > 0 ? w : WIDTH[kind] > 0 ? WIDTH[kind] : 320, h > 0 ? h : HEIGHT[kind]));
        } finally {
            INSTANCE.set(before);
        }
    }

    static RemoteViews views(Context c, int kind, int wDp, int hDp) {
        int look = look(c), main = isPlain(kind) ? 0xFFFFFFFF : WidgetArt.textMain(look),
                soft = isPlain(kind) ? 0xFFEDEFF6 : WidgetArt.textSoft(look);
        wDp = Math.min(wDp, 520);
        hDp = Math.min(hDp, 420);
        int[] layouts = {R.layout.widget_clock, R.layout.widget_weather, R.layout.widget_combo, R.layout.widget_search,
                R.layout.widget_red_clock, R.layout.widget_red_dial, R.layout.widget_search_stack, R.layout.widget_search_plus, R.layout.widget_search_mini,
                R.layout.widget_fluid_clock, R.layout.widget_fluid_stack, R.layout.widget_fluid_dial, R.layout.widget_clock, R.layout.widget_liquid_search, R.layout.widget_weather,
                R.layout.widget_frost_clock, R.layout.widget_frost_weather, R.layout.widget_frost_combo, R.layout.widget_red_dial, R.layout.widget_frost_pill,
                R.layout.widget_search_duo, R.layout.widget_search_duo, R.layout.widget_search_duo,
                R.layout.widget_glass_clock, R.layout.widget_glass_clock, R.layout.widget_glass_clock_square,
                R.layout.widget_search_duo, R.layout.widget_search_duo,
                R.layout.widget_card, R.layout.widget_card, R.layout.widget_card, R.layout.widget_card,
                R.layout.widget_shape, R.layout.widget_shape, R.layout.widget_shape, R.layout.widget_shape,
                R.layout.widget_shape_search, R.layout.widget_shape, R.layout.widget_shape, R.layout.widget_shape};
        RemoteViews v = new RemoteViews(c.getPackageName(), layouts[kind]);
        if (!isGlassClock(kind)) {
            int nw = Math.round(wDp * adjust(c, ADJ_WIDTH, kind, 60, 100) / 100f), nh = Math.round(hDp * adjust(c, ADJ_HEIGHT, kind, 30, 100) / 100f);
            if (kind == LIQUID_SEARCH || kind == FROST_PILL) {   // the pill never gets taller than this, so the rest of the row is room Move can use
                nh = Math.min(nh, kind == LIQUID_SEARCH ? 84 : 108);
            }
            float sx = (wDp - nw) / 2f, sy = (hDp - nh) / 2f;
            float mx = Math.max(-100, Math.min(100, Weather.prefs(c).getInt(key(ADJ_SHIFT_X, kind), 0))) / 100f,
                    my = Math.max(-100, Math.min(100, Weather.prefs(c).getInt(key(ADJ_SHIFT_Y, kind), 0))) / 100f;
            v.setViewPadding(android.R.id.background, px(c, sx * (1 + mx)), px(c, sy * (1 + my)), px(c, sx * (1 - mx)), px(c, sy * (1 - my)));
            wDp = nw;
            hDp = nh;
        }
        if (isGlassClock(kind)) {
            glassClock(c, v, kind, wDp, hDp);
            return v;
        }
        if (isCard(kind)) {
            cardViews(c, v, kind, wDp, hDp);
            return v;
        }
        if (isShape(kind)) {
            shapeViews(c, v, kind, wDp, hDp);
            return v;
        }
        if (isRedGlass(kind)) {
            v.setImageViewBitmap(R.id.panel, RedGlassArt.draw(c, kind, wDp, hDp));
            v.setOnClickPendingIntent(R.id.clock_area, clockTap(c, kind));
            v.setContentDescription(R.id.clock_area, android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date()));
            return v;
        }
        v.setImageViewBitmap(R.id.panel, WidgetArt.panel(c, wDp, hDp, look, kind));

        boolean dial = kind == RED_DIAL || kind == FLUID_DIAL || kind == FROST_DIAL, fluid = kind == FLUID_CLOCK || kind == FLUID_STACK;
        if (dial) {
            boolean dark = look == 0 && !isPlain(kind);     // dark hands on the light glass
            v.setViewVisibility(R.id.dial_dark, dark ? View.VISIBLE : View.GONE);
            v.setViewVisibility(R.id.dial_light, dark ? View.GONE : View.VISIBLE);
        }
        if (dial || fluid || kind == CLOCK || kind == COMBO || kind == RED_CLOCK || kind == LIQUID_CLOCK
                || kind == FROST_CLOCK || kind == FROST_COMBO) {
            if (!dial) {
                v.setTextColor(R.id.time, main);
            }
            if (!dial && !fluid) {                   // text on the red liquid stays white
                v.setTextColor(R.id.date, soft);
            }
            v.setOnClickPendingIntent(R.id.clock_area, activity(c, 10,
                    new Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
        }
        if (isDuo(kind)) {
            duoViews(c, v, kind, wDp, hDp);
            return v;
        }
        if (hasWeather(kind) && isPlain(kind)) {
            frostWeather(c, v, kind, wDp, hDp);
        } else if (hasWeather(kind)) {
            Weather.Now n = Weather.read(c);
            v.setTextColor(R.id.temp, main);
            v.setTextColor(R.id.place, soft);
            v.setImageViewResource(R.id.sky, n != null ? n.icon : R.drawable.wx_partly);
            v.setTextViewText(R.id.temp, n != null ? n.temp + "\u00B0" : "--\u00B0");
            v.setTextViewText(R.id.place, n != null ? n.city : Weather.hasCity(c) ? "Loading" : "Tap to set city");
            if (kind != COMBO) {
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
            v.setOnClickPendingIntent(R.id.weather_area, weatherTap(c, kind));
        }
        if (kind == SEARCH || kind == SEARCH_STACK || kind == SEARCH_PLUS || kind == SEARCH_MINI
                || kind == LIQUID_SEARCH) {
            v.setTextColor(R.id.hint, soft);
            v.setInt(R.id.mic, "setColorFilter", main);
            v.setOnClickPendingIntent(R.id.search_area, search(c, "text"));
            v.setOnClickPendingIntent(kind == LIQUID_SEARCH ? R.id.mic_box : R.id.mic, search(c, "voice"));
            if (kind != SEARCH_MINI) {
                v.setInt(R.id.lens, "setColorFilter", main);
                v.setOnClickPendingIntent(kind == LIQUID_SEARCH ? R.id.lens_box : R.id.lens, search(c, "lens"));
            }
            for (int i = 0; kind == SEARCH_PLUS && i < APP.length; i++) {
                v.setOnClickPendingIntent(APP[i], search(c, "app:" + APP_PACKAGE[i]));
            }
            if (canChangeIcons(kind)) {
                icons(c, v, kind);
            }
        }
        return v;
    }

    /** Weather only at the right end, inside the round glass; the text sits at the left. */
    private static void frostWeather(Context c, RemoteViews v, int kind, int wDp, int hDp) {
        Weather.Now n = Weather.read(c);
        float[] o = WidgetArt.weatherCircle(kind, wDp, hDp, WidgetArt.tune(c, kind));
        float space = o[0] - o[2];                   // free width to the left of the circle
        boolean search = kind == LIQUID_SEARCH, pill = kind == FROST_PILL, combo = kind == FROST_COMBO;
        int area = search ? 90 : pill ? 110 : 134;    // width of weather_area in the layouts
        float right = wDp - o[0] - o[2], top = hDp / 2f - o[2] * 0.80f;
        v.setViewPadding(R.id.weather_area, px(c, area - right - o[2] * 2), px(c, top), px(c, right), px(c, top));
        weatherIcon(c, v, kind, o[2]);
        v.setImageViewResource(R.id.sky, n != null ? n.icon : R.drawable.wx_partly);
        v.setTextViewText(R.id.temp, n != null ? n.temp + "\u00B0" : "--\u00B0");
        v.setTextViewTextSize(R.id.temp, TypedValue.COMPLEX_UNIT_DIP, Math.max(8, o[2] * (search ? 0.40f : 0.36f) * adjust(c, ADJ_WEATHER_TEXT, kind, 50, 200) / 100f));
        v.setContentDescription(R.id.weather_area, n != null ? n.text + ", " + n.temp + "\u00B0, " + n.city : "Weather");

        boolean today = n != null && !n.days.isEmpty();
        String place = n != null ? n.city : Weather.hasCity(c) ? "Loading" : "Tap to set city";
        if (search) {
            v.setViewVisibility(R.id.lens_box, wDp >= 290 ? View.VISIBLE : View.GONE);
            v.setViewVisibility(R.id.hint, wDp >= 240 ? View.VISIBLE : View.GONE);
        } else if (pill) {
            v.setTextViewText(R.id.range, today ? "Today " + n.days.get(0).high + "\u00B0 / " + n.days.get(0).low + "\u00B0" : "Weather");
            v.setTextViewText(R.id.condition, n != null ? n.text + ", " + place : place);
            v.setViewVisibility(R.id.condition, hDp >= 58 ? View.VISIBLE : View.GONE);
            v.setOnClickPendingIntent(R.id.text_area, weatherTap(c, kind));
        } else if (combo) {
            v.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_DIP, Math.max(28, Math.min(56, (space - 36) / 2.65f)));
            v.setTextViewText(R.id.place, place);
            v.setViewVisibility(R.id.place, o[2] >= 46 ? View.VISIBLE : View.GONE);
        } else {
            v.setTextViewText(R.id.condition, n != null ? n.text : "Weather");
            v.setTextViewText(R.id.place, place);
            v.setTextViewText(R.id.range, today ? "High " + n.days.get(0).high + "\u00B0   Low " + n.days.get(0).low + "\u00B0" : "");
            boolean room = n != null && n.days.size() >= 4 && hDp >= 140;
            v.setViewVisibility(R.id.days, room ? View.VISIBLE : View.GONE);
            for (int i = 0; room && i < DAY.length; i++) {
                Weather.Day d = n.days.get(i + 1);
                v.setTextViewText(DAY[i], d.name);
                v.setTextViewText(DAY_TEMP[i], d.high + "\u00B0 " + d.low + "\u00B0");
            }
            v.setOnClickPendingIntent(R.id.text_area, weatherTap(c, kind));
        }
        v.setOnClickPendingIntent(R.id.weather_area, weatherTap(c, kind));
    }

    private static void duoViews(Context c, RemoteViews v, int kind, int wDp, int hDp) {
        boolean holo = kind == SEARCH_HOLO;
        int text = holo ? 0xFF4A5266 : 0xFFE8EAF2, icons = holo ? 0xFF3D5A8A : 0xFFFFFFFF, temp = holo ? 0xFF2E3650 : 0xFFFFFFFF;
        float[] g = WidgetArt.duo(wDp, hDp, WidgetArt.tune(c, kind));
        int area = 96;                               // width of weather_area in the layout
        float half = g[10] * (holo ? 0.92f : 1.05f);         // only the hologram has a weather circle
        // when the glass is moved up or down, the row inside it follows: centred in the space left after this padding
        float off = g[1] - (g[1] + (hDp - g[3])) / 2f, padTop = Math.max(0, 2 * off), padBottom = Math.max(0, -2 * off);
        v.setViewPadding(R.id.duo_row, px(c, g[4] + 6), px(c, padTop), 0, px(c, padBottom));
        v.setViewPadding(R.id.weather_area, px(c, g[8] - half - (wDp - area)), px(c, g[9] - half - padTop), px(c, wDp - g[8] - half), px(c, hDp - g[9] - half - padBottom));
        v.setTextColor(R.id.hint, text);
        v.setInt(R.id.lens, "setColorFilter", icons);
        v.setInt(R.id.mic, "setColorFilter", icons);
        v.setTextColor(R.id.temp, temp);
        v.setTextViewTextSize(R.id.temp, TypedValue.COMPLEX_UNIT_DIP, Math.max(8, half * 0.40f * adjust(c, ADJ_WEATHER_TEXT, kind, 50, 200) / 100f));
        weatherIcon(c, v, kind, half);
        v.setViewVisibility(R.id.lens_box, wDp >= 290 ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.hint, wDp >= 240 ? View.VISIBLE : View.GONE);
        Weather.Now n = Weather.read(c);
        v.setImageViewResource(R.id.sky, n != null ? n.icon : R.drawable.wx_partly);
        v.setTextViewText(R.id.temp, n != null ? n.temp + "\u00B0" : "--\u00B0");
        v.setContentDescription(R.id.weather_area, n != null ? n.text + ", " + n.temp + "\u00B0, " + n.city : "Weather");
        v.setOnClickPendingIntent(R.id.weather_area, weatherTap(c, kind));
        v.setOnClickPendingIntent(R.id.search_area, search(c, "text"));
        v.setOnClickPendingIntent(R.id.mic_box, search(c, "voice"));
        v.setOnClickPendingIntent(R.id.lens_box, search(c, "lens"));
        icons(c, v, kind);
    }

    private static void cardViews(Context c, RemoteViews v, int kind, int wDp, int hDp) {
        v.setImageViewBitmap(R.id.panel, CardArt.draw(c, kind, wDp, hDp));
        boolean clock = kind == FROST_CLOCK_CARD;
        v.setViewVisibility(R.id.clock_area, clock ? View.VISIBLE : View.GONE);
        if (clock) {
            v.setOnClickPendingIntent(R.id.clock_area, clockTap(c, kind));
        }
        String app = Weather.prefs(c).getString(key("tap_sky", kind), null);
        v.setOnClickPendingIntent(R.id.weather_area, app != null ? search(c, "app:" + app) : weatherTap(c, kind));
        Weather.Now n = Weather.read(c);
        v.setContentDescription(R.id.weather_area, n != null ? n.text + ", " + n.temp + "\u00B0, " + n.city : "Weather");
    }

    private static void shapeViews(Context c, RemoteViews v, int kind, int wDp, int hDp) {
        v.setImageViewBitmap(R.id.panel, ShapeArt.draw(c, kind, wDp, hDp));
        if (kind == SHAPE_SEARCH) {
            v.setOnClickPendingIntent(R.id.search_area, search(c, "text"));
            v.setOnClickPendingIntent(R.id.mic_box, search(c, "voice"));
            return;
        }
        PendingIntent tap;
        String about;
        if (kind == SHAPE_WEATHER) {
            Weather.Now n = Weather.read(c);
            tap = weatherTap(c, kind);
            about = n != null ? n.text + ", " + n.temp + "\u00B0, " + n.city : "Weather";
        } else if (kind == SHAPE_CALENDAR) {
            java.util.Calendar day = java.util.Calendar.getInstance();   // today, the same all day so one tap target is kept
            day.set(java.util.Calendar.HOUR_OF_DAY, 12);
            day.set(java.util.Calendar.MINUTE, 0);
            day.set(java.util.Calendar.SECOND, 0);
            day.set(java.util.Calendar.MILLISECOND, 0);
            tap = activity(c, 50, new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse("content://com.android.calendar/time/" + day.getTimeInMillis())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            about = android.text.format.DateFormat.getLongDateFormat(c).format(day.getTime());
        } else if (kind == SHAPE_BATTERY) {
            tap = activity(c, 51, new Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            about = "Battery";
        } else {
            tap = clockTap(c, kind);
            about = android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date());
        }
        v.setOnClickPendingIntent(R.id.clock_area, tap);
        v.setContentDescription(R.id.clock_area, about);
    }

    private static void glassClock(Context c, RemoteViews v, int kind, int wDp, int hDp) {
        boolean square = kind == GLASS_CLOCK_SQUARE;
        int bg = clockBg(c, kind);
        android.graphics.Bitmap sheet = bg > 0 ? WidgetArt.clockPanel(c, wDp, hDp, kind, bg - 1) : null;
        v.setViewVisibility(R.id.panel, sheet != null ? View.VISIBLE : View.GONE);
        if (sheet != null) {                          // the clock sits inside the glass, a little smaller
            v.setImageViewBitmap(R.id.panel, sheet);
            int in = px(c, 18);
            v.setViewPadding(R.id.clock_area, in, in, in, in);
            wDp = Math.max(60, wDp - 24);
            hDp = Math.max(40, hDp - 24);
        } else {
            int in = px(c, 6);
            v.setViewPadding(R.id.clock_area, in, in, in, in);
        }
        float date = square ? Math.max(12, Math.min(20, Math.min(hDp, wDp) * 0.10f))
                : Math.max(12, Math.min(22, hDp * (kind == GLASS_CLOCK ? 0.11f : 0.15f)));
        date *= adjust(c, ADJ_TOP_SIZE, kind, 50, 200) / 100f;
        date = Math.min(date, (wDp - 16) / 8.5f);       // the whole line (date, day, weather) must fit across
        for (int id : new int[]{R.id.date, R.id.day, R.id.temp}) {
            v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, date);
        }
        v.setTextViewTextSize(R.id.temp, TypedValue.COMPLEX_UNIT_DIP, date * adjust(c, ADJ_WEATHER_TEXT, kind, 50, 200) / 100f);
        float tw = Math.max(40, wDp - 12), th = Math.max(24, hDp - 14 - date * 1.45f);
        if (!square) {
            th = Math.min(th, tw * 0.42f);
        }
        float digits = adjust(c, ADJ_DIGITS, kind, 50, 100) / 100f;
        int hc = COLORS[hourColor(c, kind)], mc = COLORS[minuteColor(c, kind)];
        v.setTextColor(R.id.day, hc == GlassText.GLASS ? GLASS_TEXT : hc);
        v.setTextColor(R.id.date, mc == GlassText.GLASS ? GLASS_TEXT : mc);
        v.setTextColor(R.id.temp, mc == GlassText.GLASS ? GLASS_TEXT : mc);
        if (Build.VERSION.SDK_INT >= 31) {
            float icon = date * 0.85f * adjust(c, ADJ_WEATHER, kind, 50, 150) / 100f;
            v.setViewLayoutWidth(R.id.sky, icon, TypedValue.COMPLEX_UNIT_DIP);
            v.setViewLayoutHeight(R.id.sky, icon, TypedValue.COMPLEX_UNIT_DIP);
        }
        java.util.Calendar now = java.util.Calendar.getInstance();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(c);
        int hr = h24 ? now.get(java.util.Calendar.HOUR_OF_DAY) : now.get(java.util.Calendar.HOUR);
        if (!h24 && hr == 0) {
            hr = 12;
        }
        String hh = String.format(java.util.Locale.US, "%02d", hr),
                mm = String.format(java.util.Locale.US, "%02d", now.get(java.util.Calendar.MINUTE));
        float d = Math.min(3f, c.getResources().getDisplayMetrics().density);
        android.graphics.Bitmap liquid = Liquid.layer(c, kind, tw, th * digits);
        GlassText.SHADE.set(glassShade(c, kind));      // read by the glass drawing below, cleared after it
        GlassText.TINT_GLASS.set(redGlass(c, kind));
        GlassText.BORDER.set(digitBorder(c, kind));
        int mask = redMask(c, kind);
        int[] tint = new int[5];                      // hour 1st, hour 2nd, colon, minute 1st, minute 2nd
        for (int i = 0; i < 5; i++) {
            tint[i] = (mask & PARTS[i]) != 0 ? hc : mc;
        }
        v.setImageViewBitmap(R.id.time, square
                ? GlassText.drawTime(c, tw, th * digits, d, new String[]{hh, mm}, new int[][]{{tint[0], tint[1]}, {tint[3], tint[4]}}, liquid)
                : GlassText.drawTime(c, tw, th * digits, d, new String[]{hh + ":" + mm}, new int[][]{{tint[0], tint[1], tint[2], tint[3], tint[4]}}, liquid));
        v.setContentDescription(R.id.time, android.text.format.DateFormat.getTimeFormat(c).format(now.getTime()));
        Weather.Now n = Weather.read(c);
        boolean glassTop = glassTop(c, kind);         // the date line drawn as liquid glass instead of plain text
        v.setViewVisibility(R.id.top_glass, glassTop ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.temp_glass, glassTop ? View.VISIBLE : View.GONE);
        for (int id : new int[]{R.id.date, R.id.day, R.id.temp}) {
            v.setViewVisibility(id, glassTop ? View.GONE : View.VISIBLE);
        }
        if (glassTop) {
            java.util.Locale here = java.util.Locale.getDefault();
            String dm = new java.text.SimpleDateFormat("d MMM", here).format(now.getTime()),
                    dd = new java.text.SimpleDateFormat("EEE", here).format(now.getTime());
            v.setImageViewBitmap(R.id.top_glass, GlassText.label(c, new String[]{dm, dd}, new int[]{GlassText.GLASS, hc}, date * 1.02f, d, null));
            v.setImageViewBitmap(R.id.temp_glass, GlassText.label(c, new String[]{n != null ? n.temp + "\u00B0" : "--\u00B0"},
                    new int[]{GlassText.GLASS}, date * adjust(c, ADJ_WEATHER_TEXT, kind, 50, 200) / 100f * 1.02f, d, null));
        }
        GlassText.SHADE.remove();
        GlassText.TINT_GLASS.remove();
        GlassText.BORDER.remove();
        v.setViewVisibility(R.id.weather_area, n != null || Weather.hasCity(c) ? View.VISIBLE : View.GONE);
        v.setImageViewResource(R.id.sky, n != null ? n.icon : R.drawable.wx_partly);
        v.setTextViewText(R.id.temp, n != null ? n.temp + "\u00B0" : "--\u00B0");
        v.setOnClickPendingIntent(R.id.weather_area, weatherTap(c, kind));
        v.setOnClickPendingIntent(R.id.clock_area, clockTap(c, kind));
        icons(c, v, kind);
    }

    /** Redraws the glass clocks and asks for the next wake-up at the start of the next minute. */
    static void tick(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) {
            return;
        }
        boolean any = false;
        for (int k = 0; k < PROVIDERS.length; k++) {
            if (!isTicking(k)) {
                continue;
            }
            for (int id : m.getAppWidgetIds(new ComponentName(c, PROVIDERS[k]))) {
                draw(c, m, id, k);
                any = true;
            }
        }
        android.app.AlarmManager am = (android.app.AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        PendingIntent pi = PendingIntent.getBroadcast(c, 40, new Intent(ACTION_TICK).setClass(c, GlassClock.class), flags());
        if (!any) {
            am.cancel(pi);
            return;
        }
        long next = (System.currentTimeMillis() / 60000L + 1) * 60000L + 150;
        // RTC does not wake a sleeping phone; a missed minute is delivered as soon as the screen turns on
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setWindow(android.app.AlarmManager.RTC, next, 5000, pi);
        } else {
            am.setExact(android.app.AlarmManager.RTC, next, pi);
        }
    }

    private static int px(Context c, float dp) {


        return Math.max(0, Math.round(dp * c.getResources().getDisplayMetrics().density));
    }

    /** The clock opens the alarms, or the app picked for it in the settings. */
    private static PendingIntent clockTap(Context c, int kind) {
        String app = Weather.prefs(c).getString(key("tap_clock", kind), null);
        return app != null ? search(c, "app:" + app)
                : activity(c, 10, new Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** "package/activity" or "package": the package. */
    static String pkgOf(String app) {
        int slash = app == null ? -1 : app.indexOf('/');
        return slash > 0 ? app.substring(0, slash) : app;
    }

    /** Opens Google weather, or opens the app when no city is set yet. */
    private static PendingIntent weatherTap(Context c, int kind) {
        return Weather.hasCity(c)
                ? search(c, "weather")
                : activity(c, 21, new Intent(c, MainActivity.class).setAction("widgets").putExtra("tab", MainActivity.TAB_WIDGETS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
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
