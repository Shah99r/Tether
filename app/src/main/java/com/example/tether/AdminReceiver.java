package com.example.tether;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;

public class AdminReceiver extends DeviceAdminReceiver {
    @Override
    public void onEnabled(Context context, Intent intent) {
        Prefs.setSessionUnlocked(context, false);
        try {
            context.getSystemService(android.app.admin.DevicePolicyManager.class)
                    .addUserRestriction(new android.content.ComponentName(context, AdminReceiver.class),
                            UserManager.DISALLOW_SAFE_BOOT);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return context.getString(R.string.admin_disable_warn);
    }
}
