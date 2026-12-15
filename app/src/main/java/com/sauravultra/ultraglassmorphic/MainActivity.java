package com.sauravultra.ultraglassmorphic;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F4F6FA"));
        root.setPadding(24, 48, 24, 24);

        TextView header = new TextView(this);
        header.setText("UltraGlassmorphic Icons");
        header.setTextSize(22f);
        header.setTextColor(Color.parseColor("#111827"));
        header.setPadding(16, 16, 16, 8);
        root.addView(header);

        TextView sub = new TextView(this);
        sub.setText("Apply from your launcher settings (Nova, Lawnchair, Niagara, Smart Launcher).");
        sub.setTextSize(13f);
        sub.setTextColor(Color.parseColor("#6B7280"));
        sub.setPadding(16, 0, 16, 24);
        root.addView(sub);

        String[] iconNames = getResources().getStringArray(R.array.icon_pack);

        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setVerticalSpacing(24);
        grid.setHorizontalSpacing(16);
        grid.setAdapter(new IconAdapter(iconNames));
        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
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
            tv.setText(name.replaceFirst("^ic_", "").replace("_", " "));
            return cell;
        }
    }
}
