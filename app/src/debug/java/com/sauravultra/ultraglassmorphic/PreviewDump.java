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
        int[] kinds = {Widgets.FROST_CLOCK_CARD, Widgets.FROST_FORECAST, Widgets.GLASS_WEATHER, Widgets.DARK_FORECAST};
        String[] names = {"frost_card", "frost_forecast", "glass_weather", "dark_forecast"};
        int[][] size = {{330, 170}, {330, 170}, {330, 170}, {330, 180}};
        float density = getResources().getDisplayMetrics().density;
        FrameLayout root = new FrameLayout(this);
        setContentView(root);
        View[] views = new View[kinds.length];
        for (int i = 0; i < kinds.length; i++) {        // on screen, so the clocks show the time
            views[i] = Widgets.views(this, kinds[i], size[i][0], size[i][1]).apply(this, root);
            views[i].setAlpha(0.01f);
            root.addView(views[i], new FrameLayout.LayoutParams(Math.round(size[i][0] * density), Math.round(size[i][1] * density)));
        }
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
