package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("UltraGlassmorphic Icons\n\nApply this icon pack from your launcher settings (Nova, Lawnchair, Niagara, Smart Launcher, Hyperion, etc.).");
        tv.setPadding(64, 128, 64, 64);
        tv.setTextSize(16f);
        setContentView(tv);
    }
}
