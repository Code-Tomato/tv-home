package com.nathan.tvhome;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

/**
 * Fire OS clears sideloaded accessibility services at boot, which would switch off the Home
 * button redirect. With WRITE_SECURE_SETTINGS (granted once over ADB:
 * `pm grant com.nathan.tvhome android.permission.WRITE_SECURE_SETTINGS`) we turn it back on.
 */
final class GuardEnabler {
    private GuardEnabler() {}

    static void ensure(Context ctx) {
        if (ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                != PackageManager.PERMISSION_GRANTED) {
            Log.w("TvHome", "WRITE_SECURE_SETTINGS not granted; can't re-enable Home redirect");
            return;
        }
        String me = new ComponentName(ctx, HomeGuardService.class).flattenToString();
        String current = Settings.Secure.getString(ctx.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean present = false;
        if (!TextUtils.isEmpty(current)) {
            for (String s : current.split(":")) if (s.equalsIgnoreCase(me)) present = true;
        }
        if (!present) {
            String updated = TextUtils.isEmpty(current) || "null".equals(current)
                    ? me : current + ":" + me;
            Settings.Secure.putString(ctx.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updated);
            Log.i("TvHome", "re-enabled Home redirect");
        }
        Settings.Secure.putInt(ctx.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
    }
}
