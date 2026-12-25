package com.sauravultra.ultraglassmorphic;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.WallpaperManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Full-screen wallpapers: swipe between them, download them, or set them, also as one that scrolls with the home screens. */
final class WallpaperViewer {

    static final int REQ_SAVE = 1002;
    private static final String FOLDER = "UltraGlassmorphic";
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final MainActivity a;
    private final String[] names, titles;
    private Dialog dialog;
    private int page, waiting = -1;

    WallpaperViewer(MainActivity a, String[] names, String[] titles) {
        this.a = a;
        this.names = names;
        this.titles = titles;
    }

    void close() {
        if (dialog != null) {
            dialog.dismiss();
        }
    }

    void open(int first) {
        page = first;
        dialog = new Dialog(a, android.R.style.Theme_Black_NoTitleBar);
        FrameLayout root = new FrameLayout(a);

        LinearLayout strip = new LinearLayout(a);
        ImageView[] views = new ImageView[names.length];
        for (int i = 0; i < names.length; i++) {
            views[i] = new ImageView(a);
            views[i].setScaleType(ImageView.ScaleType.CENTER_CROP);
            views[i].setContentDescription(titles[i]);
            strip.addView(views[i], new LinearLayout.LayoutParams(1, MATCH));
        }
        TextView title = a.text("", 16f, Color.WHITE, true);
        Pager pager = new Pager(a, strip, first, p -> {
            page = p;
            title.setText(titles[p] + "   " + (p + 1) + " / " + names.length);
            int wide = a.getResources().getDisplayMetrics().widthPixels;
            for (int i = 0; i < views.length; i++) {
                if (Math.abs(i - p) <= 1) {
                    if (views[i].getTag() == null) {
                        a.loadInto(views[i], names[i], wide);
                    }
                } else if (views[i].getTag() != null) {     // keep only the neighbours in memory
                    views[i].setTag(null);
                    views[i].setImageBitmap(null);
                }
            }
        });
        root.addView(pager, new FrameLayout.LayoutParams(MATCH, MATCH));

        FrameLayout over = new FrameLayout(a);
        title.setPadding(a.dp(18), a.dp(10), a.dp(18), a.dp(10));
        title.setBackground(a.glass(0x73282A36, 22));
        FrameLayout.LayoutParams top = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        top.topMargin = a.dp(20);
        over.addView(title, top);

        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        panel.setBackground(a.glass(0x8C282A36, 30));
        LinearLayout tools = new LinearLayout(a);
        tools.addView(button("Download", true, v -> download(page)), cell(0));
        TextView scroll = button("", false, null);
        labelScroll(scroll);
        scroll.setOnClickListener(v -> {
            a.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).edit().putBoolean("scroll_wallpaper", !scrolls()).apply();
            labelScroll(scroll);
        });
        tools.addView(scroll, cell(8));
        panel.addView(tools);
        TextView hint = a.text("Set as wallpaper", 12.5f, 0xFFE3E6EE, false);
        panel.addView(hint, a.lp(WRAP, WRAP, 6, 10, 0, 6));
        LinearLayout set = new LinearLayout(a);
        set.addView(button("Home", false, v -> apply(page, WallpaperManager.FLAG_SYSTEM)), cell(0));
        set.addView(button("Lock", false, v -> apply(page, WallpaperManager.FLAG_LOCK)), cell(8));
        set.addView(button("Both", false, v -> apply(page, WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK)), cell(8));
        panel.addView(set);
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM);
        low.setMargins(a.dp(16), 0, a.dp(16), a.dp(20));
        over.addView(panel, low);
        root.addView(over, new FrameLayout.LayoutParams(MATCH, MATCH));
        over.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            return in;
        });
        dialog.setContentView(root);
        fillScreen(dialog.getWindow(), root);
        dialog.show();
    }

    /** Draws behind the status bar, navigation bar and camera cut-out. */
    private static void fillScreen(Window w, View root) {
        if (w == null) {
            return;
        }
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.setLayout(MATCH, MATCH);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams p = w.getAttributes();
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(p);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            w.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            w.setDecorFitsSystemWindows(false);
        }
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private LinearLayout.LayoutParams cell(int left) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1f);
        p.setMarginStart(a.dp(left));
        return p;
    }

    private TextView button(String s, boolean filled, View.OnClickListener tap) {
        TextView t = a.pill(s, filled);
        t.setTextColor(Color.WHITE);
        t.setPadding(a.dp(8), a.dp(10), a.dp(8), a.dp(10));
        if (!filled) {
            t.setBackground(a.glass(0x33FFFFFF, 24));
        }
        t.setOnClickListener(tap);
        return t;
    }

    private boolean scrolls() {
        return a.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE).getBoolean("scroll_wallpaper", false);
    }

    private void labelScroll(TextView t) {
        boolean on = scrolls();
        t.setText(on ? "Scrolling: on" : "Scrolling: off");
        t.setContentDescription(on ? "Wallpaper scrolls with the home screens, on" : "Wallpaper scrolls with the home screens, off");
    }

    private void tell(String s) {
        a.runOnUiThread(() -> {
            if (!a.isDestroyed()) {
                Toast.makeText(a, s, Toast.LENGTH_LONG).show();
            }
        });
    }

    private Bitmap load(int p) throws IOException {
        int id = a.getResources().getIdentifier(names[p], "drawable", a.getPackageName());
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap b = id == 0 ? null : BitmapFactory.decodeResource(a.getResources(), id, o);
        if (b == null) {
            throw new IOException("the picture could not be read");
        }
        return b;
    }

    // ---------------------------------------------------------------- set

    private void apply(int p, int where) {
        boolean wide = scrolls() && (where & WallpaperManager.FLAG_SYSTEM) != 0;
        DisplayMetrics m = new DisplayMetrics();
        a.getWindowManager().getDefaultDisplay().getRealMetrics(m);
        int sw = Math.min(m.widthPixels, m.heightPixels), sh = Math.max(m.widthPixels, m.heightPixels);
        Toast.makeText(a, "Applying " + titles[p], Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                WallpaperManager wm = WallpaperManager.getInstance(a);
                Bitmap b = load(p);
                if (!wide) {
                    wm.setBitmap(b, null, true, where);
                } else {
                    if ((where & WallpaperManager.FLAG_LOCK) != 0) {
                        wm.setBitmap(b, null, true, WallpaperManager.FLAG_LOCK);
                    }
                    // twice as wide as the screen, so the launcher has room to move it
                    int h = Math.min(b.getHeight(), Math.round(b.getWidth() * (float) sh / (2 * sw)));
                    Bitmap band = Bitmap.createBitmap(b, 0, (b.getHeight() - h) / 2, b.getWidth(), h);
                    wm.suggestDesiredDimensions(2 * sw, sh);
                    wm.setBitmap(Bitmap.createScaledBitmap(band, 2 * sw, sh, true), null, true, WallpaperManager.FLAG_SYSTEM);
                }
                tell(titles[p] + " set as wallpaper");
            } catch (Exception | OutOfMemoryError e) {
                tell("Could not set the wallpaper: " + e.getMessage());
            }
        }).start();
    }

    // ---------------------------------------------------------------- download

    private void download(int p) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && a.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            waiting = p;
            a.requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_SAVE);
            return;
        }
        new Thread(() -> {
            try {
                save(p);
                tell(titles[p] + " saved in Pictures/" + FOLDER);
            } catch (Exception | OutOfMemoryError e) {
                tell("Could not save the wallpaper: " + e.getMessage());
            }
        }).start();
    }

    void onPermission(boolean granted) {
        int p = waiting;
        waiting = -1;
        if (granted && p >= 0) {
            download(p);
        } else if (!granted) {
            tell("Storage permission is needed to save wallpapers");
        }
    }

    private void save(int p) throws IOException {
        String file = names[p].replaceFirst("^wp_\\d+_", "") + ".jpg";
        Bitmap b = load(p);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver r = a.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, file);
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + FOLDER);
            v.put(MediaStore.Images.Media.IS_PENDING, 1);
            Uri uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) {
                throw new IOException("no storage available");
            }
            try (OutputStream out = r.openOutputStream(uri)) {
                write(b, out);
            } catch (IOException | RuntimeException e) {
                r.delete(uri, null, null);
                throw e;
            }
            ContentValues done = new ContentValues();
            done.put(MediaStore.Images.Media.IS_PENDING, 0);
            r.update(uri, done, null, null);
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER);
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IOException("the folder could not be created");
            }
            File f = new File(dir, file);
            try (OutputStream out = new FileOutputStream(f)) {
                write(b, out);
            }
            MediaScannerConnection.scanFile(a.getApplicationContext(), new String[]{f.getPath()}, null, null);
        }
    }

    private static void write(Bitmap b, OutputStream out) throws IOException {
        if (out == null || !b.compress(Bitmap.CompressFormat.JPEG, 96, out)) {
            throw new IOException("the file could not be written");
        }
    }

    // ---------------------------------------------------------------- swiping

    private interface OnPage {
        void show(int page);
    }

    /** A row of full-width pages that always comes to rest on one of them. */
    @SuppressLint("ViewConstructor")
    private static final class Pager extends HorizontalScrollView {
        private final LinearLayout strip;
        private final OnPage listener;
        private int page;
        private boolean flung, placing = true;

        Pager(Context c, LinearLayout strip, int first, OnPage listener) {
            super(c);
            this.strip = strip;
            this.listener = listener;
            page = first;
            setHorizontalScrollBarEnabled(false);
            setOverScrollMode(OVER_SCROLL_NEVER);
            setLayoutDirection(LAYOUT_DIRECTION_LTR);
            setFillViewport(true);
            addView(strip, new LayoutParams(WRAP, MATCH));
            listener.show(first);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            placing = true;
            post(() -> {
                for (int i = 0; i < strip.getChildCount(); i++) {
                    View v = strip.getChildAt(i);
                    v.getLayoutParams().width = w;
                    v.requestLayout();
                }
                post(() -> {
                    scrollTo(page * w, 0);
                    placing = false;
                });
            });
        }

        @Override
        protected void onScrollChanged(int l, int t, int ol, int ot) {
            super.onScrollChanged(l, t, ol, ot);
            int now = getWidth() == 0 ? page : clamp(Math.round(l / (float) getWidth()));
            if (!placing && now != page) {
                page = now;
                listener.show(now);
            }
        }

        private int start;

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                start = page;
            }
            return super.onInterceptTouchEvent(e);
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int act = e.getActionMasked();
            boolean end = act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL;
            if (end) {
                flung = false;
            }
            boolean used = super.onTouchEvent(e);
            if (end && !flung) {
                smoothScrollTo(page * getWidth(), 0);
            }
            return used;
        }

        @Override
        public void fling(int velocity) {
            flung = true;
            smoothScrollTo(clamp(start + (velocity > 0 ? 1 : -1)) * getWidth(), 0);
        }

        @Override
        protected int computeScrollDeltaToGetChildRectOnScreen(Rect r) {
            return 0;                                // focus never moves the pages
        }

        private int clamp(int p) {
            return Math.max(0, Math.min(strip.getChildCount() - 1, p));
        }
    }
}
