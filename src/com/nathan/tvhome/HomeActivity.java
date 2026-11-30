package com.nathan.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An ad-free home screen: a clock, the TV's physical inputs, AirPlay and Settings. */
public class HomeActivity extends Activity {

    private static final int BG_TOP = 0xFF0F131A;
    private static final int BG_BOTTOM = 0xFF1B2230;
    private static final int TILE = 0xFF1F2633;
    private static final int TILE_FOCUSED = 0xFF2A3445;
    private static final int ACCENT = 0xFF6EA8FE;
    private static final int TEXT = 0xFFE6EAF0;
    private static final int MUTED = 0xFF8B95A5;

    private static final String AIRPLAY_PKG = "com.apple.airplay.amazon.airplay";

    private float dp;
    private LinearLayout inputRow;
    private String lastFocusedKey;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        dp = getResources().getDisplayMetrics().density;
        setContentView(buildUi());
    }

    @Override
    protected void onResume() {
        super.onResume();
        GuardEnabler.ensure(this);
        // Inputs are re-read every time, so renamed or newly detected inputs show up.
        populateInputs();
        restoreFocus();
    }

    @Override
    public void onBackPressed() {
        // This is the home screen: Back has nowhere to go.
    }

    // ---------------------------------------------------------------- layout

    private View buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[] {BG_TOP, BG_BOTTOM}));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(px(56), px(40), px(56), px(32));
        content.setClipChildren(false);
        content.setClipToPadding(false);
        root.setClipChildren(false);
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content.addView(buildHeader());

        content.addView(sectionLabel("Inputs"));
        inputRow = row();
        content.addView(inputRow);

        content.addView(sectionLabel("System"));
        LinearLayout systemRow = row();
        systemRow.addView(tile("airplay", "AirPlay", "Settings", R.drawable.ic_airplay, this::openAirPlay));
        View settingsTile = tile("settings", "Settings", null, R.drawable.ic_settings, this::openSettings);
        // Escape hatch: hold Select on Settings to switch ADB on and open Developer Options.
        // Fire OS switches ADB off at every restart, and without it nobody can fix this app.
        settingsTile.setOnLongClickListener(v -> {
            enableAdb();
            return true;
        });
        systemRow.addView(settingsTile);
        content.addView(systemRow);

        return root;
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.BOTTOM);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);

        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm");
        time.setFormat24Hour("HH:mm");
        time.setTextColor(TEXT);
        time.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 64);
        time.setIncludeFontPadding(false);
        left.addView(time);

        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEEE, MMMM d");
        date.setFormat24Hour("EEEE, MMMM d");
        date.setTextColor(MUTED);
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        left.addView(date);

        header.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String name = Settings.Global.getString(getContentResolver(), "device_name");
        TextView status = new TextView(this);
        status.setText("AirPlay ready  ·  " + (TextUtils.isEmpty(name) ? "this TV" : name));
        status.setTextColor(MUTED);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        status.setPadding(0, 0, 0, px(6));
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(ACCENT);
        dot.setSize(px(8), px(8));
        status.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
        status.setCompoundDrawablePadding(px(10));
        status.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(status);

        return header;
    }

    private TextView sectionLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text.toUpperCase());
        label.setTextColor(0xFF7D8796);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        label.setLetterSpacing(0.12f);
        label.setPadding(0, px(36), 0, px(14));
        return label;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        return row;
    }

    private View tile(String key, String title, String subtitle, int icon, Runnable action) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setFocusable(true);
        t.setClickable(true);
        t.setTag(key);

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(px(16));
        bg.setColor(TILE);
        t.setBackground(bg);

        ImageView iv = new ImageView(this);
        iv.setImageResource(icon);
        iv.setColorFilter(TEXT);
        t.addView(iv, new LinearLayout.LayoutParams(px(36), px(36)));

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setPadding(px(8), px(10), px(8), 0);
        tv.setGravity(Gravity.CENTER);
        t.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (subtitle != null) {
            TextView sub = new TextView(this);
            sub.setText(subtitle);
            sub.setTextColor(MUTED);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setSingleLine(true);
            sub.setGravity(Gravity.CENTER);
            t.addView(sub, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        t.setOnFocusChangeListener((v, focused) -> {
            bg.setColor(focused ? TILE_FOCUSED : TILE);
            bg.setStroke(focused ? px(3) : 0, ACCENT);
            v.animate().scaleX(focused ? 1.08f : 1f).scaleY(focused ? 1.08f : 1f)
                    .setDuration(120).start();
            if (focused) lastFocusedKey = key;
        });
        t.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(148), px(104));
        lp.setMarginEnd(px(20));
        t.setLayoutParams(lp);
        return t;
    }

    private void restoreFocus() {
        View target = lastFocusedKey == null ? null
                : getWindow().getDecorView().findViewWithTag(lastFocusedKey);
        if (target == null && inputRow.getChildCount() > 0) target = inputRow.getChildAt(0);
        if (target != null) target.requestFocus();
    }

    // ---------------------------------------------------------------- inputs

    /**
     * Physical inputs only: HDMI and composite/component. The antenna tuner is left out:
     * Amazon keeps the channel list in protected storage, so we couldn't change channels.
     */
    private void populateInputs() {
        inputRow.removeAllViews();
        TvInputManager tim = getSystemService(TvInputManager.class);
        List<TvInputInfo> inputs = new ArrayList<>();
        if (tim != null) {
            for (TvInputInfo info : tim.getTvInputList()) {
                // Hardware-backed inputs have ids ending in /HW<n>; Amazon's virtual
                // inputs (streaming channels, set-top-box control) don't.
                if (info.getId().contains("/HW") && rank(info) < 9) inputs.add(info);
            }
        }
        Collections.sort(inputs, (a, b) -> {
            int r = Integer.compare(rank(a), rank(b));
            return r != 0 ? r : label(a).compareToIgnoreCase(label(b));
        });
        for (TvInputInfo info : inputs) {
            CharSequence custom = info.loadCustomLabel(this);
            String std = label(info);
            boolean renamed = custom != null && !TextUtils.isEmpty(custom)
                    && !custom.toString().equals(std);
            inputRow.addView(tile("input:" + info.getId(),
                    renamed ? custom.toString() : std,
                    renamed ? std : null,
                    icon(info), () -> openInput(info)));
        }
        if (inputs.isEmpty()) {
            TextView none = new TextView(this);
            none.setText("No inputs found");
            none.setTextColor(MUTED);
            inputRow.addView(none);
        }
    }

    private static int rank(TvInputInfo info) {
        switch (info.getType()) {
            case TvInputInfo.TYPE_HDMI: return 0;
            case TvInputInfo.TYPE_COMPOSITE:
            case TvInputInfo.TYPE_COMPONENT:
            case TvInputInfo.TYPE_SVIDEO: return 1;
            default: return 9;
        }
    }

    private String label(TvInputInfo info) {
        if (info.getType() == TvInputInfo.TYPE_COMPOSITE) return "AV";
        CharSequence l = info.loadLabel(this);
        return l == null ? info.getId() : l.toString();
    }

    private static int icon(TvInputInfo info) {
        switch (info.getType()) {
            case TvInputInfo.TYPE_HDMI: return R.drawable.ic_hdmi;
            default: return R.drawable.ic_av;
        }
    }

    private void openInput(TvInputInfo info) {
        // Amazon's input player only accepts requests from Amazon-signed apps, so inputs
        // play in our own full-screen TvView instead.
        startActivity(new Intent(this, InputPlayerActivity.class)
                .putExtra(InputPlayerActivity.EXTRA_INPUT_ID, info.getId())
                .putExtra(InputPlayerActivity.EXTRA_LABEL, label(info))
                .putExtra(InputPlayerActivity.EXTRA_PASSTHROUGH, info.isPassthroughInput()));
    }

    // ---------------------------------------------------------------- system

    private void openAirPlay() {
        Intent i = new Intent(Intent.ACTION_MAIN)
                .setComponent(new ComponentName(AIRPLAY_PKG, AIRPLAY_PKG + ".MainActivity"));
        if (!tryStart(i)) {
            Toast.makeText(this, "AirPlay is built in: use Screen Mirroring on your iPhone or Mac.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openSettings() {
        // Settings.ACTION_SETTINGS goes through Amazon's home screen first, which the Home
        // redirect would bounce. Amazon's main Settings screen can be opened directly.
        Intent direct = new Intent().setComponent(new ComponentName(
                "com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity"));
        if (tryStart(direct)) return;
        HomeGuardService.pauseRedirect(10_000);
        if (!tryStart(new Intent(Settings.ACTION_SETTINGS))) {
            Toast.makeText(this, "Couldn't open Settings", Toast.LENGTH_SHORT).show();
        }
    }

    private void enableAdb() {
        try {
            Settings.Global.putInt(getContentResolver(), Settings.Global.ADB_ENABLED, 1);
            Toast.makeText(this, "ADB Debugging is on", Toast.LENGTH_LONG).show();
        } catch (SecurityException e) {
            Toast.makeText(this, "Turn on ADB Debugging in Developer Options",
                    Toast.LENGTH_LONG).show();
        }
        HomeGuardService.pauseRedirect(10_000);
        tryStart(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
    }

    private boolean tryStart(Intent i) {
        try {
            startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private int px(int dps) {
        return Math.round(dps * dp);
    }
}
