package com.nathan.tvhome;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputManager;
import android.media.tv.TvView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Shows one physical input (HDMI, AV, antenna) full screen with Android's standard TvView.
 * Amazon's own input player only accepts requests from Amazon-signed apps, so we play the
 * input ourselves. Back returns to the home screen.
 */
public class InputPlayerActivity extends Activity {

    static final String EXTRA_INPUT_ID = "inputId";
    static final String EXTRA_LABEL = "label";
    static final String EXTRA_PASSTHROUGH = "passthrough";
    private static final String TAG = "TvHomePlayer";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TvView tvView;
    private TextView badge;
    private TextView message;
    private String label;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        float dp = getResources().getDisplayMetrics().density;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        tvView = new TvView(this);
        root.addView(tvView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        message = new TextView(this);
        message.setTextColor(0xFF8B95A5);
        message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        message.setGravity(Gravity.CENTER);
        root.addView(message, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        badge = new TextView(this);
        badge.setTextColor(0xFFE6EAF0);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        int p = Math.round(14 * dp);
        badge.setPadding(p * 2, p, p * 2, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(12 * dp);
        bg.setColor(0xCC151A22);
        badge.setBackground(bg);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        blp.setMargins(Math.round(48 * dp), Math.round(40 * dp), 0, 0);
        root.addView(badge, blp);

        setContentView(root);

        tvView.setCallback(new TvView.TvInputCallback() {
            @Override
            public void onVideoAvailable(String inputId) {
                message.setText("");
            }

            @Override
            public void onVideoUnavailable(String inputId, int reason) {
                Log.i(TAG, "video unavailable on " + inputId + ", reason " + reason);
                message.setText(reason == TvInputManager.VIDEO_UNAVAILABLE_REASON_TUNING
                        || reason == TvInputManager.VIDEO_UNAVAILABLE_REASON_BUFFERING
                        ? "" : "No signal on " + label);
            }

            @Override
            public void onConnectionFailed(String inputId) {
                Log.w(TAG, "connection failed: " + inputId);
                message.setText("Couldn't open " + label);
            }

            @Override
            public void onDisconnected(String inputId) {
                Log.w(TAG, "disconnected: " + inputId);
                message.setText(label + " disconnected");
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        String inputId = getIntent().getStringExtra(EXTRA_INPUT_ID);
        label = getIntent().getStringExtra(EXTRA_LABEL);
        if (label == null) label = "this input";
        badge.setText(label);
        badge.setAlpha(1f);
        badge.setVisibility(View.VISIBLE);
        handler.postDelayed(() -> badge.animate().alpha(0f).setDuration(400)
                .withEndAction(() -> badge.setVisibility(View.GONE)).start(), 3000);
        message.setText("");
        if (inputId == null) {
            finish();
            return;
        }
        boolean passthrough = getIntent().getBooleanExtra(EXTRA_PASSTHROUGH, true);
        Log.i(TAG, "tuning " + inputId + " passthrough=" + passthrough);
        tvView.tune(inputId, passthrough
                ? TvContract.buildChannelUriForPassthroughInput(inputId) : null);
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacksAndMessages(null);
        // Release the input so the next app (or input) gets it cleanly.
        tvView.reset();
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }
}
