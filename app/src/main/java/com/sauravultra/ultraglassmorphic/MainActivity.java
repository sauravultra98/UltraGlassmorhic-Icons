package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.app.WallpaperManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    private static final String OTA_URL =
            "https://github.com/sauravultra98/UltraGlassmorhic-Icons/releases/latest/download/ota.json";
    private static final int REQ_INSTALL_UNKNOWN_APPS = 1001;

    private static final String[] VARIANT_SUFFIXES = {"", "_v2", "_v3", "_v4", "_v5"};
    private static final String[] VARIANT_LABELS = {
            "Layered Glass", "Orb Glass", "Frosted Squircle", "Obsidian Circle", "Pearl Badge"
    };

    private static final String[] WALLPAPER_NAMES = {
            "wp_01_aurora_glass",
            "wp_02_sunset_frost",
            "wp_03_cobalt_prism",
            "wp_04_pearl_bloom",
            "wp_05_emerald_mist",
            "wp_06_obsidian_neon",
    };
    private static final String[] WALLPAPER_TITLES = {
            "Aurora Glass",
            "Sunset Frost",
            "Cobalt Prism",
            "Pearl Bloom",
            "Emerald Mist",
            "Obsidian Neon",
    };

    // Theme palette (auto follows system Light / Dark mode)
    private boolean isDark;
    private int bgRoot, bgCard, borderCard, textPrimary, textSecondary, accent, accentSoft, chipInactiveBg, chipInactiveBorder;

    private String pendingApkUrl = null;
    private int activeVariantIndex = 0;
    private boolean showingWallpapers = false;

    private IconAdapter iconAdapter;
    private WallpaperAdapter wpAdapter;
    private LinearLayout iconsSection;
    private LinearLayout wallpapersSection;
    private Button tabIconsBtn, tabWallsBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initThemePalette();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgRoot);
        root.setPadding(24, 52, 24, 16);

        // Header row: title + installed version badge
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(12, 8, 12, 4);

        TextView header = new TextView(this);
        header.setText("UltraGlassmorphic Icons");
        header.setTextSize(20f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextColor(textPrimary);
        titleRow.addView(header, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView verBadge = new TextView(this);
        verBadge.setText("v" + getLocalVersionName());
        verBadge.setTextSize(12f);
        verBadge.setTextColor(accent);
        verBadge.setPadding(18, 6, 18, 6);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(accentSoft);
        badgeBg.setCornerRadius(32f);
        verBadge.setBackground(badgeBg);
        titleRow.addView(verBadge);

        root.addView(titleRow);

        // Subtitle
        TextView sub = new TextView(this);
        sub.setText("Icons (5 glass variants each) & 1550×2691 wallpapers.");
        sub.setTextSize(13f);
        sub.setTextColor(textSecondary);
        sub.setPadding(12, 2, 12, 14);
        root.addView(sub);

        // OTA Controls Card — vertical 2-row layout so buttons are NEVER clipped
        LinearLayout otaCard = new LinearLayout(this);
        otaCard.setOrientation(LinearLayout.VERTICAL);
        otaCard.setPadding(24, 14, 24, 18);
        GradientDrawable otaBg = new GradientDrawable();
        otaBg.setColor(bgCard);
        otaBg.setCornerRadius(28f);
        otaBg.setStroke(2, borderCard);
        otaCard.setBackground(otaBg);

        SharedPreferences prefs = getSharedPreferences("ota_prefs", MODE_PRIVATE);
        boolean otaOptIn = prefs.getBoolean("ota_opt_in", false);

        CheckBox optInBox = new CheckBox(this);
        optInBox.setText("Auto-check OTA updates on launch");
        optInBox.setTextSize(13f);
        optInBox.setTextColor(textPrimary);
        optInBox.setChecked(otaOptIn);
        optInBox.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("ota_opt_in", isChecked).apply();
            if (isChecked) {
                checkForUpdates(true);
            }
        });
        otaCard.addView(optInBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button otaBtn = new Button(this);
        otaBtn.setText("Check for Updates (OTA)");
        otaBtn.setTextSize(14f);
        otaBtn.setTypeface(Typeface.DEFAULT_BOLD);
        otaBtn.setAllCaps(false);
        otaBtn.setTextColor(Color.WHITE);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(accent);
        btnBg.setCornerRadius(24f);
        otaBtn.setBackground(btnBg);
        otaBtn.setPadding(24, 16, 24, 16);
        otaBtn.setOnClickListener(v -> checkForUpdates(false));
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 10, 0, 0);
        otaCard.addView(otaBtn, btnParams);

        LinearLayout.LayoutParams otaParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        otaParams.setMargins(4, 0, 4, 14);
        root.addView(otaCard, otaParams);

        if (otaOptIn) {
            checkForUpdates(true);
        }

        // Segmented Tab Row: Icons | Wallpapers
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setPadding(4, 0, 4, 14);

        tabIconsBtn = new Button(this);
        tabIconsBtn.setText("Icons");
        tabIconsBtn.setAllCaps(false);
        tabIconsBtn.setTextSize(13f);
        tabIconsBtn.setTypeface(Typeface.DEFAULT_BOLD);
        tabIconsBtn.setOnClickListener(v -> switchTab(false));
        LinearLayout.LayoutParams tp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp1.setMargins(0, 0, 8, 0);
        tabRow.addView(tabIconsBtn, tp1);

        tabWallsBtn = new Button(this);
        tabWallsBtn.setText("Wallpapers");
        tabWallsBtn.setAllCaps(false);
        tabWallsBtn.setTextSize(13f);
        tabWallsBtn.setTypeface(Typeface.DEFAULT_BOLD);
        tabWallsBtn.setOnClickListener(v -> switchTab(true));
        LinearLayout.LayoutParams tp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp2.setMargins(8, 0, 0, 0);
        tabRow.addView(tabWallsBtn, tp2);

        root.addView(tabRow);

        // --- ICONS SECTION ---
        iconsSection = new LinearLayout(this);
        iconsSection.setOrientation(LinearLayout.VERTICAL);

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(4, 0, 4, 14);
        Button[] chips = new Button[VARIANT_LABELS.length];

        for (int i = 0; i < VARIANT_LABELS.length; i++) {
            final int vi = i;
            Button chip = new Button(this);
            chip.setText(VARIANT_LABELS[i]);
            chip.setTextSize(12f);
            chip.setAllCaps(false);
            chip.setPadding(24, 10, 24, 10);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.setMargins(0, 0, 12, 0);
            chip.setOnClickListener(v -> {
                activeVariantIndex = vi;
                styleChips(chips, vi);
                iconAdapter.notifyDataSetChanged();
            });
            chips[i] = chip;
            chipRow.addView(chip, cp);
        }
        styleChips(chips, activeVariantIndex);
        chipScroll.addView(chipRow);
        iconsSection.addView(chipScroll);

        String[] iconNames = getResources().getStringArray(R.array.icon_pack);
        GridView iconGrid = new GridView(this);
        iconGrid.setNumColumns(4);
        iconGrid.setVerticalSpacing(16);
        iconGrid.setHorizontalSpacing(12);
        iconAdapter = new IconAdapter(iconNames);
        iconGrid.setAdapter(iconAdapter);
        iconGrid.setOnItemClickListener((parent, view, position, id) -> showVariantDialog(iconNames[position]));
        iconsSection.addView(iconGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(iconsSection, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // --- WALLPAPERS SECTION ---
        wallpapersSection = new LinearLayout(this);
        wallpapersSection.setOrientation(LinearLayout.VERTICAL);

        GridView wpGrid = new GridView(this);
        wpGrid.setNumColumns(2);
        wpGrid.setVerticalSpacing(20);
        wpGrid.setHorizontalSpacing(18);
        wpAdapter = new WallpaperAdapter();
        wpGrid.setAdapter(wpAdapter);
        wpGrid.setOnItemClickListener((parent, view, position, id) -> showWallpaperDialog(position));
        wallpapersSection.addView(wpGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(wallpapersSection, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        switchTab(false);
        setContentView(root);
    }

    private void initThemePalette() {
        int night = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        isDark = (night == Configuration.UI_MODE_NIGHT_YES);
        if (isDark) {
            bgRoot = Color.parseColor("#0B1120");
            bgCard = Color.parseColor("#CC1E293B");
            borderCard = Color.parseColor("#334155");
            textPrimary = Color.parseColor("#F8FAFC");
            textSecondary = Color.parseColor("#94A3B8");
            accent = Color.parseColor("#6366F1");
            accentSoft = Color.parseColor("#312E81");
            chipInactiveBg = Color.parseColor("#1E293B");
            chipInactiveBorder = Color.parseColor("#334155");
        } else {
            bgRoot = Color.parseColor("#EEF2FF");
            bgCard = Color.parseColor("#E6FFFFFF");
            borderCard = Color.parseColor("#FFFFFFFF");
            textPrimary = Color.parseColor("#0F172A");
            textSecondary = Color.parseColor("#64748B");
            accent = Color.parseColor("#4F46E5");
            accentSoft = Color.parseColor("#E0E7FF");
            chipInactiveBg = Color.parseColor("#FFFFFF");
            chipInactiveBorder = Color.parseColor("#CBD5E1");
        }
    }

    private void switchTab(boolean showWallpapers) {
        showingWallpapers = showWallpapers;
        iconsSection.setVisibility(showWallpapers ? View.GONE : View.VISIBLE);
        wallpapersSection.setVisibility(showWallpapers ? View.VISIBLE : View.GONE);

        GradientDrawable activeBg = new GradientDrawable();
        activeBg.setColor(accent);
        activeBg.setCornerRadius(24f);

        GradientDrawable inactiveBg = new GradientDrawable();
        inactiveBg.setColor(chipInactiveBg);
        inactiveBg.setStroke(2, chipInactiveBorder);
        inactiveBg.setCornerRadius(24f);

        if (showWallpapers) {
            tabWallsBtn.setBackground(activeBg);
            tabWallsBtn.setTextColor(Color.WHITE);
            tabIconsBtn.setBackground(inactiveBg);
            tabIconsBtn.setTextColor(textPrimary);
        } else {
            tabIconsBtn.setBackground(activeBg);
            tabIconsBtn.setTextColor(Color.WHITE);
            tabWallsBtn.setBackground(inactiveBg);
            tabWallsBtn.setTextColor(textPrimary);
        }
    }

    private void styleChips(Button[] chips, int selected) {
        for (int i = 0; i < chips.length; i++) {
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(32f);
            if (i == selected) {
                bg.setColor(accent);
                chips[i].setTextColor(Color.WHITE);
            } else {
                bg.setColor(chipInactiveBg);
                bg.setStroke(2, chipInactiveBorder);
                chips[i].setTextColor(textPrimary);
            }
            chips[i].setBackground(bg);
        }
    }

    private void showVariantDialog(String baseName) {
        String label = formatLabel(baseName);

        LinearLayout dlgView = new LinearLayout(this);
        dlgView.setOrientation(LinearLayout.VERTICAL);
        dlgView.setGravity(Gravity.CENTER_HORIZONTAL);
        dlgView.setBackgroundColor(isDark ? Color.parseColor("#0F172A") : Color.WHITE);
        dlgView.setPadding(36, 36, 36, 20);

        TextView titleTv = new TextView(this);
        titleTv.setText(label);
        titleTv.setTextSize(20f);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(textPrimary);
        dlgView.addView(titleTv);

        TextView hintTv = new TextView(this);
        hintTv.setText("5 glassmorphic variants available in your launcher picker");
        hintTv.setTextSize(12f);
        hintTv.setTextColor(textSecondary);
        hintTv.setPadding(0, 6, 0, 20);
        dlgView.addView(hintTv);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Resources res = getResources();
        for (int i = 0; i < VARIANT_SUFFIXES.length; i++) {
            String vName = baseName + VARIANT_SUFFIXES[i];
            int resId = res.getIdentifier(vName, "drawable", getPackageName());

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(16, 16, 16, 12);
            GradientDrawable cBg = new GradientDrawable();
            cBg.setColor(i == 3 ? Color.parseColor("#1E293B") : (isDark ? Color.parseColor("#334155") : Color.parseColor("#F1F5F9")));
            cBg.setCornerRadius(24f);
            card.setBackground(cBg);

            ImageView iv = new ImageView(this);
            if (resId != 0) {
                iv.setImageResource(resId);
            }
            card.addView(iv, new LinearLayout.LayoutParams(160, 160));

            TextView vt = new TextView(this);
            vt.setText(VARIANT_LABELS[i]);
            vt.setTextSize(11f);
            vt.setTextColor(i == 3 || isDark ? Color.WHITE : Color.parseColor("#334155"));
            vt.setPadding(0, 10, 0, 0);
            card.addView(vt);

            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.setMargins(8, 0, 8, 0);
            row.addView(card, cp);
        }
        scroll.addView(row);
        dlgView.addView(scroll);

        new AlertDialog.Builder(this)
                .setView(dlgView)
                .setPositiveButton("Close", null)
                .show();
    }

    private void showWallpaperDialog(int position) {
        String wpName = WALLPAPER_NAMES[position];
        String wpTitle = WALLPAPER_TITLES[position];
        int resId = getResources().getIdentifier(wpName, "drawable", getPackageName());
        if (resId == 0) {
            Toast.makeText(this, "Wallpaper resource not found", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout dlgView = new LinearLayout(this);
        dlgView.setOrientation(LinearLayout.VERTICAL);
        dlgView.setGravity(Gravity.CENTER_HORIZONTAL);
        dlgView.setBackgroundColor(isDark ? Color.parseColor("#0F172A") : Color.WHITE);
        dlgView.setPadding(32, 32, 32, 16);

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setImageResource(resId);
        dlgView.addView(preview, new LinearLayout.LayoutParams(420, 728));

        TextView titleTv = new TextView(this);
        titleTv.setText(wpTitle + " (1550×2691)");
        titleTv.setTextSize(16f);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(textPrimary);
        titleTv.setPadding(0, 16, 0, 4);
        dlgView.addView(titleTv);

        new AlertDialog.Builder(this)
                .setView(dlgView)
                .setPositiveButton("Set Wallpaper", (d, w) -> applyWallpaper(resId, wpTitle))
                .setNegativeButton("Close", null)
                .show();
    }

    private void applyWallpaper(int resId, String title) {
        Toast.makeText(this, "Applying " + title + "...", Toast.LENGTH_SHORT).show();
        Handler mainHandler = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                Bitmap bmp = BitmapFactory.decodeResource(getResources(), resId);
                WallpaperManager wm = WallpaperManager.getInstance(this);
                wm.setBitmap(bmp);
                mainHandler.post(() -> Toast.makeText(this,
                        title + " set as wallpaper!", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this,
                        "Failed to set wallpaper: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private long getLocalVersionCode() {
        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return pInfo.getLongVersionCode();
            }
            return pInfo.versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    private String getLocalVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "3.0.0";
        }
    }

    private String formatLabel(String raw) {
        String clean = raw.replaceFirst("^ic_", "").replace("_", " ");
        StringBuilder sb = new StringBuilder();
        for (String word : clean.split(" ")) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                  .append(word.substring(1)).append(" ");
            }
        }
        return sb.toString().trim();
    }

    private void checkForUpdates(boolean silentIfLatest) {
        if (!silentIfLatest) {
            Toast.makeText(this, "Checking for OTA updates...", Toast.LENGTH_SHORT).show();
        }
        Handler mainHandler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            try {
                URL url = new URL(OTA_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setInstanceFollowRedirects(true);

                int code = conn.getResponseCode();
                if (code != 200) {
                    if (!silentIfLatest) {
                        mainHandler.post(() -> Toast.makeText(this,
                                "No OTA release published yet (HTTP " + code + ")", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                long remoteCode = json.optLong("versionCode", 0);
                String remoteName = json.optString("versionName", "1.0.0");
                String changelog = json.optString("changelog", "New update available");
                String downloadUrl = json.optString("downloadUrl", "");

                long localCode = getLocalVersionCode();
                String localName = getLocalVersionName();

                mainHandler.post(() -> {
                    if (remoteCode > localCode && !downloadUrl.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("Update Available (v" + remoteName + ")")
                                .setMessage(changelog)
                                .setPositiveButton("Update Now", (d, w) -> startOtaInstall(downloadUrl))
                                .setNegativeButton("Later", null)
                                .show();
                    } else if (!silentIfLatest) {
                        Toast.makeText(this, "You are on the latest version (v" + localName + ")",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                if (!silentIfLatest) {
                    mainHandler.post(() -> Toast.makeText(this,
                            "OTA check failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private void startOtaInstall(String apkUrl) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !getPackageManager().canRequestPackageInstalls()) {
            pendingApkUrl = apkUrl;
            new AlertDialog.Builder(this)
                    .setTitle("Allow App Installs")
                    .setMessage("To install OTA updates directly inside the app, enable \"Install unknown apps\" for UltraGlassmorphic Icons.")
                    .setPositiveButton("Open Settings", (d, w) -> {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intent, REQ_INSTALL_UNKNOWN_APPS);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        downloadAndInstallApk(apkUrl);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_INSTALL_UNKNOWN_APPS && pendingApkUrl != null) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    getPackageManager().canRequestPackageInstalls()) {
                String url = pendingApkUrl;
                pendingApkUrl = null;
                downloadAndInstallApk(url);
            } else {
                Toast.makeText(this, "Install permission is required for in-app OTA updates.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void downloadAndInstallApk(String apkUrl) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(isDark ? Color.parseColor("#0F172A") : Color.WHITE);
        box.setPadding(44, 36, 44, 24);

        TextView titleTv = new TextView(this);
        titleTv.setText("Updating UltraGlassmorphic Icons");
        titleTv.setTextSize(17f);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(textPrimary);
        box.addView(titleTv);

        TextView statusTv = new TextView(this);
        statusTv.setText("Connecting to server...");
        statusTv.setTextSize(13f);
        statusTv.setTextColor(textSecondary);
        statusTv.setPadding(0, 8, 0, 20);
        box.addView(statusTv);

        android.widget.ProgressBar bar = new android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        bar.setIndeterminate(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
            bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));
        }
        box.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 36));

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setPadding(0, 12, 0, 0);

        TextView bytesTv = new TextView(this);
        bytesTv.setText("0.0 MB");
        bytesTv.setTextSize(12f);
        bytesTv.setTextColor(textSecondary);
        metaRow.addView(bytesTv, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView pctTv = new TextView(this);
        pctTv.setText("0%");
        pctTv.setTextSize(13f);
        pctTv.setTypeface(Typeface.DEFAULT_BOLD);
        pctTv.setTextColor(accent);
        metaRow.addView(pctTv);

        box.addView(metaRow);

        final boolean[] cancelled = {false};
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(box)
                .setCancelable(false)
                .setNegativeButton("Cancel", (d, w) -> cancelled[0] = true)
                .show();

        Handler mainHandler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            try {
                URL url = new URL(apkUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setInstanceFollowRedirects(true);
                conn.connect();

                int httpCode = conn.getResponseCode();
                if (httpCode != HttpURLConnection.HTTP_OK) {
                    throw new java.io.IOException("Server returned HTTP " + httpCode);
                }

                int totalBytes = conn.getContentLength();
                File outFile = new File(getCacheDir(), "update.apk");
                if (outFile.exists()) {
                    outFile.delete();
                }

                mainHandler.post(() -> {
                    statusTv.setText("Downloading update...");
                    if (totalBytes > 0) {
                        bar.setIndeterminate(false);
                    }
                });

                try (InputStream in = conn.getInputStream();
                     FileOutputStream out = new FileOutputStream(outFile)) {
                    byte[] buf = new byte[16384];
                    long downloaded = 0;
                    int len;
                    long lastUiUpdate = 0;

                    while ((len = in.read(buf)) != -1) {
                        if (cancelled[0]) {
                            outFile.delete();
                            mainHandler.post(() -> Toast.makeText(this,
                                    "Update cancelled", Toast.LENGTH_SHORT).show());
                            return;
                        }
                        out.write(buf, 0, len);
                        downloaded += len;

                        long now = System.currentTimeMillis();
                        if (now - lastUiUpdate > 80 || (totalBytes > 0 && downloaded >= totalBytes)) {
                            lastUiUpdate = now;
                            final long dNow = downloaded;
                            mainHandler.post(() -> {
                                String dlMb = String.format(java.util.Locale.US, "%.1f MB", dNow / 1048576.0);
                                if (totalBytes > 0) {
                                    int pct = (int) ((dNow * 100L) / totalBytes);
                                    if (pct > 100) pct = 100;
                                    String totMb = String.format(java.util.Locale.US, "%.1f MB", totalBytes / 1048576.0);
                                    bar.setIndeterminate(false);
                                    bar.setProgress(pct);
                                    bytesTv.setText(dlMb + " / " + totMb);
                                    pctTv.setText(pct + "%");
                                } else {
                                    bytesTv.setText(dlMb);
                                    pctTv.setText("...");
                                }
                            });
                        }
                    }
                    out.flush();
                }

                if (!outFile.exists() || outFile.length() < 1024 * 50) {
                    throw new java.io.IOException("Downloaded APK is incomplete (" + outFile.length() + " bytes)");
                }
                outFile.setReadable(true, false);

                mainHandler.post(() -> {
                    statusTv.setText("Launching installer...");
                    bar.setIndeterminate(false);
                    bar.setProgress(100);
                    pctTv.setText("100%");
                    dialog.dismiss();

                    try {
                        Uri apkUri = Uri.parse("content://com.sauravultra.ultraglassmorphic.apkprovider/update.apk");
                        Intent installIntent = new Intent(Intent.ACTION_VIEW);
                        installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
                        installIntent.setClipData(android.content.ClipData.newRawUri("update.apk", apkUri));
                        installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(installIntent);
                    } catch (Exception ex) {
                        Toast.makeText(this, "Cannot launch installer: " + ex.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    dialog.dismiss();
                    Toast.makeText(this,
                            "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private class IconAdapter extends BaseAdapter {
        private final String[] names;

        IconAdapter(String[] names) {
            this.names = names;
        }

        @Override
        public int getCount() {
            return names.length;
        }

        @Override
        public Object getItem(int position) {
            return names[position];
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout cell;
            ImageView iv;
            TextView tv;

            if (convertView == null) {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(6, 10, 6, 10);

                iv = new ImageView(MainActivity.this);
                iv.setId(android.R.id.icon);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                cell.addView(iv, new LinearLayout.LayoutParams(150, 150));

                tv = new TextView(MainActivity.this);
                tv.setId(android.R.id.text1);
                tv.setTextSize(11f);
                tv.setTextColor(textSecondary);
                tv.setGravity(Gravity.CENTER);
                tv.setMaxLines(1);
                tv.setPadding(0, 8, 0, 0);
                cell.addView(tv);
            } else {
                cell = (LinearLayout) convertView;
                iv = cell.findViewById(android.R.id.icon);
                tv = cell.findViewById(android.R.id.text1);
            }

            String base = names[position];
            String name = base + VARIANT_SUFFIXES[activeVariantIndex];
            Resources res = getResources();
            int resId = res.getIdentifier(name, "drawable", getPackageName());
            if (resId == 0) {
                resId = res.getIdentifier(base, "drawable", getPackageName());
            }
            if (resId != 0) {
                iv.setImageResource(resId);
            }
            tv.setText(formatLabel(base));
            return cell;
        }
    }

    private class WallpaperAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return WALLPAPER_NAMES.length;
        }

        @Override
        public Object getItem(int position) {
            return WALLPAPER_NAMES[position];
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout card;
            ImageView iv;
            TextView tv;

            if (convertView == null) {
                card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.CENTER);
                card.setPadding(12, 12, 12, 14);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(bgCard);
                bg.setCornerRadius(28f);
                bg.setStroke(2, borderCard);
                card.setBackground(bg);

                iv = new ImageView(MainActivity.this);
                iv.setId(android.R.id.icon);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.addView(iv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 460));

                tv = new TextView(MainActivity.this);
                tv.setId(android.R.id.text1);
                tv.setTextSize(13f);
                tv.setTypeface(Typeface.DEFAULT_BOLD);
                tv.setTextColor(textPrimary);
                tv.setGravity(Gravity.CENTER);
                tv.setPadding(0, 12, 0, 0);
                card.addView(tv);
            } else {
                card = (LinearLayout) convertView;
                iv = card.findViewById(android.R.id.icon);
                tv = card.findViewById(android.R.id.text1);
            }

            int resId = getResources().getIdentifier(WALLPAPER_NAMES[position], "drawable", getPackageName());
            if (resId != 0) {
                iv.setImageResource(resId);
            }
            tv.setText(WALLPAPER_TITLES[position]);
            return card;
        }
    }
}
