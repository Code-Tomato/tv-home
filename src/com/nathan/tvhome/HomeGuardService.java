package com.nathan.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Fire OS always sends the Home button to Amazon's launcher, and Amazon doesn't let you pick
 * another one. This service watches only for Amazon's home activity coming to the front
 * (the package filter in res/xml/home_guard.xml) and immediately opens our home screen instead.
 * Amazon's Settings screen lives in the same package but is a different activity, so it is
 * left alone.
 */
public class HomeGuardService extends AccessibilityService {

    private static final String AMAZON_LAUNCHER = "com.amazon.tv.launcher";
    private static final String AMAZON_HOME_PREFIX = "com.amazon.tv.launcher.ui.HomeActivity";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pkg = event.getPackageName();
        CharSequence cls = event.getClassName();
        if (pkg == null || cls == null) return;
        if (!AMAZON_LAUNCHER.contentEquals(pkg)) return;
        if (!cls.toString().startsWith(AMAZON_HOME_PREFIX)) return;

        startActivity(new Intent(this, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    @Override
    public void onInterrupt() {
    }
}
