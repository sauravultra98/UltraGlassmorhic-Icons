package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.app.SearchManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

/** Invisible step between the search widget and Google: tries the Google app first, then the browser. */
public class SearchActivity extends Activity {

    private static final String GOOGLE = "com.google.android.googlequicksearchbox";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String mode = String.valueOf(getIntent().getAction());
        boolean opened;
        if (mode.startsWith("app:")) {
            openApp(mode.substring(4));
            finish();
            return;
        }
        if ("voice".equals(mode)) {
            opened = open(new Intent("android.intent.action.VOICE_ASSIST").setPackage(GOOGLE))
                    || open(new Intent(RecognizerIntent.ACTION_WEB_SEARCH));
        } else if ("lens".equals(mode)) {
            opened = open(new Intent(Intent.ACTION_VIEW).setClassName(GOOGLE, "com.google.android.apps.search.lens.LensExportedActivity")
                    .putExtra("LensHomescreenShortcut", true))
                    || open(new Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")).setPackage(GOOGLE))
                    || open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage("com.google.ar.lens"))
                    || open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")));
        } else if ("weather".equals(mode)) {
            // the Google weather page, the same one the Pixel At a Glance opens
            opened = open(new Intent(Intent.ACTION_VIEW, Uri.parse("dynact://velour/weather/ProxyActivity"))
                    .setClassName(GOOGLE, "com.google.android.apps.gsa.velour.DynamicActivityTrampoline"))
                    || open(new Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE).putExtra(SearchManager.QUERY, "weather"))
                    || open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather")));
        } else {
            opened = open(new Intent("android.search.action.GLOBAL_SEARCH").setPackage(GOOGLE))
                    || open(new Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE));
        }
        if (!opened && !open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/")))) {
            Toast.makeText(this, "No app found to search with", Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    /** Opens "package/activity" (or just a package) as its home screen icon does; the Play Store only if it isn't installed. */
    private void openApp(String app) {
        int slash = app.indexOf('/');
        String pkg = slash > 0 ? app.substring(0, slash) : app, cls = slash > 0 ? app.substring(slash + 1) : null;
        boolean ok = cls != null && open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(pkg, cls));
        if (!ok) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            ok = launch != null && open(launch);
        }
        if (!ok) {
            ok = open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg));
        }
        if (ok) {
            return;
        }
        boolean installed;
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            installed = true;
        } catch (Exception e) {
            installed = false;
        }
        if (installed || !open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + pkg)))) {
            Toast.makeText(this, installed ? "Could not open this app" : "This app is not installed", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean open(Intent i) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
