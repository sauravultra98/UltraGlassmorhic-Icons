package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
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
            String app = mode.substring(4);
            if (!open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app))
                    && !open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + app)))) {
                Toast.makeText(this, "This app is not installed", Toast.LENGTH_SHORT).show();
            }
            finish();
            return;
        }
        if ("voice".equals(mode)) {
            opened = open(new Intent("android.intent.action.VOICE_ASSIST").setPackage(GOOGLE))
                    || open(new Intent(RecognizerIntent.ACTION_WEB_SEARCH));
        } else if ("lens".equals(mode)) {
            opened = open(new Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")))
                    || open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")));
        } else {
            opened = open(new Intent("android.search.action.GLOBAL_SEARCH").setPackage(GOOGLE))
                    || open(new Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE));
        }
        if (!opened && !open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/")))) {
            Toast.makeText(this, "No app found to search with", Toast.LENGTH_SHORT).show();
        }
        finish();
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
