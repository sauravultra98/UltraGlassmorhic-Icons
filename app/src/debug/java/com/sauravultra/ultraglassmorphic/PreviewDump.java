package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import java.io.File;
import java.io.FileOutputStream;

/** Debug builds only: draws the real widget views into PNG files, used as the widget picker previews. */
public class PreviewDump extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int[] sk = {Widgets.SHAPE_CLOCK, Widgets.SHAPE_DIGITAL, Widgets.SHAPE_WEATHER, Widgets.SHAPE_CALENDAR, Widgets.SHAPE_SEARCH, Widgets.SHAPE_BATTERY,
                Widgets.RED_GLASS_CLOCK, Widgets.RED_GLASS_DIAL};
        String[] sn = {"shape_clock", "shape_digital", "shape_weather", "shape_calendar", "shape_search", "shape_battery",
                "redglass_clock", "redglass_dial"};
        int[][] ss = {{170, 170}, {330, 150}, {330, 160}, {170, 170}, {330, 74}, {170, 170},
                {330, 160}, {170, 170}};
        String[] tn = {"", "_duo", "_milk", "_blur"};
        int n = 3 + sk.length * 4;
        int[] kinds = new int[n];
        int[] themes = new int[n];
        String[] names = new String[n];
        int[][] size = new int[n][];
        kinds[0] = Widgets.GLASS_CLOCK; names[0] = "glass_clock"; size[0] = new int[]{330, 170};
        kinds[1] = Widgets.FROST_CLOCK_CARD; names[1] = "frost_card"; size[1] = new int[]{330, 170};
        kinds[2] = Widgets.SEARCH_PRISM; names[2] = "search_prism"; size[2] = new int[]{330, 140};
        for (int t = 0; t < 4; t++) {
            for (int k = 0; k < sk.length; k++) {
                int i = 3 + t * sk.length + k;
                kinds[i] = sk[k]; themes[i] = t; names[i] = sn[k] + tn[t]; size[i] = ss[k];
            }
        }
        try {                                        // test the liquid background with the first app wallpaper
            String wall = getResources().getStringArray(R.array.wallpapers)[0];
            int id = getResources().getIdentifier(wall, "drawable", getPackageName());
            Liquid.save(this, android.graphics.BitmapFactory.decodeResource(getResources(), id), Liquid.file(this, 2));
            android.content.SharedPreferences.Editor e = Weather.prefs(this).edit();
            e.putInt(Widgets.ADJ_GLASS_SHADE + "_" + Widgets.GLASS_CLOCK, 30);
            e.putInt(Widgets.ADJ_RED_GLASS + "_" + Widgets.GLASS_CLOCK, 100);
            e.putInt(Widgets.ADJ_RED_MASK + "_" + Widgets.GLASS_CLOCK, Widgets.PART_H1 | Widgets.PART_COLON);
            e.putInt(Widgets.ADJ_DIGIT_BORDER + "_" + Widgets.GLASS_CLOCK, 150);
            e.putInt(Widgets.ADJ_CLOCK_BG + "_" + Widgets.GLASS_CLOCK, 1);
            e.putInt(Widgets.ADJ_TOP_STYLE + "_" + Widgets.GLASS_CLOCK, 1);
            e.putInt(Widgets.ADJ_RED_GLASS + "_" + Widgets.FROST_CLOCK_CARD, 100);
            e.putInt(Widgets.ADJ_RED_MASK + "_" + Widgets.FROST_CLOCK_CARD, Widgets.PART_H1 | Widgets.PART_H2);
            e.putInt(Widgets.ADJ_HOUR_COLOR + "_" + Widgets.FROST_CLOCK_CARD, 0);
            e.putInt("shape_theme", 0);                  // Shape Glass for all; the last three show the other themes
            e.apply();
        } catch (Exception ignored) {
        }
        float density = getResources().getDisplayMetrics().density;
        FrameLayout root = new FrameLayout(this);
        setContentView(root);
        View[] views = new View[kinds.length];
        for (int i = 0; i < kinds.length; i++) {        // on screen, so the clocks show the time
            if (i >= 3) {                             // each Shape widget in all four themes
                Weather.prefs(this).edit().putInt(Widgets.ADJ_SHAPE_THEME + "_" + kinds[i], themes[i] + 1).commit();
            }
            views[i] = Widgets.views(this, kinds[i], size[i][0], size[i][1]).apply(this, root);
            views[i].setAlpha(0.01f);
            root.addView(views[i], new FrameLayout.LayoutParams(Math.round(size[i][0] * density), Math.round(size[i][1] * density)));
        }
        android.content.SharedPreferences.Editor clear = Weather.prefs(this).edit();   // back to the theme for all
        for (int k : sk) clear.remove(Widgets.ADJ_SHAPE_THEME + "_" + k);
        clear.commit();
        root.postDelayed(() -> {
            Bitmap[] shots = new Bitmap[views.length];
            for (int i = 0; i < views.length; i++) {
                views[i].setAlpha(1f);
                shots[i] = Bitmap.createBitmap(views[i].getWidth(), views[i].getHeight(), Bitmap.Config.ARGB_8888);
                views[i].draw(new Canvas(shots[i]));
            }
            new Thread(() -> {                       // files are written off the main thread
                for (int i = 0; i < shots.length; i++) {
                    try (FileOutputStream out = new FileOutputStream(new File(getFilesDir(), "widget_preview_" + names[i] + ".png"))) {
                        shots[i].compress(Bitmap.CompressFormat.PNG, 100, out);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
                runOnUiThread(this::finish);
            }).start();
        }, 1500);
    }
}
