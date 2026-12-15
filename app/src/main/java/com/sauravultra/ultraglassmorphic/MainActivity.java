package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.res.Resources;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    private static final String OTA_URL =
            "https://github.com/sauravultra98/UltraGlassmorhic-Icons/releases/latest/download/ota.json";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F4F6FA"));
        root.setPadding(24, 48, 24, 24);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(16, 8, 16, 8);

        TextView header = new TextView(this);
        header.setText("UltraGlassmorphic Icons");
        header.setTextSize(20f);
        header.setTextColor(Color.parseColor("#111827"));
        topBar.addView(header, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        android.content.SharedPreferences prefs = getSharedPreferences("ota_prefs", MODE_PRIVATE);
        boolean otaOptIn = prefs.getBoolean("ota_opt_in", false);

        android.widget.CheckBox optInBox = new android.widget.CheckBox(this);
        optInBox.setText("Auto OTA");
        optInBox.setTextSize(12f);
        optInBox.setChecked(otaOptIn);
        optInBox.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("ota_opt_in", isChecked).apply();
            if (isChecked) {
                checkForUpdates();
            }
        });
        topBar.addView(optInBox);

        Button otaBtn = new Button(this);
        otaBtn.setText("Check OTA");
        otaBtn.setTextSize(12f);
        otaBtn.setOnClickListener(v -> checkForUpdates());
        topBar.addView(otaBtn);

        root.addView(topBar);

        if (otaOptIn) {
            checkForUpdates();
        }

        TextView sub = new TextView(this);
        sub.setText("Tap any icon to view its label. Apply from your launcher settings.");
        sub.setTextSize(13f);
        sub.setTextColor(Color.parseColor("#6B7280"));
        sub.setPadding(16, 0, 16, 20);
        root.addView(sub);

        String[] iconNames = getResources().getStringArray(R.array.icon_pack);

        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(24);
        grid.setHorizontalSpacing(16);
        grid.setAdapter(new IconAdapter(iconNames));
        grid.setOnItemClickListener((parent, view, position, id) -> {
            String raw = iconNames[position];
            String label = formatLabel(raw);
            int resId = getResources().getIdentifier(raw, "drawable", getPackageName());

            LinearLayout dlgView = new LinearLayout(this);
            dlgView.setOrientation(LinearLayout.VERTICAL);
            dlgView.setGravity(Gravity.CENTER);
            dlgView.setPadding(48, 36, 48, 24);

            if (resId != 0) {
                ImageView preview = new ImageView(this);
                preview.setImageResource(resId);
                dlgView.addView(preview, new LinearLayout.LayoutParams(192, 192));
            }

            TextView nameTv = new TextView(this);
            nameTv.setText(label);
            nameTv.setTextSize(18f);
            nameTv.setTextColor(Color.parseColor("#111827"));
            nameTv.setPadding(0, 20, 0, 4);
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

    private void checkForUpdates() {
        Toast.makeText(this, "Checking for OTA updates...", Toast.LENGTH_SHORT).show();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            try {
                URL url = new URL(OTA_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setInstanceFollowRedirects(true);

                int code = conn.getResponseCode();
                if (code != 200) {
                    mainHandler.post(() -> Toast.makeText(this,
                            "No OTA release found yet (HTTP " + code + ")", Toast.LENGTH_SHORT).show());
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
                int remoteCode = json.optInt("versionCode", 0);
                String remoteName = json.optString("versionName", "1.0.0");
                String changelog = json.optString("changelog", "New update available");
                String downloadUrl = json.optString("downloadUrl", "");

                PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
                int localCode = pInfo.versionCode;

                mainHandler.post(() -> {
                    if (remoteCode > localCode && !downloadUrl.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("Update Available (v" + remoteName + ")")
                                .setMessage(changelog)
                                .setPositiveButton("Update Now", (d, w) -> downloadAndInstallApk(downloadUrl))
                                .setNegativeButton("Later", null)
                                .show();
                    } else {
                        Toast.makeText(this, "You are on the latest version (v" + pInfo.versionName + ")",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this,
                        "OTA check failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void downloadAndInstallApk(String apkUrl) {
        Toast.makeText(this, "Downloading update...", Toast.LENGTH_SHORT).show();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            try {
                URL url = new URL(apkUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setInstanceFollowRedirects(true);

                java.io.File outFile = new java.io.File(getCacheDir(), "update.apk");
                try (java.io.InputStream in = conn.getInputStream();
                     java.io.FileOutputStream out = new java.io.FileOutputStream(outFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) != -1) {
                        out.write(buf, 0, len);
                    }
                }

                mainHandler.post(() -> {
                    Uri apkUri = Uri.parse("content://com.sauravultra.ultraglassmorphic.apkprovider/update.apk");
                    Intent installIntent = new Intent(Intent.ACTION_VIEW);
                    installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
                    installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(installIntent);
                });
            } catch (Exception e) {
                mainHandler.post(() -> Toast.makeText(this,
                        "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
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
                cell.addView(iv, new LinearLayout.LayoutParams(128, 128));

                tv = new TextView(MainActivity.this);
                tv.setId(android.R.id.text1);
                tv.setTextSize(11f);
                tv.setTextColor(Color.parseColor("#374151"));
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
