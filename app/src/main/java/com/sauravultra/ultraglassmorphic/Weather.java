package com.sauravultra.ultraglassmorphic;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Weather from Open-Meteo (no account or key). The city is typed by the user, so no location permission is needed. */
final class Weather {

    static final long STALE_MS = 25 * 60 * 1000L;

    static final class City {
        String name, region;
        double lat, lon;
    }

    static final class Day {
        String name;
        int icon, high, low, rain = -1;
    }

    static final class Now {
        String city, text;
        int temp, icon, wind = -1, humidity = -1, rain = -1;
        List<Day> days = new ArrayList<>();
    }

    private Weather() {
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("widgets", Context.MODE_PRIVATE);
    }

    static boolean hasCity(Context c) {
        return prefs(c).contains("lat");
    }

    static boolean isStale(Context c) {
        String s = prefs(c).getString("weather", null);
        if (s != null && !s.contains("relative_humidity_2m")) {
            return true;                             // saved before wind, rain and humidity were asked for
        }
        return Math.abs(System.currentTimeMillis() - prefs(c).getLong("weather_time", 0)) > STALE_MS;
    }

    static void setCity(Context c, City city) {
        prefs(c).edit().putString("city", city.name).putString("lat", String.valueOf(city.lat))
                .putString("lon", String.valueOf(city.lon)).remove("weather").remove("weather_time").apply();
    }

    static List<City> search(String query) throws Exception {
        JSONObject o = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=6&name="
                + URLEncoder.encode(query, "UTF-8")));
        List<City> out = new ArrayList<>();
        JSONArray a = o.optJSONArray("results");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject r = a.getJSONObject(i);
            City city = new City();
            city.name = r.optString("name");
            String state = r.optString("admin1"), country = r.optString("country");
            city.region = state.isEmpty() ? country : country.isEmpty() ? state : state + ", " + country;
            city.lat = r.getDouble("latitude");
            city.lon = r.getDouble("longitude");
            out.add(city);
        }
        return out;
    }

    /** Downloads and stores the forecast. Call off the main thread. */
    static void fetch(Context c) throws Exception {
        SharedPreferences p = prefs(c);
        String lat = p.getString("lat", null), lon = p.getString("lon", null);
        if (lat == null || lon == null) {
            return;
        }
        String body = get("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,weather_code,is_day,relative_humidity_2m,wind_speed_10m"
                + "&daily=temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max"
                + (p.getBoolean("fahrenheit", false) ? "&wind_speed_unit=mph" : "") + "&timezone=auto&forecast_days=7");
        new JSONObject(body).getJSONObject("current");              // only keep a complete answer
        if (lat.equals(p.getString("lat", null))) {                 // the city may have changed meanwhile
            p.edit().putString("weather", body).putLong("weather_time", System.currentTimeMillis()).apply();
        }
    }

    static Now read(Context c) {
        SharedPreferences p = prefs(c);
        String s = p.getString("weather", null);
        if (s == null) {
            return null;
        }
        try {
            JSONObject o = new JSONObject(s), cur = o.getJSONObject("current"), daily = o.getJSONObject("daily");
            boolean f = p.getBoolean("fahrenheit", false);
            Now n = new Now();
            n.city = p.getString("city", "");
            n.temp = deg(cur.getDouble("temperature_2m"), f);
            int code = cur.getInt("weather_code");
            n.icon = icon(code, cur.optInt("is_day", 1) == 1);
            n.text = text(code);
            n.wind = cur.has("wind_speed_10m") ? (int) Math.round(cur.optDouble("wind_speed_10m", 0)) : -1;
            n.humidity = cur.has("relative_humidity_2m") ? cur.optInt("relative_humidity_2m", -1) : -1;
            JSONArray rain = daily.optJSONArray("precipitation_probability_max");
            JSONArray t = daily.getJSONArray("time"), hi = daily.getJSONArray("temperature_2m_max"),
                    lo = daily.getJSONArray("temperature_2m_min"), wc = daily.getJSONArray("weather_code");
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.US), out = new SimpleDateFormat("EEE", Locale.getDefault());
            for (int i = 0; i < t.length(); i++) {
                Day d = new Day();
                Date date = in.parse(t.getString(i));
                d.name = date == null ? "" : out.format(date);
                d.high = deg(hi.getDouble(i), f);
                d.low = deg(lo.getDouble(i), f);
                d.icon = icon(wc.getInt(i), true);
                d.rain = rain != null && !rain.isNull(i) ? rain.optInt(i, -1) : -1;
                n.days.add(d);
            }
            n.rain = n.days.isEmpty() ? -1 : n.days.get(0).rain;
            return n;
        } catch (Exception e) {
            return null;
        }
    }

    private static int deg(double celsius, boolean f) {
        return (int) Math.round(f ? celsius * 9 / 5 + 32 : celsius);
    }

    private static int icon(int code, boolean day) {
        if (code <= 1) return day ? R.drawable.wx_sun : R.drawable.wx_moon;
        if (code == 2) return day ? R.drawable.wx_partly : R.drawable.wx_partly_night;
        if (code == 3) return R.drawable.wx_cloud;
        if (code == 45 || code == 48) return R.drawable.wx_fog;
        if (code >= 95) return R.drawable.wx_storm;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return R.drawable.wx_snow;
        return R.drawable.wx_rain;
    }

    private static String text(int code) {
        if (code == 0) return "Clear";
        if (code == 1) return "Mostly clear";
        if (code == 2) return "Partly cloudy";
        if (code == 3) return "Cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 95) return "Thunderstorm";
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return "Snow";
        if (code >= 51 && code <= 57) return "Drizzle";
        if (code >= 80) return "Showers";
        return "Rain";
    }

    private static String get(String address) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        try {
            if (c.getResponseCode() != 200) {
                throw new IOException("server answered " + c.getResponseCode());
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = r.readLine()) != null) {
                    sb.append(line);
                }
            }
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }
}
