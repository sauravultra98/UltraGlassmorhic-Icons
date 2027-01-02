package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.app.Dialog;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String ACTION_PICK_ICON = "org.adw.launcher.icons.ACTION_PICK_ICON";

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private static final String[] VARIANT_SUFFIXES = {"", "_v4", "_duo", "_blur", "_milk", "_night", "_layer", "_shape", "_duo2", "_shape2"};
    private static final String[] VARIANT_LABELS = {
            "Glass", "Glass Badge",
            "Duo Glass", "Frost Blur", "Milk Glass", "Night Glass", "Layer Glass", "Shape Glass", "Duo Glass 2", "Shape Glass 2"
    };

    static final int TAB_ICONS = 0, TAB_WALLS = 1, TAB_WIDGETS = 2, TAB_ABOUT = 3;
    private static final String[] TAB_LABELS = {"Icons", "Walls", "Widgets", "About"};

    // Colours follow the system light / dark mode
    boolean isDark;
    int glassFill, glassStrong, glassRim, textPrimary, textSecondary, accent, dialogFill;

    private Updater updater;
    private WallpaperViewer viewer;
    private LinearLayout widgetPreviews;
    private LinearLayout adjustBox;
    private LinearLayout adjustPreview;
    private LinearLayout pinnedPreview;
    private boolean newOnly = false;
    private TextView newChip;
    // newest icons first; add each release's icons at the top
    private static final String[] NEW_ICONS = {
            "duo_bank", "duo_cart", "duo_rocket", "duo_bolt", "duo_cloud", "duo_lock", "duo_key", "duo_bell", "duo_gift", "duo_compass", "duo_mic", "duo_headphones", "duo_book", "duo_bulb", "duo_home", "duo_car", "duo_plane", "duo_food", "duo_coffee", "duo_fitness", "duo_leaf", "duo_star", "duo_globe", "duo_code", "duo_translate", "duo_scan", "duo_wifi", "duo_battery", "duo_podcast", "duo_news",
            "duo_award", "duo_bubbles", "duo_brush", "duo_folder_video", "duo_pie", "duo_play", "duo_puzzle", "duo_sliders", "duo_tag", "duo_tasks",
            "duo_analytics", "duo_browser", "duo_calendar", "duo_camera", "duo_chat", "duo_clock", "duo_docs", "duo_download", "duo_files",
            "duo_gallery", "duo_games", "duo_heart", "duo_mail", "duo_maps", "duo_music", "duo_notes", "duo_phone", "duo_settings",
            "duo_shield", "duo_shop", "duo_stats", "duo_video", "duo_wallet", "duo_weather",
            "camera_alt20", "camera_alt21", "camera_alt22",
            "gboard_alt3", "gboard_alt4", "gboard_alt5", "gboard_alt6",
            "flow_alt3", "flow_alt4", "flow_alt5", "flow_alt6",
            "google_alt4", "google_alt5", "google_alt6", "google_alt7",
            "camera_alt17", "camera_alt18", "camera_alt19"
    };
    private int adjustKind = -1;
    private boolean weatherIconsOpen;
    private static final String[] WX_SETS = {"glass", "flat", "line", "neon", "bold3d"};
    private static final String[] WX_SET_NAMES = {"Glass", "Flat", "Line", "Neon", "3D"};
    private static final int REQ_ICON = 7301;
    private static final int REQ_LIQUID = 7302;
    private int liquidKind = -1;
    private boolean liquidWaiting;
    private TextView[] liquidSet;
    private LinearLayout savedBox;
    private LinearLayout pickRow;
    private View pickView;
    private int editPreset;                           // the saved widget being edited, 0 for none

    private interface Named {
        void done(String name);
    }
    private int iconKind;
    private String iconSlot;
    private int activeVariantIndex = 0;
    private int activeTab = TAB_ICONS;
    private boolean pickMode = false;

    private String[] iconNames = {};
    private String[] wallNames = {};
    private String[] wallTitles = {};
    private final Map<String, String> labels = new HashMap<>();

    private IconAdapter iconAdapter;
    private EditText iconSearch;
    private ScrollView catScroll;
    private LinearLayout catList;
    private LinearLayout gridBox;
    private TextView gridTitle;
    private String openCat;
    private final java.util.LinkedHashMap<String, List<String>> cats = new java.util.LinkedHashMap<>();
    private final View[] pages = new View[4];
    private final TextView[] tabs = new TextView[4];
    private final TextView[] chips = new TextView[VARIANT_LABELS.length];
    private TextView countTv;
    private GridView iconGrid;

    private final ExecutorService loader = Executors.newFixedThreadPool(3);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LruCache<String, Bitmap> cache;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initThemePalette();
        updater = new Updater(this);
        cache = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 6)) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount();
            }
        };
        pickMode = getIntent() != null && ACTION_PICK_ICON.equals(getIntent().getAction());
        String saved = getSharedPreferences("ui_prefs", MODE_PRIVATE).getString("style", "");
        activeVariantIndex = Math.max(0, java.util.Arrays.asList(VARIANT_SUFFIXES).indexOf(saved));

        Resources res = getResources();
        iconNames = res.getStringArray(R.array.icon_pack);
        String[] names = res.getStringArray(R.array.icon_labels);
        for (int i = 0; i < iconNames.length && i < names.length; i++) {
            labels.put(iconNames[i], names[i]);
        }
        wallNames = res.getStringArray(R.array.wallpapers);
        wallTitles = res.getStringArray(R.array.wallpaper_titles);
        viewer = new WallpaperViewer(this, wallNames, wallTitles);

        FrameLayout root = new FrameLayout(this);
        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setImageResource(isDark ? R.drawable.app_bg_dark : R.drawable.app_bg_light);
        root.addView(bg, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (Build.VERSION.SDK_INT >= 31) {          // blur the background so everything sits on frosted glass
            bg.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(dp(30), dp(30), android.graphics.Shader.TileMode.CLAMP));
        }
        View frost = new View(this);
        frost.setBackgroundColor(isDark ? 0x8C0E1124 : 0x73FFFFFF);
        root.addView(frost, new FrameLayout.LayoutParams(MATCH, MATCH));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.addView(buildHeader());

        FrameLayout content = new FrameLayout(this);
        pages[TAB_ICONS] = buildIconsPage();
        pages[TAB_WALLS] = buildWallpapersPage();
        pages[TAB_WIDGETS] = buildWidgetsPage();
        pages[TAB_ABOUT] = buildAboutPage();
        for (View p : pages) {
            content.addView(p, new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        column.addView(content, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        column.addView(buildTabBar());
        root.addView(column, new FrameLayout.LayoutParams(MATCH, MATCH));

        // Keep clear of the status bar, navigation bar, camera cut-out and keyboard
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets in = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                column.setPadding(in.left, in.top, in.right, in.bottom);
            } else {
                column.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (!isDark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        root.setSystemUiVisibility(flags);
        setContentView(root);
        switchTab(pickMode ? TAB_ICONS : startTab(getIntent()));

        if (!pickMode && updater.autoCheck()) {
            updater.check(true);
        }
        if (Weather.hasCity(this) && Weather.isStale(this)) {
            loadWeather(false);
        }
    }

    private int startTab(Intent i) {
        int t = i == null ? TAB_ICONS : i.getIntExtra("tab", TAB_ICONS);
        return t >= 0 && t < TAB_LABELS.length ? t : TAB_ICONS;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!pickMode) {
            switchTab(startTab(intent));
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == Updater.REQ_INSTALL) {
            updater.onSettingsClosed();
        } else if (request == REQ_ICON && result == RESULT_OK && data != null && data.getData() != null && iconSlot != null) {
            saveIconPicture(data.getData(), iconKind, iconSlot);
        } else if (request == REQ_LIQUID && result == RESULT_OK && data != null && data.getData() != null && liquidKind >= 0) {
            saveLiquidPicture(data.getData(), liquidKind);
        }
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == REQ_LIQUID && liquidKind >= 0) {
            useWallpaper(liquidKind, true);
            return;
        }
        if (request == WallpaperViewer.REQ_SAVE) {
            viewer.onPermission(results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED);
        }
    }

    /** Also look for an update when coming back to the app, not only when it starts fresh. */
    @Override
    protected void onResume() {
        super.onResume();
        long last = getSharedPreferences("ota_prefs", MODE_PRIVATE).getLong("last_check", 0);
        if (!pickMode && updater != null && updater.autoCheck() && System.currentTimeMillis() - last > 10 * 60 * 1000L) {
            updater.check(true);
        }
        if (liquidWaiting && liquidKind >= 0) {       // back from the all files access screen
            liquidWaiting = false;
            useWallpaper(liquidKind, true);
        } else if (Liquid.file(this, 1).exists()) {    // the wallpaper may have changed since the copy was made
            Context app = getApplicationContext();
            loader.execute(() -> {
                if (Liquid.refreshIfChanged(app)) {
                    ui.post(this::refreshWidgets);
                }
            });
        }
    }

    private void setLiquid(int k, int src) {
        Weather.prefs(this).edit().putInt(Widgets.key(Liquid.SRC, k), src).apply();
        if (liquidSet != null && adjustKind == k) {
            styleSet(liquidSet, src);
        }
        refreshWidgets();
    }

    /** Copies the wallpaper for the liquid background; newer Android asks for all files access first. */
    private void useWallpaper(int k, boolean retry) {
        liquidKind = k;
        Context app = getApplicationContext();
        loader.execute(() -> {
            boolean ok;
            try {
                Liquid.copyWallpaper(app);
                ok = true;
            } catch (Throwable e) {
                ok = false;
            }
            boolean done = ok;
            ui.post(() -> {
                if (done) {
                    setLiquid(k, 1);
                } else if (retry) {
                    android.widget.Toast.makeText(this, "Could not read the wallpaper. Choose My picture and pick your wallpaper image instead.", android.widget.Toast.LENGTH_LONG).show();
                } else if (Build.VERSION.SDK_INT >= 30) {
                    liquidWaiting = true;
                    android.widget.Toast.makeText(this, "Allow all files access so widgets can show your wallpaper", android.widget.Toast.LENGTH_LONG).show();
                    try {
                        startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Exception e) {
                        try {
                            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                        } catch (Exception e2) {
                            liquidWaiting = false;
                        }
                    }
                } else {
                    requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_LIQUID);
                }
            });
        });
    }

    private void saveLiquidPicture(android.net.Uri uri, int k) {
        Context app = getApplicationContext();
        loader.execute(() -> {
            boolean ok = false;
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    BitmapFactory.decodeStream(in, null, o);
                }
                int sample = 1;
                while (Math.min(o.outWidth, o.outHeight) / (sample * 2) >= 720) {
                    sample *= 2;
                }
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = sample;
                Bitmap b;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    b = BitmapFactory.decodeStream(in, null, o2);
                }
                if (b != null) {
                    Liquid.save(app, b, Liquid.file(app, 2));
                    ok = true;
                }
            } catch (Exception ignored) {
                // reported below
            }
            boolean done = ok;
            ui.post(() -> {
                if (done) {
                    setLiquid(k, 2);
                } else {
                    android.widget.Toast.makeText(this, "Could not open that picture", android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        viewer.close();
        updater.close();
        loader.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (activeTab == TAB_ICONS && closeCategory()) {
            return;
        }
        if (activeTab != TAB_ICONS) {
            switchTab(TAB_ICONS);
        } else {
            super.onBackPressed();
        }
    }

    // ---------------------------------------------------------------- look

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void initThemePalette() {
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        int look = getSharedPreferences("ui_prefs", MODE_PRIVATE).getInt("app_look", 0);   // 0 follows the phone, 1 light, 2 dark
        isDark = look == 2 || (look == 0 && night == Configuration.UI_MODE_NIGHT_YES);
        // frosted panels: thick enough to read on, still letting the blurred background through
        glassFill = isDark ? 0x5C262C48 : 0xB8FFFFFF;
        glassStrong = isDark ? 0xE6171B30 : 0xF0FFFFFF;
        glassRim = isDark ? 0x47FFFFFF : 0xF2FFFFFF;
        textPrimary = isDark ? 0xFFF7F8FF : 0xFF14172B;
        textSecondary = isDark ? 0xFFB9C0DA : 0xFF525A78;
        accent = 0xFF5B4BFF;
        dialogFill = isDark ? 0xF21A1E35 : 0xF7FFFFFF;
    }

    GradientDrawable glass(int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(Math.max(1, dp(1)), glassRim);
        return g;
    }

    private GradientDrawable solid(int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    TextView text(String s, float sp, int colour, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(colour);
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return t;
    }

    TextView pill(String s, boolean filled) {
        TextView t = text(s, 14f, filled ? Color.WHITE : textPrimary, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(48));
        t.setPadding(dp(18), dp(10), dp(18), dp(10));
        t.setBackground(filled ? solid(accent, 24) : glass(glassFill, 24));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    LinearLayout.LayoutParams lp(int w, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private void roundCorners(View v, float radiusDp) {
        final int r = dp(radiusDp);
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
            }
        });
        v.setClipToOutline(true);
    }

    // ---------------------------------------------------------------- screens

    private View buildHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(14), dp(20), dp(10));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher_pack);
        row.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(12), 0, dp(8), 0);
        TextView title = text(pickMode ? "Pick an icon" : "UltraGlassmorphic", 20f, textPrimary, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(title);
        countTv = text(iconNames.length + " icons, " + VARIANT_LABELS.length + " styles", 12.5f, textSecondary, false);
        titles.addView(countTv);
        row.addView(titles, new LinearLayout.LayoutParams(0, WRAP, 1f));

        TextView ver = text("v" + versionName(), 12f, textPrimary, true);
        ver.setPadding(dp(12), dp(6), dp(12), dp(6));
        ver.setBackground(glass(glassFill, 16));
        row.addView(ver);
        return row;
    }

    private View buildIconsPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        EditText search = new EditText(this);
        search.setHint("Search apps");
        search.setTextSize(15f);
        search.setTextColor(textPrimary);
        search.setHintTextColor(textSecondary);
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setPadding(dp(18), 0, dp(18), 0);
        iconSearch = search;
        search.setBackground(glass(glassFill, 24));
        search.setOnEditorActionListener((v, id, e) -> {
            InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) {
                im.hideSoftInputFromWindow(v.getWindowToken(), 0);
            }
            v.clearFocus();
            return true;
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                showIconBody();
            }
        });
        page.addView(search, lp(MATCH, dp(48), 16, 4, 16, 10));

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setPadding(dp(16), 0, dp(8), 0);
        for (int i = 0; i < VARIANT_LABELS.length; i++) {
            final int vi = i;
            TextView chip = pill(VARIANT_LABELS[i], false);
            chip.setTextSize(13f);
            chip.setMinHeight(dp(40));
            chip.setPadding(dp(16), dp(8), dp(16), dp(8));
            chip.setOnClickListener(v -> {
                activeVariantIndex = vi;
                getSharedPreferences("ui_prefs", MODE_PRIVATE).edit().putString("style", VARIANT_SUFFIXES[vi]).apply();
                styleChips();
                iconAdapter.notifyDataSetChanged();
                fillCategories();
            });
            chips[i] = chip;
            chipRow.addView(chip, lp(WRAP, WRAP, 0, 0, 8, 0));
        }
        chipScroll.addView(chipRow);
        page.addView(chipScroll, lp(MATCH, WRAP, 0, 0, 0, 8));
        styleChips();

        iconGrid = new GridView(this);
        iconGrid.setNumColumns(GridView.AUTO_FIT);
        iconGrid.setColumnWidth(dp(80));
        iconGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        iconGrid.setVerticalSpacing(dp(10));
        iconGrid.setHorizontalSpacing(dp(4));
        iconGrid.setPadding(dp(12), dp(4), dp(12), dp(16));
        iconGrid.setClipToPadding(false);
        iconGrid.setVerticalScrollBarEnabled(false);
        iconGrid.setFastScrollEnabled(true);
        iconAdapter = new IconAdapter();
        iconGrid.setAdapter(iconAdapter);
        iconGrid.setOnItemClickListener((parent, view, position, id) -> showVariantDialog(iconAdapter.getItem(position)));

        // categories first (Latest, All, Google, Games...); a tap opens one as a grid
        FrameLayout body = new FrameLayout(this);
        catScroll = new ScrollView(this);
        catScroll.setVerticalScrollBarEnabled(false);
        catList = new LinearLayout(this);
        catList.setOrientation(LinearLayout.VERTICAL);
        catList.setPadding(dp(12), 0, dp(12), dp(16));
        catScroll.addView(catList);
        body.addView(catScroll, new FrameLayout.LayoutParams(MATCH, MATCH));
        gridBox = new LinearLayout(this);
        gridBox.setOrientation(LinearLayout.VERTICAL);
        gridTitle = text("", 15f, accent, true);
        gridTitle.setPadding(dp(20), dp(4), dp(20), dp(8));
        gridTitle.setOnClickListener(v -> closeCategory());
        gridBox.addView(gridTitle, lp(MATCH, WRAP, 0, 0, 0, 0));
        gridBox.addView(iconGrid, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        body.addView(gridBox, new FrameLayout.LayoutParams(MATCH, MATCH));
        page.addView(body, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        catList.addView(text("Sorting icons...", 13f, textSecondary, false), lp(WRAP, WRAP, 8, 16, 0, 0));
        showIconBody();
        loader.execute(() -> {
            java.util.LinkedHashMap<String, List<String>> made = IconCategories.make(this, iconNames, NEW_ICONS);
            ui.post(() -> {
                cats.clear();
                cats.putAll(made);
                fillCategories();
            });
        });
        return page;
    }

    /** The categories list, or the grid when a category is open or something is typed in search. */
    private void showIconBody() {
        String q = iconSearch != null ? iconSearch.getText().toString() : "";
        boolean grid = openCat != null || !q.trim().isEmpty();
        catScroll.setVisibility(grid ? View.GONE : View.VISIBLE);
        gridBox.setVisibility(grid ? View.VISIBLE : View.GONE);
        if (!grid) {
            countTv.setText(iconNames.length + " icons, " + VARIANT_LABELS.length + " styles");
            return;
        }
        iconAdapter.source = openCat != null ? cats.get(openCat) : null;
        iconAdapter.filter(q);
        gridTitle.setText(openCat != null ? "\u2190  " + openCat + "  \u00B7  " + iconAdapter.getCount() + " icons" : "Search results  \u00B7  " + iconAdapter.getCount() + " icons");
        gridTitle.setClickable(openCat != null);
        countTv.setText(iconAdapter.getCount() + " icons, " + VARIANT_LABELS.length + " styles");
        iconGrid.setSelection(0);
    }

    private void openCategory(String name) {
        openCat = name;
        showIconBody();
    }

    private boolean closeCategory() {
        if (openCat == null) {
            return false;
        }
        openCat = null;
        showIconBody();
        return true;
    }

    /** The icon in the chosen style, or the base when it comes in one style only. */
    private String styled(String base) {
        String name = base + VARIANT_SUFFIXES[activeVariantIndex];
        return getResources().getIdentifier(name, "drawable", getPackageName()) != 0 ? name : base;
    }

    private void fillCategories() {
        if (catList == null || cats.isEmpty()) {
            return;
        }
        catList.removeAllViews();
        for (Map.Entry<String, List<String>> e : cats.entrySet()) {
            List<String> list = e.getValue();
            if (list.isEmpty()) {
                continue;
            }
            final String name = e.getKey();
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(16), dp(12), dp(16), dp(14));
            box.setBackground(glass(glassFill, 22));
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(text(name, 16f, accent, true), new LinearLayout.LayoutParams(0, WRAP, 1f));
            head.addView(text(list.size() + " Icons   \u2192", 14f, textPrimary, false), lp(WRAP, WRAP, 0, 0, 0, 0));
            box.addView(head);
            LinearLayout row = new LinearLayout(this);
            row.setPadding(0, dp(10), 0, 0);
            for (int i = 0; i < 4; i++) {
                ImageView iv = new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                if (i < list.size()) {
                    final String base = list.get(i);
                    loadInto(iv, styled(base), dp(56));
                    iv.setOnClickListener(v -> showVariantDialog(base));
                }
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, dp(58), 1f);
                row.addView(iv, ilp);
            }
            box.addView(row);
            box.setOnClickListener(v -> openCategory(name));
            catList.addView(box, lp(MATCH, WRAP, 0, 0, 0, 10));
        }
    }

    private View buildWallpapersPage() {
        GridView grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(dp(150));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(dp(14));
        grid.setHorizontalSpacing(dp(14));
        grid.setPadding(dp(16), dp(4), dp(16), dp(16));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setAdapter(new WallpaperAdapter());
        grid.setOnItemClickListener((parent, view, position, id) -> viewer.open(position));
        return grid;
    }

    private View buildAboutPage() {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(4), dp(16), dp(16));

        LinearLayout looks = card("App look");
        HorizontalScrollView lookScroll = new HorizontalScrollView(this);
        lookScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout lookRow = new LinearLayout(this);
        String[] lookNames = {"Follow phone", "Light frost", "Dark frost"};
        TextView[] lookSet = new TextView[lookNames.length];
        int lookNow = getSharedPreferences("ui_prefs", MODE_PRIVATE).getInt("app_look", 0);
        for (int i = 0; i < lookSet.length; i++) {
            final int choice = i;
            lookSet[i] = pill(lookNames[i], false);
            lookSet[i].setTextSize(13f);
            lookSet[i].setMinHeight(dp(40));
            lookSet[i].setOnClickListener(v -> {
                getSharedPreferences("ui_prefs", MODE_PRIVATE).edit().putInt("app_look", choice).apply();
                setIntent(new Intent(getIntent()).putExtra("tab", TAB_ABOUT));   // come back to this page
                recreate();
            });
            lookRow.addView(lookSet[i], lp(WRAP, WRAP, 0, 0, 8, 0));
        }
        styleSet(lookSet, lookNow);
        lookScroll.addView(lookRow);
        looks.addView(lookScroll);
        page.addView(looks, lp(MATCH, WRAP, 0, 0, 0, 14));

        LinearLayout apply = card("Apply the icons");
        apply.addView(text("Open your launcher's settings, find Icon pack, and choose UltraGlassmorphic Icons. "
                + "Nova, Lawnchair, Niagara, Smart Launcher and most other launchers support this.\n\n"
                + "To use another style for one app, long-press that app, choose Edit, tap its icon, "
                + "open this pack and pick the style you like.", 14f, textSecondary, false));
        page.addView(apply, lp(MATCH, WRAP, 0, 0, 0, 14));

        LinearLayout ota = card("Updates");
        TextView status = text("", 14f, textSecondary, false);
        ota.addView(text("Version " + versionName() + " is installed", 14f, textPrimary, false));
        ota.addView(status);
        CheckBox auto = new CheckBox(this);
        auto.setText("Check for updates when the app opens");
        auto.setTextSize(14f);
        auto.setTextColor(textPrimary);
        auto.setMinHeight(dp(48));
        auto.setButtonTintList(android.content.res.ColorStateList.valueOf(isDark ? 0xFFA79EFF : accent));
        auto.setChecked(updater.autoCheck());
        auto.setOnCheckedChangeListener((b, on) -> updater.setAutoCheck(on));
        ota.addView(auto);
        TextView check = pill("Check for updates", true);
        updater.attach(status, check);
        ota.addView(check, lp(MATCH, WRAP, 0, 8, 0, 0));
        page.addView(ota, lp(MATCH, WRAP, 0, 0, 0, 14));

        LinearLayout credits = card("Credits");
        credits.addView(text("App links were checked against the public lists of Lawnicons and Arcticons. "
                + "App names and logos belong to their owners. Weather data by Open-Meteo.com.", 14f, textSecondary, false));
        page.addView(credits, lp(MATCH, WRAP, 0, 0, 0, 0));
        scroll.addView(page);
        return scroll;
    }

    private View buildWidgetsPage() {
        editPreset = 0;
        Widgets.INSTANCE.remove();                    // the main thread outlives a recreated activity
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(4), dp(16), dp(16));

        page.addView(choices("Frosted glass", WidgetArt.GLASS, "glass", Widgets.glass(this)));
        page.addView(choices("Layered glass", WidgetArt.LOOKS, "look", Widgets.look(this)), lp(MATCH, WRAP, 0, 6, 0, 0));
        page.addView(choices("Shape theme", WidgetArt.SHAPE_THEMES, "shape_theme", ShapeArt.globalTheme(this)), lp(MATCH, WRAP, 0, 6, 0, 10));

        LinearLayout options = new LinearLayout(this);
        TextView city = pill(Weather.hasCity(this) ? "City: " + Weather.prefs(this).getString("city", "") : "Set your city", !Weather.hasCity(this));
        city.setSingleLine(true);
        city.setEllipsize(TextUtils.TruncateAt.END);
        city.setOnClickListener(v -> showCityDialog(city));
        options.addView(city, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView unit = pill(Weather.prefs(this).getBoolean("fahrenheit", false) ? "\u00B0F" : "\u00B0C", false);
        unit.setContentDescription("Temperature unit");
        unit.setOnClickListener(v -> {
            boolean f = !Weather.prefs(this).getBoolean("fahrenheit", false);
            Weather.prefs(this).edit().putBoolean("fahrenheit", f).apply();
            unit.setText(f ? "\u00B0F" : "\u00B0C");
            refreshWidgets();
        });
        options.addView(unit, lp(WRAP, WRAP, 8, 0, 0, 0));
        page.addView(options, lp(MATCH, WRAP, 0, 0, 0, 6));

        page.addView(text("Adjust a widget", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 12, 0, 6));
        HorizontalScrollView pick = new HorizontalScrollView(this);
        pick.setHorizontalScrollBarEnabled(false);
        pickRow = new LinearLayout(this);
        adjustBox = new LinearLayout(this);
        adjustBox.setOrientation(LinearLayout.VERTICAL);
        boolean known = false;
        for (int k : Widgets.ORDER) {
            known |= k == adjustKind;
        }
        if (!known) {
            adjustKind = Widgets.ORDER[0];
        }
        fillPicks();
        pick.addView(pickRow);
        pickView = pick;
        savedBox = new LinearLayout(this);
        savedBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(savedBox, lp(MATCH, WRAP, 0, 0, 0, 6));
        fillSaved();
        page.addView(pick);
        page.addView(adjustBox, lp(MATCH, WRAP, 0, 4, 0, 6));
        fillAdjustBox();

        widgetPreviews = new LinearLayout(this);
        widgetPreviews.setOrientation(LinearLayout.VERTICAL);
        page.addView(widgetPreviews);
        scroll.addView(page);
        fillWidgetPreviews();

        // keep the adjust preview in view while the controls below it scroll
        FrameLayout holder = new FrameLayout(this);
        holder.addView(scroll, new FrameLayout.LayoutParams(MATCH, MATCH));
        pinnedPreview = new LinearLayout(this);
        pinnedPreview.setOrientation(LinearLayout.VERTICAL);
        pinnedPreview.setPadding(dp(16), dp(6), dp(16), dp(8));
        pinnedPreview.setBackground(glass(isDark ? 0xE6202028 : 0xE6F4F4FA, 20));
        pinnedPreview.setElevation(dp(6));
        pinnedPreview.setClickable(true);
        pinnedPreview.setVisibility(View.GONE);
        holder.addView(pinnedPreview, new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP));
        scroll.getViewTreeObserver().addOnScrollChangedListener(this::updatePinnedPreview);
        return holder;
    }

    /** The controls for the parts of the widget picked above; each widget keeps its own settings. */
    private void fillAdjustBox() {
        adjustBox.removeAllViews();
        int k = adjustKind;
        if (editPreset != 0) {
            String name = "";
            org.json.JSONArray a = Widgets.presets(this);
            for (int i = 0; i < a.length(); i++) {
                if (a.optJSONObject(i) != null && a.optJSONObject(i).optInt("id") == editPreset) {
                    name = a.optJSONObject(i).optString("name");
                }
            }
            adjustBox.addView(text("Editing your saved widget \u201C" + name + "\u201D. Copies on the home screen change too.",
                    13f, textPrimary, true), lp(MATCH, WRAP, 4, 8, 4, 0));
        }
        adjustPreview = new LinearLayout(this);
        adjustPreview.setOrientation(LinearLayout.VERTICAL);
        adjustBox.addView(adjustPreview, lp(MATCH, WRAP, 0, 8, 0, 4));
        renderAdjustPreview();
        if (!Widgets.isGlassClock(k)) {
            adjustBox.addView(slider("Width", Widgets.key(Widgets.ADJ_WIDTH, k), 60, 120, "%"));
            adjustBox.addView(slider("Height", Widgets.key(Widgets.ADJ_HEIGHT, k), 30, 100, "%"));
            adjustBox.addView(text("Move the widget inside its space, so widgets can sit right on top of each other without a gap:", 12f, textSecondary, false), lp(MATCH, WRAP, 4, 6, 4, 0));
            adjustBox.addView(slider("Move up or down", Widgets.key(Widgets.ADJ_SHIFT_Y, k), -100, 100, "%", 0));
            adjustBox.addView(slider("Move left or right", Widgets.key(Widgets.ADJ_SHIFT_X, k), -100, 100, "%", 0));
        } else {
            adjustBox.addView(slider("Digit size", Widgets.key(Widgets.ADJ_DIGITS, k), 50, 100, "%"));
        }
        if (k == Widgets.FROST_CLOCK_CARD) {
            adjustBox.addView(slider("Digit size", Widgets.key(Widgets.ADJ_DIGITS, k), 50, 100, "%"));
        }
        if (Widgets.canSizeWeather(k)) {
            adjustBox.addView(slider("Weather icon size", Widgets.key(Widgets.ADJ_WEATHER, k), 50, Widgets.isGlassClock(k) ? 150 : 100, "%"));
            adjustBox.addView(slider("Weather text size", Widgets.key(Widgets.ADJ_WEATHER_TEXT, k), 50, 200, "%"));
            if (Widgets.isDuo(k) || k == Widgets.LIQUID_SEARCH) {
                adjustBox.addView(slider("Weather circle size", Widgets.key(Widgets.ADJ_CIRCLE, k), 50, 130, "%"));
            }
        }
        if (Widgets.hasDigits(k)) {
            adjustBox.addView(choices("Hour and day colour", Widgets.COLOR_NAMES, Widgets.key(Widgets.ADJ_HOUR_COLOR, k), Widgets.hourColor(this, k)), lp(MATCH, WRAP, 0, 8, 0, 0));
            adjustBox.addView(choices("Minute and date colour", Widgets.COLOR_NAMES, Widgets.key(Widgets.ADJ_MINUTE_COLOR, k), Widgets.minuteColor(this, k)), lp(MATCH, WRAP, 0, 8, 0, 0));
            adjustBox.addView(text("Parts in the hour colour (tap to turn on or off)", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 10, 0, 6));
            HorizontalScrollView partScroll = new HorizontalScrollView(this);
            partScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout partRow = new LinearLayout(this);
            TextView[] partSet = new TextView[Widgets.PARTS.length];
            for (int i = 0; i < partSet.length; i++) {
                final int bit = Widgets.PARTS[i];
                partSet[i] = pill(Widgets.PART_NAMES[i], false);
                partSet[i].setTextSize(13f);
                partSet[i].setMinHeight(dp(38));
                partSet[i].setOnClickListener(v -> {
                    int mask = Widgets.redMask(this, k) ^ bit;
                    Weather.prefs(this).edit().putInt(Widgets.key(Widgets.ADJ_RED_MASK, k), mask).apply();
                    for (int j = 0; j < partSet.length; j++) {
                        boolean on = (mask & Widgets.PARTS[j]) != 0;
                        partSet[j].setTextColor(on ? Color.WHITE : textPrimary);
                        partSet[j].setBackground(on ? solid(accent, 20) : glass(glassFill, 20));
                    }
                    refreshWidgets();
                });
                boolean on = (Widgets.redMask(this, k) & bit) != 0;
                partSet[i].setTextColor(on ? Color.WHITE : textPrimary);
                partSet[i].setBackground(on ? solid(accent, 20) : glass(glassFill, 20));
                partRow.addView(partSet[i], lp(WRAP, WRAP, 0, 0, 8, 0));
            }
            partScroll.addView(partRow);
            adjustBox.addView(partScroll);
            adjustBox.addView(choices("Date line style", Widgets.TOP_STYLES, Widgets.key(Widgets.ADJ_TOP_STYLE, k),
                    Weather.prefs(this).getInt(Widgets.key(Widgets.ADJ_TOP_STYLE, k), 0)), lp(MATCH, WRAP, 0, 8, 0, 0));
            adjustBox.addView(slider("Date line size", Widgets.key(Widgets.ADJ_TOP_SIZE, k), 50, 200, "%"));
            adjustBox.addView(slider("Glass shade", Widgets.key(Widgets.ADJ_GLASS_SHADE, k), 0, 100, "%", 0));
            adjustBox.addView(slider("Red glass", Widgets.key(Widgets.ADJ_RED_GLASS, k), 0, 100, "%", 0));
            adjustBox.addView(slider("Digit border", Widgets.key(Widgets.ADJ_DIGIT_BORDER, k), 0, 300, "%", 100));
            String clockOpens = Weather.prefs(this).getString(Widgets.key("tap_clock", k), null);
            adjustBox.addView(text("Clock opens: " + (clockOpens == null ? "the alarms" : appName(Widgets.pkgOf(clockOpens))), 14f, textPrimary, false), lp(WRAP, WRAP, 4, 10, 0, 4));
            LinearLayout clockRow = new LinearLayout(this);
            TextView alarms = pill("Alarms", false), clockApp = pill("Choose app", false);
            for (TextView t : new TextView[]{alarms, clockApp}) {
                t.setTextSize(13f);
                t.setMinHeight(dp(38));
                clockRow.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
            }
            styleSet(new TextView[]{alarms, clockApp}, clockOpens == null ? 0 : 1);
            alarms.setOnClickListener(v -> {
                Weather.prefs(this).edit().remove(Widgets.key("tap_clock", k)).apply();
                fillAdjustBox();
                refreshWidgets();
            });
            clockApp.setOnClickListener(v -> showAppChooser(k, "clock"));
            adjustBox.addView(clockRow);
        }
        if (Widgets.isGlassClock(k)) {               // an optional sheet of glass behind the clock
            adjustBox.addView(choices("Background", Widgets.CLOCK_BGS, Widgets.key(Widgets.ADJ_CLOCK_BG, k), Widgets.clockBg(this, k)), lp(MATCH, WRAP, 0, 12, 0, 0));
            adjustBox.addView(slider("Corner radius", Widgets.key(Widgets.ADJ_RADIUS, k), 0, 100, "%"));
            adjustBox.addView(slider("Blur", Widgets.key(Widgets.ADJ_BLUR, k), 0, 200, "%"));
            adjustBox.addView(slider("Frost", Widgets.key(Widgets.ADJ_FROST, k), 0, 200, "%"));
            adjustBox.addView(slider("Border", Widgets.key(Widgets.ADJ_BORDER, k), 0, 200, "%"));
        }
        if (Widgets.isShape(k) || Widgets.isRedGlass(k)) {
            adjustBox.addView(text("Shape", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 12, 0, 0));
            adjustBox.addView(choices("Theme for this widget", ShapeArt.THEME_CHOICES, Widgets.key(Widgets.ADJ_SHAPE_THEME, k),
                    Math.max(0, Math.min(ShapeArt.THEME_CHOICES.length - 1, Weather.prefs(this).getInt(Widgets.key(Widgets.ADJ_SHAPE_THEME, k), 0)))),
                    lp(MATCH, WRAP, 0, 6, 0, 0));
            if (Widgets.isShape(k)) {                 // the red glass clocks stay OnePlus red
                adjustBox.addView(choices("Colour", ShapeArt.COLOR_NAMES, Widgets.key(Widgets.ADJ_SHAPE_COLOR, k), ShapeArt.colorChoice(this, k)), lp(MATCH, WRAP, 0, 8, 0, 0));
            }
            if (k != Widgets.SHAPE_SEARCH) {
                adjustBox.addView(choices("Background", Widgets.CLOCK_BGS, Widgets.key(Widgets.ADJ_CLOCK_BG, k), Widgets.clockBg(this, k)), lp(MATCH, WRAP, 0, 8, 0, 0));
            }
            adjustBox.addView(slider("Corner radius", Widgets.key(Widgets.ADJ_RADIUS, k), 0, 100, "%"));
            adjustBox.addView(slider("Glass frost", Widgets.key(Widgets.ADJ_FROST, k), 0, 200, "%"));
            adjustBox.addView(slider("Shadow", Widgets.key(Widgets.ADJ_BLUR, k), 0, 200, "%"));
            adjustBox.addView(slider("Glass rim", Widgets.key(Widgets.ADJ_BORDER, k), 0, 200, "%"));
            if (k == Widgets.SHAPE_SEARCH || Widgets.isRedGlass(k)) {
                adjustBox.addView(slider("Inside glow", Widgets.key(Widgets.ADJ_INNER_BORDER, k), 0, 200, "%"));
            }
            if (k == Widgets.SHAPE_CLOCK || k == Widgets.SHAPE_DIGITAL || Widgets.isRedGlass(k)) {
                String shapeOpens = Weather.prefs(this).getString(Widgets.key("tap_clock", k), null);
                adjustBox.addView(text("Clock opens: " + (shapeOpens == null ? "the alarms" : appName(Widgets.pkgOf(shapeOpens))), 14f, textPrimary, false), lp(WRAP, WRAP, 4, 10, 0, 4));
                LinearLayout shapeRow = new LinearLayout(this);
                TextView shapeAlarms = pill("Alarms", false), shapeApp = pill("Choose app", false);
                for (TextView t : new TextView[]{shapeAlarms, shapeApp}) {
                    t.setTextSize(13f);
                    t.setMinHeight(dp(38));
                    shapeRow.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
                }
                styleSet(new TextView[]{shapeAlarms, shapeApp}, shapeOpens == null ? 0 : 1);
                shapeAlarms.setOnClickListener(v -> {
                    Weather.prefs(this).edit().remove(Widgets.key("tap_clock", k)).apply();
                    fillAdjustBox();
                    refreshWidgets();
                });
                shapeApp.setOnClickListener(v -> showAppChooser(k, "clock"));
                adjustBox.addView(shapeRow);
            }
        }
        if (Widgets.isPlain(k) || Widgets.isDuo(k) || Widgets.isCard(k)) {
            adjustBox.addView(text("Glass", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 12, 0, 0));
            adjustBox.addView(slider("Outside border", Widgets.key(Widgets.ADJ_BORDER, k), 0, 200, "%"));
            adjustBox.addView(slider("Inside border", Widgets.key(Widgets.ADJ_INNER_BORDER, k), 0, 200, "%"));
            adjustBox.addView(slider("Corner radius", Widgets.key(Widgets.ADJ_RADIUS, k), 0, 100, "%"));
            adjustBox.addView(slider("Blur", Widgets.key(Widgets.ADJ_BLUR, k), 0, 200, "%"));
            adjustBox.addView(slider("Frost", Widgets.key(Widgets.ADJ_FROST, k), 0, 200, "%"));
            adjustBox.addView(slider("Padding", Widgets.key(Widgets.ADJ_PADDING, k), 0, 200, "%"));
        }
        if (Liquid.canHave(k)) {
            adjustBox.addView(text("Liquid background", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 12, 0, 2));
            adjustBox.addView(text("Your wallpaper seen through the glass, blurred. Move the position sliders until it lines up with the wallpaper around the widget.",
                    12f, textSecondary, false), lp(MATCH, WRAP, 4, 0, 4, 6));
            HorizontalScrollView ls = new HorizontalScrollView(this);
            ls.setHorizontalScrollBarEnabled(false);
            LinearLayout lrow = new LinearLayout(this);
            liquidSet = new TextView[Liquid.SOURCES.length];
            for (int i = 0; i < liquidSet.length; i++) {
                final int choice = i;
                liquidSet[i] = pill(Liquid.SOURCES[i], false);
                liquidSet[i].setTextSize(13f);
                liquidSet[i].setMinHeight(dp(40));
                liquidSet[i].setOnClickListener(v -> {
                    if (choice == 1) {
                        useWallpaper(k, false);
                    } else if (choice == 2) {
                        liquidKind = k;
                        startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
                                .addCategory(Intent.CATEGORY_OPENABLE), REQ_LIQUID);
                    } else {
                        setLiquid(k, 0);
                    }
                });
                lrow.addView(liquidSet[i], lp(WRAP, WRAP, 0, 0, 8, 0));
            }
            styleSet(liquidSet, Liquid.source(this, k));
            ls.addView(lrow);
            adjustBox.addView(ls);
            adjustBox.addView(slider("Liquid intensity", Widgets.key(Liquid.AMOUNT, k), 0, 100, "%", Liquid.DEF_AMOUNT));
            adjustBox.addView(slider("Position across", Widgets.key(Liquid.POS_X, k), 0, 100, "%", Liquid.DEF_X));
            adjustBox.addView(slider("Position down", Widgets.key(Liquid.POS_Y, k), 0, 100, "%", Liquid.DEF_Y));
        }
        if (Widgets.canChangeIcons(k) || Widgets.isGlassClock(k) || Widgets.isCard(k)) {
            adjustBox.addView(text("Icons", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 12, 0, 0));
            for (int i = 0; i < Widgets.ICON_SLOTS.length; i++) {
                final String slot = Widgets.ICON_SLOTS[i];
                boolean sky = "sky".equals(slot);
                if (!Widgets.canChangeIcons(k) && !sky) {
                    continue;
                }
                String now = Weather.prefs(this).getString(Widgets.key("icon_" + slot, k), null);
                adjustBox.addView(text(Widgets.ICON_NAMES[i] + ": " + (now == null ? (sky ? "live weather" : "default")
                        : now.startsWith("file:") ? "your picture" : labelOf(now.substring(5))), 14f, textPrimary, false), lp(WRAP, WRAP, 4, 8, 0, 4));
                LinearLayout row = new LinearLayout(this);
                TextView def = pill("Default", false), pack = pill("Pack icon", false), others = pill("Other packs", false), own = pill("My picture", false);
                others.setOnClickListener(v -> showOtherPacks(k, slot));
                for (TextView t : new TextView[]{def, pack, others, own}) {
                    t.setTextSize(13f);
                    t.setMinHeight(dp(38));
                    row.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
                }
                def.setOnClickListener(v -> {
                    setWidgetIcon(k, slot, null);
                });
                pack.setOnClickListener(v -> showIconChooser(k, slot));
                own.setOnClickListener(v -> {
                    iconKind = k;
                    iconSlot = slot;
                    try {
                        startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
                                .addCategory(Intent.CATEGORY_OPENABLE), REQ_ICON);
                    } catch (Exception e) {
                        Toast.makeText(this, "No gallery app found", Toast.LENGTH_SHORT).show();
                    }
                });
                HorizontalScrollView rowScroll = new HorizontalScrollView(this);
                rowScroll.setHorizontalScrollBarEnabled(false);
                rowScroll.addView(row);
                adjustBox.addView(rowScroll);
                if (sky) {
                    TextView more = pill(weatherIconsOpen ? "Hide icons for each weather" : "Set an icon for each weather", false);
                    more.setTextSize(13f);
                    more.setMinHeight(dp(38));
                    more.setOnClickListener(v -> {
                        weatherIconsOpen = !weatherIconsOpen;
                        fillAdjustBox();
                    });
                    adjustBox.addView(more, lp(WRAP, WRAP, 0, 8, 0, 0));
                    if (weatherIconsOpen) {
                        adjustBox.addView(text("Use one set for all weather", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 10, 0, 4));
                        LinearLayout sets = new LinearLayout(this);
                        for (int st = -1; st < WX_SETS.length; st++) {
                            final int set = st;
                            TextView b = pill(set < 0 ? "Original" : WX_SET_NAMES[set], false);
                            b.setTextSize(12.5f);
                            b.setMinHeight(dp(36));
                            b.setOnClickListener(v -> {
                                android.content.SharedPreferences.Editor e = Weather.prefs(this).edit();
                                for (String w : Widgets.WX_KEYS) {
                                    if (set < 0) {
                                        e.remove(Widgets.key("icon_sky_" + w, k));
                                    } else {
                                        e.putString(Widgets.key("icon_sky_" + w, k), "pack:wx2_" + WX_SETS[set] + "_" + w);
                                    }
                                }
                                e.apply();
                                fillAdjustBox();
                                refreshWidgets();
                            });
                            sets.addView(b, lp(WRAP, WRAP, 0, 0, 8, 0));
                        }
                        HorizontalScrollView ss = new HorizontalScrollView(this);
                        ss.setHorizontalScrollBarEnabled(false);
                        ss.addView(sets);
                        adjustBox.addView(ss);
                    }
                    for (int j = 0; weatherIconsOpen && j < Widgets.WX.length; j++) {
                        final String one = "sky_" + Widgets.WX_KEYS[j];
                        String wxSet = Weather.prefs(this).getString(Widgets.key("icon_" + one, k), null);
                        LinearLayout wxLine = new LinearLayout(this);
                        wxLine.setGravity(Gravity.CENTER_VERTICAL);
                        ImageView wxIcon = new ImageView(this);
                        if (wxSet != null && wxSet.startsWith("pack:")) {
                            wxIcon.setImageResource(getResources().getIdentifier(wxSet.substring(5), "drawable", getPackageName()));
                        } else if (wxSet != null && wxSet.startsWith("file:")) {
                            wxIcon.setImageBitmap(BitmapFactory.decodeFile(wxSet.substring(5)));
                        } else {
                            wxIcon.setImageResource(Widgets.WX[j]);
                        }
                        wxLine.addView(wxIcon, new LinearLayout.LayoutParams(dp(36), dp(36)));
                        wxLine.addView(text(Widgets.WX_NAMES[j] + (wxSet == null ? "" : " (changed)"), 14f, textPrimary, false), lp(WRAP, WRAP, 10, 0, 0, 0));
                        adjustBox.addView(wxLine, lp(MATCH, WRAP, 4, 10, 0, 4));
                        LinearLayout quick = new LinearLayout(this);
                        for (String setName : WX_SETS) {
                            final String art = "wx2_" + setName + "_" + Widgets.WX_KEYS[j];
                            ImageView q = new ImageView(this);
                            q.setImageResource(getResources().getIdentifier(art, "drawable", getPackageName()));
                            q.setPadding(dp(6), dp(6), dp(6), dp(6));
                            q.setBackground(glass(isDark ? 0x33000000 : 0x40262B3A, 14));
                            q.setContentDescription(setName + " " + Widgets.WX_NAMES[j]);
                            q.setOnClickListener(v -> setWidgetIcon(k, one, "pack:" + art));
                            quick.addView(q, lp(dp(44), dp(44), 0, 0, 8, 0));
                        }
                        HorizontalScrollView qs = new HorizontalScrollView(this);
                        qs.setHorizontalScrollBarEnabled(false);
                        qs.addView(quick);
                        adjustBox.addView(qs, lp(MATCH, WRAP, 0, 2, 0, 6));
                        LinearLayout wxPick = new LinearLayout(this);
                        TextView d1 = pill("Default", false), p1 = pill("Pack icon", false), o1 = pill("Other packs", false), m1 = pill("My picture", false);
                        for (TextView t : new TextView[]{d1, p1, o1, m1}) {
                            t.setTextSize(12.5f);
                            t.setMinHeight(dp(36));
                            wxPick.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
                        }
                        d1.setOnClickListener(v -> setWidgetIcon(k, one, null));
                        p1.setOnClickListener(v -> showIconChooser(k, one));
                        o1.setOnClickListener(v -> showOtherPacks(k, one));
                        m1.setOnClickListener(v -> {
                            iconKind = k;
                            iconSlot = one;
                            try {
                                startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
                                        .addCategory(Intent.CATEGORY_OPENABLE), REQ_ICON);
                            } catch (Exception e) {
                                Toast.makeText(this, "No gallery app found", Toast.LENGTH_SHORT).show();
                            }
                        });
                        HorizontalScrollView ps = new HorizontalScrollView(this);
                        ps.setHorizontalScrollBarEnabled(false);
                        ps.addView(wxPick);
                        adjustBox.addView(ps);
                    }
                }
                String opens = Weather.prefs(this).getString(Widgets.key("tap_" + slot, k), null);
                adjustBox.addView(text(Widgets.ICON_NAMES[i] + " opens: " + (opens == null ? "its usual action" : appName(Widgets.pkgOf(opens))), 14f, textPrimary, false), lp(WRAP, WRAP, 4, 6, 0, 4));
                LinearLayout tapRow = new LinearLayout(this);
                TextView usual = pill("Usual action", false), other = pill("Choose app", false);
                for (TextView t : new TextView[]{usual, other}) {
                    t.setTextSize(13f);
                    t.setMinHeight(dp(38));
                    tapRow.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
                }
                usual.setOnClickListener(v -> {
                    Weather.prefs(this).edit().remove(Widgets.key("tap_" + slot, k)).apply();
                    fillAdjustBox();
                    refreshWidgets();
                });
                other.setOnClickListener(v -> showAppChooser(k, slot));
                adjustBox.addView(tapRow);
                if (!sky) {
                    adjustBox.addView(choices(Widgets.ICON_NAMES[i] + " background", Widgets.ICON_BACKS, Widgets.key("icon_bg_" + slot, k),
                            Weather.prefs(this).getInt(Widgets.key("icon_bg_" + slot, k), 0)), lp(MATCH, WRAP, 0, 6, 0, 0));
                    adjustBox.addView(slider(Widgets.ICON_NAMES[i] + " size", Widgets.key("icon_size_" + slot, k), 8, 80, " dp", Widgets.ICON_SIZE));
                    adjustBox.addView(slider(Widgets.ICON_NAMES[i] + " background size", Widgets.key("icon_box_" + slot, k), 0, 80, " dp", Widgets.ICON_BOX[i]));
                    adjustBox.addView(slider(Widgets.ICON_NAMES[i] + " left space", Widgets.key("icon_left_" + slot, k), -40, 40, " dp", 0));
                    adjustBox.addView(slider(Widgets.ICON_NAMES[i] + " right space", Widgets.key("icon_right_" + slot, k), -40, 40, " dp", 0));
                }
            }
        }
        TextView reset = pill("Reset " + Widgets.TITLES[k], false);
        reset.setTextSize(13f);
        reset.setOnClickListener(v -> {
            android.content.SharedPreferences.Editor e = Weather.prefs(this).edit();
            for (String key : new String[]{Widgets.ADJ_WIDTH, Widgets.ADJ_HEIGHT, Widgets.ADJ_DIGITS, Widgets.ADJ_WEATHER,
                    Widgets.ADJ_HOUR_COLOR, Widgets.ADJ_MINUTE_COLOR, Widgets.ADJ_BORDER, Widgets.ADJ_RADIUS, Widgets.ADJ_BLUR,
                    Widgets.ADJ_FROST, Widgets.ADJ_PADDING, Widgets.ADJ_WEATHER_TEXT, Widgets.ADJ_INNER_BORDER, Widgets.ADJ_CIRCLE,
                    Widgets.ADJ_SHIFT_X, Widgets.ADJ_SHIFT_Y, Widgets.ADJ_GLASS_SHADE, Widgets.ADJ_RED_GLASS,
                    Widgets.ADJ_RED_MASK, Widgets.ADJ_DIGIT_BORDER, Widgets.ADJ_CLOCK_BG, Widgets.ADJ_SHAPE_COLOR, Widgets.ADJ_SHAPE_THEME}) {
                e.remove(Widgets.key(key, k));
            }
            e.apply();
            for (String w : Widgets.WX_KEYS) {
                setWidgetIcon(k, "sky_" + w, null);
            }
            for (String slot : Widgets.ICON_SLOTS) {
                e = Weather.prefs(this).edit();
                e.remove(Widgets.key("icon_bg_" + slot, k)).remove(Widgets.key("icon_size_" + slot, k)).remove(Widgets.key("icon_box_" + slot, k))
                        .remove(Widgets.key("icon_left_" + slot, k)).remove(Widgets.key("icon_right_" + slot, k)).remove(Widgets.key("tap_" + slot, k)).apply();
                setWidgetIcon(k, slot, null);
            }
            fillAdjustBox();
            refreshWidgets();
        });
        adjustBox.addView(reset, lp(WRAP, WRAP, 0, 10, 0, 0));
        TextView copy = pill("Save as new widget", true);
        copy.setTextSize(13f);
        copy.setOnClickListener(v -> saveAsNewWidget(k));
        adjustBox.addView(copy, lp(WRAP, WRAP, 0, 10, 0, 0));
        pairSliders(adjustBox);
    }

    /** Puts sliders that follow each other two to a row, so the settings take half the room. */
    private void pairSliders(LinearLayout parent) {
        List<View> kids = new ArrayList<>();
        for (int i = 0; i < parent.getChildCount(); i++) {
            kids.add(parent.getChildAt(i));
        }
        parent.removeAllViews();
        for (int i = 0; i < kids.size(); i++) {
            View a = kids.get(i);
            if ("slider".equals(a.getTag()) && i + 1 < kids.size() && "slider".equals(kids.get(i + 1).getTag())) {
                View b = kids.get(++i);
                LinearLayout row = new LinearLayout(this);
                row.addView(a, new LinearLayout.LayoutParams(0, WRAP, 1f));
                LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, WRAP, 1f);
                right.setMarginStart(dp(12));
                row.addView(b, right);
                parent.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
            } else {
                parent.addView(a);
            }
        }
    }

    /** After picking an icon, offers its other styles and alternates from this pack. */
    private void showStyleChooser(int kind, String slot, String base) {
        List<String> names = new ArrayList<>();
        List<String> bases = new ArrayList<>();
        bases.add(base);
        for (int a = 1; a <= 12; a++) {
            bases.add(base + "_alt" + a);
        }
        for (String b : bases) {
            for (String suffix : VARIANT_SUFFIXES) {
                if (getResources().getIdentifier(b + suffix, "drawable", getPackageName()) != 0) {
                    names.add(b + suffix);
                }
            }
        }
        if (names.size() <= 1) {
            setWidgetIcon(kind, slot, "pack:" + base);
            return;
        }
        Dialog dialog = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(12));
        box.setBackground(solid(dialogFill, 28));
        box.addView(text("Choose a style", 16f, textPrimary, true), lp(WRAP, WRAP, 0, 0, 0, 10));
        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(dp(10));
        grid.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return names.size();
            }

            @Override
            public Object getItem(int i) {
                return names.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View old, ViewGroup parent) {
                ImageView iv = old instanceof ImageView ? (ImageView) old : new ImageView(MainActivity.this);
                iv.setLayoutParams(new android.widget.AbsListView.LayoutParams(dp(60), dp(60)));
                iv.setImageResource(getResources().getIdentifier(names.get(i), "drawable", getPackageName()));
                return iv;
            }
        });
        grid.setOnItemClickListener((parent, view, i, id) -> {
            setWidgetIcon(kind, slot, "pack:" + names.get(i));
            dialog.dismiss();
        });
        box.addView(grid, new LinearLayout.LayoutParams(MATCH, dp(Math.min(360, 76 * ((names.size() + 3) / 4)))));
        dialog.setContentView(box);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private static final String[] PACK_ACTIONS = {"org.adw.launcher.THEMES", "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME", "com.gau.go.launcherex.theme", "com.anddoes.launcher.THEME"};

    /** Lists other icon packs installed on the phone. */
    private void showOtherPacks(int kind, String slot) {
        PackageManager pm = getPackageManager();
        java.util.LinkedHashMap<String, String> packs = new java.util.LinkedHashMap<>();
        for (String action : PACK_ACTIONS) {
            for (android.content.pm.ResolveInfo r : pm.queryIntentActivities(new Intent(action), 0)) {
                String pkg = r.activityInfo.packageName;
                if (!pkg.equals(getPackageName())) {
                    packs.put(pkg, String.valueOf(r.activityInfo.applicationInfo.loadLabel(pm)));
                }
            }
        }
        if (packs.isEmpty()) {
            Toast.makeText(this, "No other icon packs found on this phone", Toast.LENGTH_LONG).show();
            return;
        }
        final List<String> ids = new ArrayList<>(packs.keySet());
        String[] labels = new String[ids.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = packs.get(ids.get(i));
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Choose an icon pack")
                .setItems(labels, (d, which) -> showPackIcons(kind, slot, ids.get(which), labels[which]))
                .show();
    }

    /** The icons of another pack, read from its drawable.xml (or appfilter.xml), with a search box. */
    private void showPackIcons(int kind, String slot, String pkg, String packName) {
        final Resources other;
        try {
            other = getPackageManager().getResourcesForApplication(pkg);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open " + packName, Toast.LENGTH_SHORT).show();
            return;
        }
        java.util.LinkedHashSet<String> all = new java.util.LinkedHashSet<>();
        for (String file : new String[]{"drawable", "appfilter"}) {
            int xml = other.getIdentifier(file, "xml", pkg);
            if (xml == 0) {
                continue;
            }
            try (android.content.res.XmlResourceParser x = other.getXml(xml)) {
                for (int ev = x.getEventType(); ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT; ev = x.next()) {
                    if (ev == org.xmlpull.v1.XmlPullParser.START_TAG && "item".equals(x.getName())) {
                        String d = x.getAttributeValue(null, "drawable");
                        if (d != null && other.getIdentifier(d, "drawable", pkg) != 0) {
                            all.add(d);
                        }
                    }
                }
            } catch (Exception ignored) {
                // use what was read
            }
            if (!all.isEmpty()) {
                break;
            }
        }
        if (all.isEmpty()) {
            Toast.makeText(this, packName + " has no icon list this app can read", Toast.LENGTH_LONG).show();
            return;
        }
        final List<String> names = new ArrayList<>(all);
        final List<String> shown = new ArrayList<>();
        Dialog dialog = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(8));
        box.setBackground(solid(dialogFill, 28));
        box.addView(text(packName, 16f, textPrimary, true), lp(WRAP, WRAP, 0, 0, 0, 6));
        EditText find = new EditText(this);
        find.setHint("Search icons");
        find.setSingleLine(true);
        find.setTextColor(textPrimary);
        find.setHintTextColor(textSecondary);
        box.addView(find, lp(MATCH, WRAP, 0, 0, 0, 8));
        GridView grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setVerticalSpacing(dp(8));
        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View old, ViewGroup parent) {
                ImageView iv = old instanceof ImageView ? (ImageView) old : new ImageView(MainActivity.this);
                iv.setLayoutParams(new android.widget.AbsListView.LayoutParams(dp(52), dp(52)));
                try {
                    iv.setImageDrawable(other.getDrawable(other.getIdentifier(shown.get(i), "drawable", pkg), null));
                } catch (Exception e) {
                    iv.setImageDrawable(null);
                }
                return iv;
            }
        };
        Runnable filter = () -> {
            String q = find.getText().toString().trim().toLowerCase(Locale.ROOT).replace(' ', '_');
            shown.clear();
            for (String n : names) {
                if (q.isEmpty() || n.contains(q)) {
                    shown.add(n);
                    if (shown.size() >= 300) {
                        break;
                    }
                }
            }
            adapter.notifyDataSetChanged();
        };
        find.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter.run();
            }
        });
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, i, id) -> {
            try {
                android.graphics.drawable.Drawable icon = other.getDrawable(other.getIdentifier(shown.get(i), "drawable", pkg), null);
                Bitmap b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(b);
                icon.setBounds(0, 0, 192, 192);
                icon.draw(cv);
                java.io.File f = new java.io.File(getFilesDir(), "wicon_" + kind + "_" + slot + "_" + System.currentTimeMillis() + ".png");
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
                    b.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                setWidgetIcon(kind, slot, "file:" + f.getAbsolutePath());
            } catch (Exception e) {
                Toast.makeText(this, "Could not use that icon", Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
        });
        filter.run();
        box.addView(grid, new LinearLayout.LayoutParams(MATCH, dp(360)));
        dialog.setContentView(box);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    /** Places another copy of the picked widget that keeps today's settings, even if you change them later. */
    /** Saves the current settings as a named widget in the app, then offers to place it. */
    private void saveAsNewWidget(int kind) {
        askName("Name this widget", Widgets.TITLES[kind] + " " + (Widgets.presets(this).length() + 1), "Save", name -> {
            int id = Widgets.savePreset(this, kind, name);
            fillSaved();
            fillPicks();
            placePreset(id, kind);
        });
    }

    /** The widgets to adjust: every kind, then the saved widgets by name. */
    private void fillPicks() {
        if (pickRow == null) {
            return;
        }
        pickRow.removeAllViews();
        List<TextView> all = new ArrayList<>();
        int on = 0;
        for (int k : Widgets.ORDER) {
            TextView t = pill(Widgets.TITLES[k], false);
            if (editPreset == 0 && k == adjustKind) {
                on = all.size();
            }
            t.setOnClickListener(v -> selectWidget(k, 0));
            all.add(t);
        }
        org.json.JSONArray a = Widgets.presets(this);
        for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.optJSONObject(i);
            if (o == null) {
                continue;
            }
            int id = o.optInt("id"), kind = Math.max(0, Math.min(Widgets.PROVIDERS.length - 1, o.optInt("kind")));
            TextView t = pill("\u2605 " + o.optString("name"), false);
            if (editPreset == id) {
                on = all.size();
            }
            t.setOnClickListener(v -> selectWidget(kind, id));
            all.add(t);
        }
        for (TextView t : all) {
            t.setTextSize(13f);
            t.setMinHeight(dp(40));
            pickRow.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
        }
        styleSet(all.toArray(new TextView[0]), on);
    }

    /** Adjust a widget kind (preset 0) or a saved widget; while a saved widget is picked every setting is its own. */
    private void selectWidget(int kind, int preset) {
        adjustKind = kind;
        editPreset = preset;
        if (preset != 0) {
            Widgets.INSTANCE.set("_p" + preset);
        } else {
            Widgets.INSTANCE.remove();
        }
        fillPicks();
        fillAdjustBox();
    }

    /** The widgets saved in the app, each with Add, Rename and Delete. */
    private void fillSaved() {
        if (savedBox == null) {
            return;
        }
        savedBox.removeAllViews();
        org.json.JSONArray a = Widgets.presets(this);
        if (a.length() == 0) {
            return;
        }
        savedBox.addView(text("My saved widgets", 13f, textSecondary, true), lp(WRAP, WRAP, 4, 4, 0, 6));
        for (int i = 0; i < a.length(); i++) {
            org.json.JSONObject o = a.optJSONObject(i);
            if (o == null) {
                continue;
            }
            int id = o.optInt("id"), kind = Math.max(0, Math.min(Widgets.PROVIDERS.length - 1, o.optInt("kind")));
            String name = o.optString("name");
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(14), dp(10), dp(14), dp(12));
            row.setBackground(glass(glassFill, 20));
            row.addView(text(name, 15f, textPrimary, true));
            row.addView(text(Widgets.TITLES[kind], 12f, textSecondary, false), lp(WRAP, WRAP, 0, 2, 0, 8));
            LinearLayout buttons = new LinearLayout(this);
            TextView add = pill("Add to home screen", true), rename = pill("Rename", false), delete = pill("Delete", false);
            for (TextView t : new TextView[]{add, rename, delete}) {
                t.setTextSize(13f);
                t.setMinHeight(dp(38));
                buttons.addView(t, lp(WRAP, WRAP, 0, 0, 8, 0));
            }
            add.setOnClickListener(v -> placePreset(id, kind));
            TextView edit = pill("Edit", false);
            edit.setTextSize(13f);
            edit.setMinHeight(dp(38));
            buttons.addView(edit, 1, lp(WRAP, WRAP, 0, 0, 8, 0));
            edit.setOnClickListener(v -> {
                selectWidget(kind, id);
                if (pickView != null && pickView.getParent() != null && pickView.getParent().getParent() instanceof ScrollView) {
                    ((ScrollView) pickView.getParent().getParent()).smoothScrollTo(0, Math.max(0, pickView.getTop() - dp(40)));
                }
            });
            rename.setOnClickListener(v -> askName("Rename widget", name, "Save", n -> {
                Widgets.renamePreset(this, id, n);
                fillSaved();
                fillPicks();
                if (editPreset == id) {
                    fillAdjustBox();
                }
            }));
            delete.setOnClickListener(v -> confirm("Delete \"" + name + "\"?",
                    "It is removed from the app. Copies already on your home screen keep their look; long-press one there to remove it.", "Delete", () -> {
                        if (editPreset == id) {
                            selectWidget(kind, 0);
                        }
                        Widgets.deletePreset(this, id);
                        fillSaved();
                        fillPicks();
                    }));
            HorizontalScrollView hs = new HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(buttons);
            row.addView(hs);
            savedBox.addView(row, lp(MATCH, WRAP, 0, 0, 0, 8));
        }
    }

    private void askName(String title, String start, String okLabel, Named then) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(16));
        box.addView(text(title, 18f, textPrimary, true));
        EditText e = new EditText(this);
        e.setText(start);
        e.setSingleLine(true);
        e.setSelectAllOnFocus(true);
        e.setTextColor(textPrimary);
        e.setHintTextColor(textSecondary);
        e.setHint("Widget name");
        box.addView(e, lp(MATCH, WRAP, 0, 12, 0, 12));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.END);
        TextView cancel = pill("Cancel", false), ok = pill(okLabel, true);
        row.addView(cancel, lp(WRAP, WRAP, 0, 0, 8, 0));
        row.addView(ok);
        box.addView(row, lp(MATCH, WRAP, 0, 0, 0, 0));
        Dialog d = glassDialog(box);
        cancel.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> {
            String n = e.getText().toString().trim();
            if (n.isEmpty()) {
                return;
            }
            d.dismiss();
            then.done(n);
        });
        d.show();
        e.requestFocus();
    }

    private void confirm(String title, String message, String okLabel, Runnable then) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(16));
        box.addView(text(title, 18f, textPrimary, true));
        box.addView(text(message, 14f, textSecondary, false), lp(MATCH, WRAP, 0, 8, 0, 14));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.END);
        TextView cancel = pill("Cancel", false), ok = pill(okLabel, true);
        row.addView(cancel, lp(WRAP, WRAP, 0, 0, 8, 0));
        row.addView(ok);
        box.addView(row, lp(MATCH, WRAP, 0, 0, 0, 0));
        Dialog d = glassDialog(box);
        cancel.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> {
            d.dismiss();
            then.run();
        });
        d.show();
    }

    /** Asks the launcher to place a saved widget; the placed copy takes the saved settings. */
    private void placePreset(int id, int kind) {
        AppWidgetManager m = getSystemService(AppWidgetManager.class);
        int mutable = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;   // the system adds the new widget's id
        PendingIntent done = PendingIntent.getBroadcast(this, 500 + id,
                new Intent(Widgets.ACTION_PINNED).setClass(this, Widgets.PROVIDERS[kind]).putExtra("from", "_p" + id),
                PendingIntent.FLAG_UPDATE_CURRENT | mutable);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && m != null && m.isRequestPinAppWidgetSupported()
                && m.requestPinAppWidget(new ComponentName(this, Widgets.PROVIDERS[kind]), null, done)) {
            Toast.makeText(this, "Place it on your home screen. It keeps these settings.", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Your launcher can't add widgets from apps", Toast.LENGTH_LONG).show();
    }

    /** The name an app shows on the home screen, or its package name if it isn't installed. */
    private String appName(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    /** The glass icon this pack has for an app, found through appfilter.xml, or null. */
    private String packIconFor(String pkg) {
        try (android.content.res.XmlResourceParser x = getResources().getXml(R.xml.appfilter)) {
            String want = "ComponentInfo{" + pkg + "/";
            for (int ev = x.getEventType(); ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT; ev = x.next()) {
                if (ev == org.xmlpull.v1.XmlPullParser.START_TAG && "item".equals(x.getName())) {
                    String comp = x.getAttributeValue(null, "component"), draw = x.getAttributeValue(null, "drawable");
                    if (comp != null && draw != null && comp.startsWith(want)
                            && getResources().getIdentifier(draw, "drawable", getPackageName()) != 0) {
                        return draw;
                    }
                }
            }
        } catch (Exception ignored) {
            // no match
        }
        return null;
    }

    /** A searchable list of installed apps; the picked app opens from that widget button and lends it its icon. */
    private void showAppChooser(int kind, String slot) {
        PackageManager pm = getPackageManager();
        List<android.content.pm.ResolveInfo> found = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        final List<String[]> apps = new ArrayList<>();             // label, package
        for (android.content.pm.ResolveInfo r : found) {
            apps.add(new String[]{String.valueOf(r.loadLabel(pm)), r.activityInfo.packageName, r.activityInfo.name});
        }
        java.util.Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        Dialog dialog = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(8));
        box.setBackground(solid(dialogFill, 28));
        EditText find = new EditText(this);
        find.setHint("Search apps");
        find.setSingleLine(true);
        find.setTextColor(textPrimary);
        find.setHintTextColor(textSecondary);
        box.addView(find, lp(MATCH, WRAP, 0, 0, 0, 8));
        android.widget.ListView list = new android.widget.ListView(this);
        final List<String[]> shown = new ArrayList<>(apps);
        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View old, ViewGroup parent) {
                LinearLayout row = old instanceof LinearLayout ? (LinearLayout) old : null;
                if (row == null) {
                    row = new LinearLayout(MainActivity.this);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(0, dp(6), 0, dp(6));
                    row.addView(new ImageView(MainActivity.this), new LinearLayout.LayoutParams(dp(40), dp(40)));
                    row.addView(text("", 15f, textPrimary, false), lp(WRAP, WRAP, 12, 0, 0, 0));
                }
                try {
                    ((ImageView) row.getChildAt(0)).setImageDrawable(pm.getApplicationIcon(shown.get(i)[1]));
                } catch (Exception e) {
                    ((ImageView) row.getChildAt(0)).setImageDrawable(null);
                }
                ((TextView) row.getChildAt(1)).setText(shown.get(i)[0]);
                return row;
            }
        };
        find.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String q = s.toString().trim().toLowerCase(Locale.ROOT);
                shown.clear();
                for (String[] a : apps) {
                    if (q.isEmpty() || a[0].toLowerCase(Locale.ROOT).contains(q)) {
                        shown.add(a);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        });
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, i, id) -> {
            String pkg = shown.get(i)[1];
            // the exact screen the home screen icon opens, so apps like OnePlus Weather open instead of the Play Store
            Weather.prefs(this).edit().putString(Widgets.key("tap_" + slot, kind), pkg + "/" + shown.get(i)[2]).apply();
            dialog.dismiss();
            if ("clock".equals(slot)) {                // the clock has no icon to change
                fillAdjustBox();
                refreshWidgets();
                return;
            }
            String icon = packIconFor(pkg);
            if (icon != null) {
                setWidgetIcon(kind, slot, "pack:" + icon);
            } else {
                saveAppIcon(pkg, kind, slot);
            }
        });
        box.addView(list, new LinearLayout.LayoutParams(MATCH, dp(400)));
        dialog.setContentView(box);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    /** Uses an app's own icon on a widget button when this pack has no glass icon for it. */
    private void saveAppIcon(String pkg, int kind, String slot) {
        try {
            android.graphics.drawable.Drawable icon = getPackageManager().getApplicationIcon(pkg);
            Bitmap b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(b);
            icon.setBounds(0, 0, 192, 192);
            icon.draw(cv);
            java.io.File f = new java.io.File(getFilesDir(), "wicon_" + kind + "_" + slot + "_" + System.currentTimeMillis() + ".png");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
                b.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            setWidgetIcon(kind, slot, "file:" + f.getAbsolutePath());
        } catch (Exception e) {
            fillAdjustBox();
            refreshWidgets();
        }
    }

    /** Saves a widget button icon ("pack:name", "file:path" or null for the default) and redraws. */
    private void setWidgetIcon(int kind, String slot, String value) {
        String key = Widgets.key("icon_" + slot, kind);
        String old = Weather.prefs(this).getString(key, null);
        if (old != null && old.startsWith("file:") && !old.equals(value)) {
            new java.io.File(old.substring(5)).delete();
        }
        if (value == null) {
            Weather.prefs(this).edit().remove(key).apply();
        } else {
            Weather.prefs(this).edit().putString(key, value).apply();
        }
        if (adjustBox != null && adjustKind == kind) {
            fillAdjustBox();
        }
        refreshWidgets();
    }

    /** A searchable grid of this pack's icons; tapping one puts it on the widget button. */
    private void showIconChooser(int kind, String slot) {
        Dialog dialog = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(8));
        box.setBackground(solid(dialogFill, 28));
        EditText find = new EditText(this);
        find.setHint("Search icons");
        find.setSingleLine(true);
        find.setTextColor(textPrimary);
        find.setHintTextColor(textSecondary);
        box.addView(find, lp(MATCH, WRAP, 0, 0, 0, 8));
        GridView grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setVerticalSpacing(dp(8));
        final List<String> shown = new ArrayList<>();
        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return shown.size();
            }

            @Override
            public Object getItem(int i) {
                return shown.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public View getView(int i, View old, ViewGroup parent) {
                ImageView iv = old instanceof ImageView ? (ImageView) old : new ImageView(MainActivity.this);
                iv.setLayoutParams(new android.widget.AbsListView.LayoutParams(dp(52), dp(52)));
                iv.setContentDescription(labelOf(shown.get(i)));
                int id = getResources().getIdentifier(shown.get(i), "drawable", getPackageName());
                iv.setImageResource(id);
                return iv;
            }
        };
        Runnable filter = () -> {
            String q = find.getText().toString().trim().toLowerCase(Locale.ROOT);
            shown.clear();
            for (String n : newOnly ? NEW_ICONS : iconNames) {
                if (newOnly && getResources().getIdentifier(n, "drawable", getPackageName()) == 0) {
                    continue;
                }
                if (q.isEmpty() || n.contains(q) || labelOf(n).toLowerCase(Locale.ROOT).contains(q)) {
                    shown.add(n);
                    if (shown.size() >= 150) {
                        break;
                    }
                }
            }
            adapter.notifyDataSetChanged();
        };
        find.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter.run();
            }
        });
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, i, id) -> {
            dialog.dismiss();
            showStyleChooser(kind, slot, shown.get(i));
        });
        filter.run();
        box.addView(grid, new LinearLayout.LayoutParams(MATCH, dp(360)));
        dialog.setContentView(box);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    /** Copies a picked picture into the app, shrunk to icon size, so the widget can show it. */
    private void saveIconPicture(android.net.Uri uri, int kind, String slot) {
        loader.execute(() -> {
            String path = null;
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    BitmapFactory.decodeStream(in, null, o);
                }
                int sample = 1;
                while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 192) {
                    sample *= 2;
                }
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = sample;
                Bitmap b;
                try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                    b = BitmapFactory.decodeStream(in, null, o2);
                }
                if (b != null) {
                    float k = 192f / Math.max(b.getWidth(), b.getHeight());
                    if (k < 1f) {
                        b = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * k)), Math.max(1, Math.round(b.getHeight() * k)), true);
                    }
                    java.io.File f = new java.io.File(getFilesDir(), "wicon_" + kind + "_" + slot + "_" + System.currentTimeMillis() + ".png");
                    try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
                        b.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    path = f.getAbsolutePath();
                }
            } catch (Exception ignored) {
                // a picture that can't be read leaves the icon as it was
            }
            final String p = path;
            ui.post(() -> {
                if (isDestroyed()) {
                    return;
                }
                if (p == null) {
                    Toast.makeText(this, "Could not use that picture", Toast.LENGTH_SHORT).show();
                } else {
                    setWidgetIcon(kind, slot, "file:" + p);
                }
            });
        });
    }

    /** A labelled slider for one widget setting, saved as a percentage; widgets redraw when you let go. */
    private View slider(String title, String key, int min, int max, String unit) {
        return slider(title, key, min, max, unit, 100);
    }

    private View slider(String title, String key, int min, int max, String unit, int def) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setTag("slider");                         // paired two to a row by pairSliders
        int now = Math.max(min, Math.min(max, Weather.prefs(this).getInt(key, def)));
        TextView label = text(title + ": " + now + unit, 12.5f, textPrimary, false);
        label.setMaxLines(2);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(label, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView reset = pill("\u21BA", false);       // a small round reset button
        reset.setTextSize(13f);
        reset.setMinHeight(dp(28));
        reset.setMinWidth(dp(36));
        reset.setPadding(dp(8), dp(2), dp(8), dp(2));
        reset.setContentDescription("Reset " + title);
        head.addView(reset);
        box.addView(head, lp(MATCH, WRAP, 4, 6, 0, 0));
        android.widget.SeekBar bar = new android.widget.SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(now - min);
        bar.setContentDescription(title);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar s, int p, boolean user) {
                label.setText(title + ": " + (p + min) + unit);
                if (user) {                          // show the change in the preview straight away
                    Weather.prefs(MainActivity.this).edit().putInt(key, p + min).apply();
                    ui.removeCallbacks(previewLater);
                    ui.postDelayed(previewLater, 40);
                }
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar s) {
                Weather.prefs(MainActivity.this).edit().putInt(key, s.getProgress() + min).apply();
                refreshWidgets();
            }
        });
        reset.setOnClickListener(v -> {
            Weather.prefs(this).edit().remove(key).apply();
            int back = Math.max(min, Math.min(max, def));
            bar.setProgress(back - min);
            label.setText(title + ": " + back + unit);
            refreshWidgets();
        });
        bar.setPadding(dp(10), dp(4), dp(10), dp(4));
        box.addView(bar, lp(MATCH, WRAP, 0, 0, 0, 0));
        return box;
    }

    /** A title and a row of buttons that change how one group of widgets looks. */
    private View choices(String title, String[] names, String key, int selected) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(text(title, 13f, textSecondary, true), lp(WRAP, WRAP, 4, 4, 0, 6));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        TextView[] set = new TextView[names.length];
        for (int i = 0; i < set.length; i++) {
            final int choice = i;
            set[i] = pill(names[i], false);
            set[i].setTextSize(13f);
            set[i].setMinHeight(dp(40));
            set[i].setOnClickListener(v -> {
                Weather.prefs(this).edit().putInt(key, choice).apply();
                styleSet(set, choice);
                refreshWidgets();
            });
            row.addView(set[i], lp(WRAP, WRAP, 0, 0, 8, 0));
        }
        styleSet(set, selected);
        hs.addView(row);
        box.addView(hs);
        return box;
    }

    /** Shows the real widget views,so the preview always matches the home screen. */
    private void fillWidgetPreviews() {
        String editing = Widgets.INSTANCE.get();     // the list shows each kind's own look, not the saved widget being edited
        Widgets.INSTANCE.remove();
        try {
            fillWidgetList();
        } finally {
            Widgets.INSTANCE.set(editing);
        }
    }

    private void fillWidgetList() {
        widgetPreviews.removeAllViews();
        int width = Math.min(480, Math.round(getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density) - 32);
        for (int k : Widgets.ORDER) {
            final int kind = k;
            int height = Widgets.HEIGHT[k], wide = Widgets.WIDTH[k] > 0 ? Widgets.WIDTH[k] : width;
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(text(Widgets.TITLES[k], 16f, textPrimary, true), new LinearLayout.LayoutParams(0, WRAP, 1f));
            TextView add = pill("Add", true);
            add.setMinHeight(dp(40));
            add.setContentDescription("Add " + Widgets.TITLES[k] + " to the home screen");
            add.setOnClickListener(v -> addWidget(kind));
            head.addView(add);
            widgetPreviews.addView(head, lp(MATCH, WRAP, 4, 14, 0, 6));

            addPreview(widgetPreviews, k, wide, height);
        }
    }

    /** Draws the real widget view into a parent, on a dark backing as on a wallpaper. */
    private void addPreview(LinearLayout parent, int k, int wide, int height) {
        FrameLayout holder = new FrameLayout(this);
        View v = Widgets.views(this, k, wide, height).apply(getApplicationContext(), holder);
        disableTaps(v);
        holder.addView(v, new FrameLayout.LayoutParams(dp(wide), dp(height)));
        GradientDrawable night = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1B2350, 0xFF56306F, 0xFFA24A62});
        night.setCornerRadius(dp(26));
        holder.setBackground(night);
        holder.setPadding(0, dp(8), 0, dp(8));
        parent.addView(holder, new LinearLayout.LayoutParams(MATCH, dp(height + 16)));
    }

    private int previewWidth() {
        return Math.min(480, Math.round(getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density) - 32);
    }

    /** The live preview at the top of "Adjust a widget". */
    private void renderAdjustPreview() {
        if (adjustPreview == null || adjustKind < 0) {
            return;
        }
        adjustPreview.removeAllViews();
        int k = adjustKind, wide = Widgets.WIDTH[k] > 0 ? Widgets.WIDTH[k] : previewWidth();
        addPreview(adjustPreview, k, wide, Widgets.HEIGHT[k]);
        if (pinnedPreview != null) {
            if (pinnedPreview.getVisibility() == View.VISIBLE) {
                renderPinned();
            } else {
                pinnedPreview.removeAllViews();
            }
        }
    }

    private final Runnable previewLater = this::renderAdjustPreview;

    private void updatePinnedPreview() {
        if (pinnedPreview == null || adjustBox == null || adjustPreview == null) {
            return;
        }
        View scroll = (View) adjustBox.getParent().getParent();
        int y = scroll.getScrollY();
        int top = adjustBox.getTop() + adjustPreview.getTop();
        int bottom = adjustBox.getBottom() - adjustPreview.getHeight();
        boolean show = y > top && y < bottom;
        if (show && pinnedPreview.getChildCount() == 0) {
            renderPinned();
        }
        pinnedPreview.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void renderPinned() {
        pinnedPreview.removeAllViews();
        int k = adjustKind, wide = Widgets.WIDTH[k] > 0 ? Widgets.WIDTH[k] : previewWidth();
        addPreview(pinnedPreview, k, wide, Widgets.HEIGHT[k]);
    }

    private void disableTaps(View v) {
        v.setClickable(false);
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                disableTaps(((ViewGroup) v).getChildAt(i));
            }
        }
    }

    private void addWidget(int kind) {
        AppWidgetManager m = getSystemService(AppWidgetManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && m != null && m.isRequestPinAppWidgetSupported()
                && m.requestPinAppWidget(new ComponentName(this, Widgets.PROVIDERS[kind]), null, null)) {
            return;
        }
        Toast.makeText(this, "Long-press the home screen, choose Widgets, then UltraGlassmorphic Icons", Toast.LENGTH_LONG).show();
    }

    private void refreshWidgets() {
        if (editPreset != 0) {
            Widgets.syncPreset(this, editPreset);
        }
        fillWidgetPreviews();
        renderAdjustPreview();
        Widgets.updateAll(this);
    }

    private void loadWeather(boolean tell) {
        loader.execute(() -> {
            String problem = null;
            try {
                Weather.fetch(getApplicationContext());
            } catch (Exception e) {
                problem = "Could not load the weather. Check your connection.";
            }
            final String p = problem;
            ui.post(() -> {
                if (isDestroyed()) {
                    return;
                }
                if (p == null) {
                    refreshWidgets();
                } else if (tell) {
                    Toast.makeText(this, p, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void showCityDialog(TextView cityButton) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(22), dp(20), dp(20));
        Dialog dialog = glassDialog(box);
        box.addView(text("Your city", 20f, textPrimary, true));
        EditText in = new EditText(this);
        in.setHint("For example Mumbai");
        in.setTextSize(16f);
        in.setTextColor(textPrimary);
        in.setHintTextColor(textSecondary);
        in.setSingleLine(true);
        in.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        in.setPadding(dp(18), 0, dp(18), 0);
        in.setBackground(glass(glassFill, 24));
        box.addView(in, lp(MATCH, dp(50), 0, 14, 0, 0));
        TextView find = pill("Search", true);
        box.addView(find, lp(MATCH, WRAP, 0, 10, 0, 0));
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        box.addView(results, lp(MATCH, WRAP, 0, 8, 0, 0));
        find.setOnClickListener(v -> {
            String q = in.getText().toString().trim();
            if (q.length() < 2) {
                return;
            }
            results.removeAllViews();
            results.addView(text("Searching", 14f, textSecondary, false));
            loader.execute(() -> {
                List<Weather.City> found = null;
                try {
                    found = Weather.search(q);
                } catch (Exception ignored) {
                    // reported below
                }
                final List<Weather.City> list = found;
                ui.post(() -> {
                    if (!dialog.isShowing()) {
                        return;
                    }
                    results.removeAllViews();
                    if (list == null || list.isEmpty()) {
                        results.addView(text(list == null ? "Could not search. Check your connection." : "No city found with that name",
                                14f, textSecondary, false));
                        return;
                    }
                    for (Weather.City c : list) {
                        TextView t = pill(c.region.isEmpty() ? c.name : c.name + ", " + c.region, false);
                        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                        t.setOnClickListener(x -> {
                            Weather.setCity(this, c);
                            cityButton.setText("City: " + c.name);
                            cityButton.setTextColor(textPrimary);
                            cityButton.setBackground(glass(glassFill, 24));
                            dialog.dismiss();
                            refreshWidgets();
                            loadWeather(true);
                        });
                        results.addView(t, lp(MATCH, WRAP, 0, 6, 0, 0));
                    }
                });
            });
        });
        in.setOnEditorActionListener((v, id, e) -> find.performClick());
        dialog.show();
    }

    private void styleSet(TextView[] set, int selected) {
        for (int i = 0; i < set.length; i++) {
            boolean on = i == selected;
            set[i].setSelected(on);
            set[i].setTextColor(on ? Color.WHITE : textPrimary);
            set[i].setBackground(on ? solid(accent, 20) : glass(glassFill, 20));
        }
    }

    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(18));
        c.setBackground(glass(glassFill, 24));
        TextView t = text(title, 16f, textPrimary, true);
        t.setPadding(0, 0, 0, dp(6));
        c.addView(t);
        return c;
    }

    private View buildTabBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        bar.setBackground(glass(glassStrong, 32));
        for (int i = 0; i < TAB_LABELS.length; i++) {
            final int ti = i;
            TextView t = text(TAB_LABELS[i], 14f, textPrimary, true);
            t.setGravity(Gravity.CENTER);
            t.setClickable(true);
            t.setFocusable(true);
            t.setOnClickListener(v -> switchTab(ti));
            tabs[i] = t;
            bar.addView(t, new LinearLayout.LayoutParams(0, dp(48), 1f));
        }
        LinearLayout holder = new LinearLayout(this);
        holder.addView(bar, lp(MATCH, WRAP, 16, 8, 16, 12));
        holder.setVisibility(pickMode ? View.GONE : View.VISIBLE);
        return holder;
    }

    private void switchTab(int tab) {
        activeTab = tab;
        for (int i = 0; i < pages.length; i++) {
            boolean on = i == tab;
            pages[i].setVisibility(on ? View.VISIBLE : View.GONE);
            tabs[i].setSelected(on);
            tabs[i].setTextColor(on ? Color.WHITE : textPrimary);
            tabs[i].setBackground(on ? solid(accent, 26) : null);
        }
    }

    private void styleChips() {
        styleSet(chips, activeVariantIndex);
        if (newChip != null) {
            styleSet(new TextView[]{newChip}, newOnly ? 0 : -1);
        }
    }

    // ---------------------------------------------------------------- dialogs

    Dialog glassDialog(View content) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(this);
        sv.setBackground(glass(dialogFill, 28));
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(content);
        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(0.45f);
            int width = getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(width - dp(32), dp(420)), WRAP);
        }
        return d;
    }

    private void showVariantDialog(String baseName) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(18), dp(22), dp(18), dp(18));
        Dialog dialog = glassDialog(box);

        ImageView big = new ImageView(this);
        box.addView(big, new LinearLayout.LayoutParams(dp(148), dp(148)));
        TextView app = text(labelOf(baseName), 22f, textPrimary, true);
        app.setGravity(Gravity.CENTER);
        box.addView(app, lp(MATCH, WRAP, 0, 10, 0, 0));
        TextView style = text("", 15f, textPrimary, false);
        style.setGravity(Gravity.CENTER);
        box.addView(style, lp(MATCH, WRAP, 0, 2, 0, 0));
        TextView file = text("", 13f, textSecondary, false);
        file.setGravity(Gravity.CENTER);
        box.addView(file, lp(MATCH, WRAP, 0, 2, 0, 10));

        final String[] chosen = {baseName};
        List<View> cells = new ArrayList<>();
        LinearLayout row = null;
        for (int i = 0; i < VARIANT_SUFFIXES.length; i++) {
            final String name = baseName + VARIANT_SUFFIXES[i];
            final String label = VARIANT_LABELS[i];
            if (getResources().getIdentifier(name, "drawable", getPackageName()) == 0) {
                continue;
            }
            if (cells.size() % 5 == 0) {
                row = new LinearLayout(this);
                box.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            FrameLayout cell = new FrameLayout(this);
            cell.setPadding(dp(5), dp(5), dp(5), dp(5));
            cell.setContentDescription(label);
            ImageView iv = new ImageView(this);
            loadInto(iv, name, dp(62));
            cell.addView(iv, new FrameLayout.LayoutParams(MATCH, dp(50)));
            cell.setOnClickListener(v -> {
                chosen[0] = name;
                loadInto(big, name, dp(148));
                style.setText(cells.size() > 1 ? label : "Alternate");
                file.setText("Icon name: " + name);
                for (View c : cells) {
                    c.setSelected(c == v);
                    c.setBackground(c == v ? glass(isDark ? 0x40FFFFFF : 0x2E5B4BFF, 16) : null);
                }
            });
            cells.add(cell);
            row.addView(cell, new LinearLayout.LayoutParams(0, WRAP, 1f));
        }
        for (int i = cells.size(); row != null && i % 5 != 0; i++) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        }
        if (!cells.isEmpty()) {
            cells.get(cells.size() > activeVariantIndex ? activeVariantIndex : 0).performClick();
        }

        if (pickMode) {
            TextView use = pill("Use this icon", true);
            use.setOnClickListener(v -> {
                dialog.dismiss();
                returnIcon(chosen[0]);
            });
            box.addView(use, lp(MATCH, WRAP, 0, 14, 0, 0));
        }
        TextView close = pill("Close", false);
        close.setOnClickListener(v -> dialog.dismiss());
        box.addView(close, lp(MATCH, WRAP, 0, pickMode ? 8 : 14, 0, 0));
        dialog.show();
    }

    /** Hands the chosen icon back to the launcher that opened the picker. */
    private void returnIcon(String name) {
        int id = getResources().getIdentifier(name, "drawable", getPackageName());
        Bitmap full = BitmapFactory.decodeResource(getResources(), id);
        if (full == null) {
            Toast.makeText(this, "Could not load this icon", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent out = new Intent();
        out.putExtra("icon", Bitmap.createScaledBitmap(full, 192, 192, true));   // small enough to pass between apps
        out.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource.fromContext(this, id));
        setResult(RESULT_OK, out);
        finish();
    }

    // ---------------------------------------------------------------- images

    /** Loads a drawable off the main thread, scaled to about the size it is shown at. */
    void loadInto(ImageView iv, String name, int targetPx) {
        String key = name + "@" + targetPx;
        iv.setTag(key);
        Bitmap hit = cache.get(key);
        iv.setImageBitmap(hit);
        if (hit != null || loader.isShutdown()) {
            return;
        }
        loader.execute(() -> {
            if (!key.equals(iv.getTag())) {
                return;                                  // scrolled away already
            }
            int id = getResources().getIdentifier(name, "drawable", getPackageName());
            if (id == 0) {
                return;
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(), id, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= targetPx) {
                sample *= 2;
            }
            o.inJustDecodeBounds = false;
            o.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeResource(getResources(), id, o);
            if (b == null) {
                return;
            }
            cache.put(key, b);
            ui.post(() -> {
                if (key.equals(iv.getTag())) {
                    iv.setImageBitmap(b);
                }
            });
        });
    }

    private String labelOf(String base) {
        String l = labels.get(base);
        return l != null ? l : base.replace('_', ' ');
    }

    // ---------------------------------------------------------------- version

    private android.content.pm.PackageInfo info() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0);
        } catch (Exception e) {
            return null;
        }
    }

    long versionCode() {
        android.content.pm.PackageInfo p = info();
        return p == null ? 1 : Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? p.getLongVersionCode() : p.versionCode;
    }

    String versionName() {
        android.content.pm.PackageInfo p = info();
        return p == null || p.versionName == null ? "" : p.versionName;
    }

    // ---------------------------------------------------------------- lists

    private class IconAdapter extends BaseAdapter {
        private final List<String> shown = new ArrayList<>();
        /** The icons to show, null for all. */
        List<String> source;

        IconAdapter() {
            filter("");
        }

        void filter(String query) {
            String q = query.trim().toLowerCase(Locale.ROOT);
            shown.clear();
            for (String n : source != null ? source : java.util.Arrays.asList(iconNames)) {
                if (q.isEmpty() || labelOf(n).toLowerCase(Locale.ROOT).contains(q)
                        || n.replace('_', ' ').contains(q)) {
                    shown.add(n);
                }
            }
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public String getItem(int position) {
            return shown.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout cell = (LinearLayout) convertView;
            if (cell == null) {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(dp(2), dp(6), dp(2), dp(6));
                ImageView icon = new ImageView(MainActivity.this);
                icon.setId(android.R.id.icon);
                cell.addView(icon, new LinearLayout.LayoutParams(dp(62), dp(62)));
                TextView name = text("", 12f, textPrimary, false);
                name.setId(android.R.id.text1);
                name.setGravity(Gravity.CENTER);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                name.setPadding(0, dp(6), 0, 0);
                cell.addView(name, new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            String base = shown.get(position);
            String name = base + VARIANT_SUFFIXES[activeVariantIndex];
            if (getResources().getIdentifier(name, "drawable", getPackageName()) == 0) {
                name = base;                             // alternates come in one style
            }
            loadInto(cell.findViewById(android.R.id.icon), name, dp(62));
            ((TextView) cell.findViewById(android.R.id.text1)).setText(labelOf(base));
            return cell;
        }
    }

    private class WallpaperAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return wallNames.length;
        }

        @Override
        public String getItem(int position) {
            return wallNames[position];
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout card = (LinearLayout) convertView;
            if (card == null) {
                card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(8), dp(8), dp(8), dp(12));
                card.setBackground(glass(glassFill, 24));
                ImageView image = new ImageView(MainActivity.this);
                image.setId(android.R.id.icon);
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                roundCorners(image, 18);
                card.addView(image, new LinearLayout.LayoutParams(MATCH, dp(280)));
                TextView name = text("", 14f, textPrimary, true);
                name.setId(android.R.id.text1);
                name.setGravity(Gravity.CENTER);
                name.setPadding(0, dp(10), 0, 0);
                card.addView(name, new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            loadInto(card.findViewById(android.R.id.icon), wallNames[position], dp(200));
            ((TextView) card.findViewById(android.R.id.text1)).setText(wallTitles[position]);
            return card;
        }
    }
}
