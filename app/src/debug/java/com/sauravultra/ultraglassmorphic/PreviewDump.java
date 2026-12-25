package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;

/** Debug builds only: draws the real widget views into PNG files, used as the widget picker previews. */
public class PreviewDump extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int[] kinds = {Widgets.SEARCH_PRISM, Widgets.SEARCH_HOLO, Widgets.SEARCH_TACTILE, Widgets.GLASS_CLOCK, Widgets.GLASS_CLOCK_WIDE, Widgets.GLASS_CLOCK_SQUARE};
        String[] names = {"search_prism", "search_holo", "search_tactile", "glass_clock", "glass_clock_wide", "glass_clock_square"};
        int[][] size = {{330, 88}, {330, 88}, {330, 88}, {330, 170}, {330, 88}, {180, 180}};
        float density = getResources().getDisplayMetrics().density;
        Bitmap[] shots = new Bitmap[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            View v = Widgets.views(this, kinds[i], size[i][0], size[i][1]).apply(this, null);
            int w = Math.round(size[i][0] * density), h = Math.round(size[i][1] * density);
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
            shots[i] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(shots[i]));
        }
        new Thread(() -> {                           // files are written off the main thread
            for (int i = 0; i < shots.length; i++) {
                try (FileOutputStream out = new FileOutputStream(new File(getFilesDir(), "widget_preview_" + names[i] + ".png"))) {
                    shots[i].compress(Bitmap.CompressFormat.PNG, 100, out);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
            runOnUiThread(this::finish);
        }).start();
    }
}
