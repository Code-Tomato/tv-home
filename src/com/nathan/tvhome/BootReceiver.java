package com.nathan.tvhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Turns the Home redirect back on after every boot and every app update. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        GuardEnabler.ensure(context);
    }
}
