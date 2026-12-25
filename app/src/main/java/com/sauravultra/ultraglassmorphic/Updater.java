package com.sauravultra.ultraglassmorphic;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/** Finds, downloads, checks and installs new versions published on this project's GitHub releases. */
final class Updater {

    static final int REQ_INSTALL = 1001;
    private static final String OTA_URL =
            "https://github.com/sauravultra98/UltraGlassmorhic-Icons/releases/latest/download/ota.json";
    private static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT, WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;

    private static final class Release {
        long code, size;
        String name, notes, url, sha256, signer;
        boolean ready;                       // already downloaded and checked
    }

    private final MainActivity a;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;
    private TextView status, button;
    private Dialog dialog;
    private Release waiting;
    private volatile boolean closed, busy;
    private AtomicBoolean activeDownload;        // the cancel flag of the newest download

    Updater(MainActivity a) {
        this.a = a;
        prefs = a.getSharedPreferences("ota_prefs", MainActivity.MODE_PRIVATE);
    }

    boolean autoCheck() {
        return prefs.getBoolean("ota_opt_in", true);
    }

    void setAutoCheck(boolean on) {
        prefs.edit().putBoolean("ota_opt_in", on).apply();
    }

    /** The status line and button on the About page. */
    void attach(TextView status, TextView button) {
        this.status = status;
        this.button = button;
        button.setOnClickListener(v -> check(false));
        long last = prefs.getLong("last_check", 0);
        status.setText(last == 0 ? "Not checked yet" : "Last checked " + DateUtils.getRelativeTimeSpanString(
                last, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS));
    }

    void close() {
        closed = true;
        if (activeDownload != null) {
            activeDownload.set(true);
        }
        if (dialog != null) {
            dialog.dismiss();
        }
    }

    // ---------------------------------------------------------------- check

