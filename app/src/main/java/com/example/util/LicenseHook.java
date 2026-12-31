package com.example.util;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import com.aaasolusi.gate.AaaSolusiGate;

/**
 * LicenseHook
 * 100% PURE JAVA (Zero Kotlin dependencies).
 * Delegates license gate handling directly to {@link AaaSolusiGate}.
 */
public class LicenseHook {

    /**
     * Toggle client-side legacy Compose login route (keep in sync with LicenseManager.ENABLE_LOGIN_INTERFACE).
     * Active login/licensing is now handled exclusively by {@link AaaSolusiGate}.
     */
    public static final boolean ENABLE_LOGIN_INTERFACE = false;

    private static final String AKSYA_PREF = "aksya_license_prefs";
    private static final String KEY_IS_LICENSED = "is_licensed";
    private static final String KEY_LICENSE_KEY = "license_key";

    public static boolean checkLicense(Activity activity) {
        if (activity == null) return false;
        if (!ENABLE_LOGIN_INTERFACE) return true;
        try {
            boolean valid = isLicensed(activity);
            if (!valid) {
                AaaSolusiGate.init(activity);
                return false;
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    public static boolean isLicensed(Context context) {
        if (context == null) return false;
        try {
            SharedPreferences prefs = context.getSharedPreferences(AKSYA_PREF, Context.MODE_PRIVATE);
            String savedKey = prefs.getString(KEY_LICENSE_KEY, "");
            return prefs.getBoolean(KEY_IS_LICENSED, false) && savedKey != null && !savedKey.trim().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public static void requireLicense(Activity activity) {
        checkLicense(activity);
    }
}
