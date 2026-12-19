package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.Resources;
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

    private String pendingApkUrl = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#EEF2FF"));
        root.setPadding(24, 52, 24, 16);

        // Header row: title + installed version badge
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(16, 8, 16, 4);

        TextView header = new TextView(this);
        header.setText("UltraGlassmorphic Icons");
        header.setTextSize(21f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextColor(Color.parseColor("#0F172A"));
        titleRow.addView(header, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView verBadge = new TextView(this);
        verBadge.setText("v" + getLocalVersionName());
        verBadge.setTextSize(12f);
        verBadge.setTextColor(Color.parseColor("#4F46E5"));
        verBadge.setPadding(18, 6, 18, 6);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(Color.parseColor("#E0E7FF"));
        badgeBg.setCornerRadius(32f);
        verBadge.setBackground(badgeBg);
        titleRow.addView(verBadge);

        root.addView(titleRow);

        // Subtitle
        TextView sub = new TextView(this);
        sub.setText("Tap any icon to view its label. Apply from your launcher settings.");
        sub.setTextSize(13f);
        sub.setTextColor(Color.parseColor("#64748B"));
        sub.setPadding(16, 2, 16, 16);
        root.addView(sub);

        // OTA Controls Card
        LinearLayout otaBar = new LinearLayout(this);
        otaBar.setOrientation(LinearLayout.HORIZONTAL);
        otaBar.setGravity(Gravity.CENTER_VERTICAL);
        otaBar.setPadding(20, 12, 20, 12);
        GradientDrawable otaBg = new GradientDrawable();
        otaBg.setColor(Color.parseColor("#CCFFFFFF"));
        otaBg.setCornerRadius(28f);
        otaBg.setStroke(2, Color.parseColor("#FFFFFFFF"));
        otaBar.setBackground(otaBg);

        SharedPreferences prefs = getSharedPreferences("ota_prefs", MODE_PRIVATE);
        boolean otaOptIn = prefs.getBoolean("ota_opt_in", false);

        CheckBox optInBox = new CheckBox(this);
        optInBox.setText("Auto OTA updates");
        optInBox.setTextSize(13f);
        optInBox.setTextColor(Color.parseColor("#334155"));
        optInBox.setChecked(otaOptIn);
        optInBox.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("ota_opt_in", isChecked).apply();
            if (isChecked) {
                checkForUpdates(true);
            }
        });
        otaBar.addView(optInBox, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button otaBtn = new Button(this);
        otaBtn.setText("Check OTA");
        otaBtn.setTextSize(12f);
        otaBtn.setAllCaps(false);
        otaBtn.setTextColor(Color.WHITE);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#4F46E5"));
        btnBg.setCornerRadius(24f);
        otaBtn.setBackground(btnBg);
        otaBtn.setPadding(28, 12, 28, 12);
        otaBtn.setOnClickListener(v -> checkForUpdates(false));
        otaBar.addView(otaBtn);

        LinearLayout.LayoutParams otaParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        otaParams.setMargins(8, 0, 8, 20);
        root.addView(otaBar, otaParams);

        if (otaOptIn) {
            checkForUpdates(true);
        }

        String[] iconNames = getResources().getStringArray(R.array.icon_pack);

        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(18);
        grid.setHorizontalSpacing(14);
        grid.setAdapter(new IconAdapter(iconNames));
        grid.setOnItemClickListener((parent, view, position, id) -> {
            String raw = iconNames[position];
            String label = formatLabel(raw);
            int resId = getResources().getIdentifier(raw, "drawable", getPackageName());

            LinearLayout dlgView = new LinearLayout(this);
            dlgView.setOrientation(LinearLayout.VERTICAL);
            dlgView.setGravity(Gravity.CENTER);
            dlgView.setPadding(48, 40, 48, 24);

            if (resId != 0) {
                ImageView preview = new ImageView(this);
                preview.setImageResource(resId);
                dlgView.addView(preview, new LinearLayout.LayoutParams(256, 256));
            }

            TextView nameTv = new TextView(this);
            nameTv.setText(label);
            nameTv.setTextSize(19f);
            nameTv.setTypeface(Typeface.DEFAULT_BOLD);
            nameTv.setTextColor(Color.parseColor("#0F172A"));
            nameTv.setPadding(0, 24, 0, 4);
            dlgView.addView(nameTv);

            new AlertDialog.Builder(this)
                    .setView(dlgView)
                    .setPositiveButton("OK", null)
                    .show();
        });

        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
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
            return "1.0.0";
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
        // Android 8+ requires user permission to install APKs from unknown sources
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
        ProgressDialog progress = new ProgressDialog(this);
        progress.setTitle("Downloading Update");
        progress.setMessage("Please wait...");
        progress.setIndeterminate(true);
        progress.setCancelable(false);
        progress.show();

        Handler mainHandler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            try {
                URL url = new URL(apkUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setInstanceFollowRedirects(true);

                File outFile = new File(getCacheDir(), "update.apk");
                try (InputStream in = conn.getInputStream();
                     FileOutputStream out = new FileOutputStream(outFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) != -1) {
                        out.write(buf, 0, len);
                    }
                }

                mainHandler.post(() -> {
                    progress.dismiss();
                    Uri apkUri = Uri.parse("content://com.sauravultra.ultraglassmorphic.apkprovider/update.apk");
                    Intent installIntent = new Intent(Intent.ACTION_VIEW);
                    installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
                    installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(installIntent);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    progress.dismiss();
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
                cell.setPadding(8, 12, 8, 12);

                iv = new ImageView(MainActivity.this);
                iv.setId(android.R.id.icon);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                cell.addView(iv, new LinearLayout.LayoutParams(140, 140));

                tv = new TextView(MainActivity.this);
                tv.setId(android.R.id.text1);
                tv.setTextSize(11f);
                tv.setTextColor(Color.parseColor("#334155"));
                tv.setGravity(Gravity.CENTER);
                tv.setMaxLines(1);
                tv.setPadding(0, 8, 0, 0);
                cell.addView(tv);
            } else {
                cell = (LinearLayout) convertView;
                iv = cell.findViewById(android.R.id.icon);
                tv = cell.findViewById(android.R.id.text1);
            }

            String name = names[position];
            Resources res = getResources();
            int resId = res.getIdentifier(name, "drawable", getPackageName());
            if (resId != 0) {
                iv.setImageResource(resId);
            }
            tv.setText(formatLabel(name));
            return cell;
        }
    }
}