    void check(boolean silent) {
        if (busy) {
            return;
        }
        busy = true;
        if (!silent) {
            status.setText("Checking for updates");
            button.setEnabled(false);
        }
        new Thread(() -> {
            Release found = null;
            String error = null;
            try {
                HttpURLConnection c = open(OTA_URL);
                int http = c.getResponseCode();
                if (http == 404) {
                    throw new IOException("No release has been published yet");
                }
                if (http != 200) {
                    throw new IOException("The server answered " + http);
                }
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        sb.append(line);
                    }
                }
                JSONObject o = new JSONObject(sb.toString());
                Release r = new Release();
                r.code = o.optLong("versionCode", 0);
                r.name = o.optString("versionName", "");
                r.notes = o.optString("changelog", "");
                r.url = o.optString("downloadUrl", "");
                r.size = o.optLong("size", 0);
                r.sha256 = o.optString("sha256", "");
                r.signer = o.optString("signer", "");
                r.ready = r.code > a.versionCode() && isGood(apk(), r);
                if (!r.ready) {
                    apk().delete();                  // an old or damaged download
                }
                found = r;
            } catch (java.net.UnknownHostException e) {
                error = "No internet connection";
            } catch (Exception e) {
                error = e.getMessage() == null ? "Could not check for updates" : e.getMessage();
            }
            final Release r = found;
            final String problem = error;
            post(() -> {
                busy = false;
                button.setEnabled(true);
                if (problem != null) {
                    if (!silent) {
                        status.setText(problem);
                    }
                    return;
                }
                prefs.edit().putLong("last_check", System.currentTimeMillis()).apply();
                if (r.code > a.versionCode() && r.url.startsWith("https://")) {
                    status.setText("Version " + r.name + " is available");
                    offer(r);
                } else {
                    status.setText("You have the latest version");
                }
            });
        }).start();
    }

    private void offer(Release r) {
        if (!sameSigner(r)) {
            reinstall(r);
            return;
        }
        LinearLayout box = sheet("Update available");
        String size = r.size > 0 ? ", " + mb(r.size) : "";
        box.addView(a.text("Version " + r.name + size + " (you have " + a.versionName() + ")", 14f, a.textSecondary, false));
        if (!r.notes.isEmpty()) {
            TextView notes = a.text(r.notes, 14f, a.textPrimary, false);
            notes.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
            notes.setBackground(a.glass(a.glassFill, 18));
            box.addView(notes, a.lp(MATCH, WRAP, 0, 14, 0, 0));
        }
        TextView go = a.pill(r.ready ? "Install" : "Download and install", true);
        go.setOnClickListener(v -> {
            dialog.dismiss();
            if (r.ready) {
                install(r);
            } else {
                download(r);
            }
        });
        box.addView(go, a.lp(MATCH, WRAP, 0, 16, 0, 0));
        TextView later = a.pill("Later", false);
        later.setOnClickListener(v -> dialog.dismiss());
        box.addView(later, a.lp(MATCH, WRAP, 0, 8, 0, 0));
        show(box, true);
    }

    /** Android only updates an app when both copies are signed with the same key. */
    private boolean sameSigner(Release r) {
        if (r.signer.isEmpty()) {
            return true;
        }
        try {
            Signature[] have;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                have = a.getPackageManager().getPackageInfo(a.getPackageName(),
                        PackageManager.GET_SIGNING_CERTIFICATES).signingInfo.getApkContentsSigners();
            } else {
                have = a.getPackageManager().getPackageInfo(a.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            }
            for (Signature s : have) {
                if (hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray())).equalsIgnoreCase(r.signer)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return true;                             // unknown: let Android's installer decide
        }
    }

    private void reinstall(Release r) {
        LinearLayout box = sheet("Reinstall needed once");
        box.addView(a.text("Version " + r.name + " is available, but this copy of the app was signed with a different key, "
                + "so Android cannot update it. Download the new version, uninstall this one, then open the downloaded file. "
                + "Later updates will install normally.", 14f, a.textSecondary, false));
        TextView go = a.pill("Download in browser", true);
        go.setOnClickListener(v -> {
            dialog.dismiss();
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.url)));
            } catch (Exception e) {
                Toast.makeText(a, "No browser found", Toast.LENGTH_LONG).show();
            }
        });
        box.addView(go, a.lp(MATCH, WRAP, 0, 16, 0, 0));
        TextView later = a.pill("Later", false);
        later.setOnClickListener(v -> dialog.dismiss());
        box.addView(later, a.lp(MATCH, WRAP, 0, 8, 0, 0));
        show(box, true);
    }

    // ---------------------------------------------------------------- download

    private void download(Release r) {
        final AtomicBoolean cancelled = new AtomicBoolean();
        activeDownload = cancelled;
        deleteParts();                               // left by a cancelled or interrupted download
        LinearLayout box = sheet("Downloading " + r.name);
        TextView line = a.text("Connecting", 14f, a.textSecondary, false);
        box.addView(line);
        ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setIndeterminate(true);
        int tint = a.isDark ? 0xFFA79EFF : a.accent;
        bar.setProgressTintList(ColorStateList.valueOf(tint));
        bar.setIndeterminateTintList(ColorStateList.valueOf(tint));
        box.addView(bar, a.lp(MATCH, a.dp(24), 0, 12, 0, 0));
        TextView percent = a.text(" ", 22f, a.textPrimary, true);
        box.addView(percent, a.lp(MATCH, WRAP, 0, 4, 0, 0));
        TextView cancel = a.pill("Cancel", false);
        cancel.setOnClickListener(v -> {
            cancelled.set(true);
            dialog.dismiss();
            status.setText("Download cancelled");
        });
        box.addView(cancel, a.lp(MATCH, WRAP, 0, 14, 0, 0));
        show(box, false);
        a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        new Thread(() -> {
            File part = new File(a.getCacheDir(), "update-" + System.nanoTime() + ".part");
            String error = null;
            try {
                HttpURLConnection c = open(r.url);
                if (c.getResponseCode() != 200) {
                    throw new IOException("The server answered " + c.getResponseCode());
                }
                long total = c.getContentLength() > 0 ? c.getContentLength() : r.size;
                long done = 0, shown = 0, start = System.currentTimeMillis();
                try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (cancelled.get()) {
                            break;
                        }
                        out.write(buf, 0, n);
                        done += n;
                        long now = System.currentTimeMillis();
                        if (now - shown > 120) {
                            shown = now;
                            final long d = done, speed = done * 1000 / Math.max(1, now - start);
                            post(() -> {
                                line.setText(mb(d) + (total > 0 ? " of " + mb(total) : "") + ", " + mb(speed) + " per second");
                                if (total > 0) {
                                    bar.setIndeterminate(false);
                                    bar.setProgress((int) Math.min(1000, d * 1000 / total));
                                    percent.setText(Math.min(100, d * 100 / total) + "%");
                                }
                            });
                        }
                    }
                }
                if (!cancelled.get()) {
                    post(() -> {
                        line.setText("Checking the download");
                        bar.setIndeterminate(true);
                    });
                    if (total > 0 && done < total) {
                        throw new IOException("The download stopped early");
                    }
                    if (!isGood(part, r)) {
                        throw new IOException("The downloaded file did not pass its check, so it was removed");
                    }
                    File apk = apk();
                    if ((apk.exists() && !apk.delete()) || !part.renameTo(apk)) {
                        throw new IOException("Could not save the update");
                    }
                }
            } catch (java.net.UnknownHostException e) {
                error = "No internet connection";
            } catch (Exception e) {
                error = e.getMessage() == null ? "The download failed" : e.getMessage();
            }
            part.delete();
            final String problem = error;
            post(() -> {
                if (activeDownload == cancelled) {       // a newer download still needs the screen on
                    a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
                if (cancelled.get()) {
                    return;
                }
                dialog.dismiss();
                if (problem == null) {
                    status.setText("Version " + r.name + " is ready to install");
                    install(r);
                } else {
                    failed(r, problem);
                }
            });
        }).start();
    }

    private void failed(Release r, String problem) {
        status.setText(problem);
        LinearLayout box = sheet("Update failed");
        box.addView(a.text(problem, 14f, a.textSecondary, false));
        TextView again = a.pill("Try again", true);
        again.setOnClickListener(v -> {
            dialog.dismiss();
            download(r);
        });
        box.addView(again, a.lp(MATCH, WRAP, 0, 16, 0, 0));
        TextView close = a.pill("Close", false);
        close.setOnClickListener(v -> dialog.dismiss());
        box.addView(close, a.lp(MATCH, WRAP, 0, 8, 0, 0));
        show(box, true);
    }

    /** The file must be this app, at the promised version, and match the published checksum when there is one. */
    private boolean isGood(File f, Release r) {
        if (!f.exists() || f.length() < 50 * 1024) {
            return false;
        }
        PackageInfo p = a.getPackageManager().getPackageArchiveInfo(f.getPath(), 0);
        if (p == null || !a.getPackageName().equals(p.packageName)) {
            return false;
        }
        long code = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? p.getLongVersionCode() : p.versionCode;
        if (code != r.code) {
            return false;
        }
        if (r.sha256.isEmpty()) {
            return true;
        }
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            return hex(md.digest()).equalsIgnoreCase(r.sha256);
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- install

    private void install(Release r) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !a.getPackageManager().canRequestPackageInstalls()) {
            waiting = r;
            LinearLayout box = sheet("Allow installing");
            box.addView(a.text("Android needs your permission once before this app can install its own updates. "
                    + "Turn on \"Allow from this source\", then come back.", 14f, a.textSecondary, false));
            TextView go = a.pill("Open settings", true);
            go.setOnClickListener(v -> {
                dialog.dismiss();
                try {
                    a.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + a.getPackageName())), REQ_INSTALL);
                } catch (Exception e) {
                    Toast.makeText(a, "Could not open that settings page", Toast.LENGTH_LONG).show();
                }
            });
            box.addView(go, a.lp(MATCH, WRAP, 0, 16, 0, 0));
            show(box, true);
            return;
        }
        try {
            Uri uri = Uri.parse("content://" + a.getPackageName() + ".apkprovider/update.apk");
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.setClipData(android.content.ClipData.newRawUri("update.apk", uri));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Exception e) {
            Toast.makeText(a, "Could not open the installer", Toast.LENGTH_LONG).show();
        }
    }

    void onSettingsClosed() {
        Release r = waiting;
        waiting = null;
        if (r == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || a.getPackageManager().canRequestPackageInstalls()) {
            install(r);
        } else {
            status.setText("Permission is needed to install version " + r.name);
        }
    }

    // ---------------------------------------------------------------- helpers

    private File apk() {
        return new File(a.getCacheDir(), "update.apk");
    }

    private void deleteParts() {
        File[] parts = a.getCacheDir().listFiles((dir, name) -> name.startsWith("update") && name.endsWith(".part"));
        for (int i = 0; parts != null && i < parts.length; i++) {
            parts[i].delete();
        }
    }

    private void post(Runnable r) {
        ui.post(() -> {
            if (!closed) {
                r.run();
            }
        });
    }

    private LinearLayout sheet(String title) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(20), a.dp(22), a.dp(20), a.dp(20));
        TextView t = a.text(title, 20f, a.textPrimary, true);
        t.setPadding(0, 0, 0, a.dp(6));
        box.addView(t);
        return box;
    }

    private void show(View box, boolean canClose) {
        dialog = a.glassDialog(box);
        dialog.setCancelable(canClose);
        dialog.show();
    }

    private static String hex(byte[] bytes) {
        StringBuilder s = new StringBuilder();
        for (byte b : bytes) {
            s.append(String.format(Locale.US, "%02x", b));
        }
        return s.toString();
    }

    private static String mb(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    private static HttpURLConnection open(String address) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true);
        return c;
    }
}
