package com.example.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import com.example.ui.UniversalLicenseActivity;

/**
 * LicenseHook
 * 100% PURE JAVA (Zero Kotlin dependencies).
 * Aman dipanggil dari Smali di APK mana pun tanpa resiko NoClassDefFoundError atau Layar Blank Hitam!
 */
public class LicenseHook {

    /**
     * Toggle client-side login interface visibility (keep in sync with LicenseManager.ENABLE_LOGIN_INTERFACE).
     * Pure Java so Smali callers stay safe with zero Kotlin dependencies.
     */
    public static final boolean ENABLE_LOGIN_INTERFACE = false;

    /**
     * Memeriksa lisensi perangkat.
     * Jika lisensi belum aktif / expired:
     * - Langsung mengarahkan ke UniversalLicenseActivity.
     * - Menghentikan activity pemanggil (finish()).
     * - Mengembalikan false.
     *
     * Jika lisensi aktif:
     * - Mengembalikan true.
     */
    public static boolean checkLicense(Activity activity) {
        if (activity == null) return false;
        if (!ENABLE_LOGIN_INTERFACE) return true;
        try {
            boolean valid = UniversalLicenseActivity.isLicenseValid(activity);
            if (!valid) {
                Intent intent = new Intent(activity, UniversalLicenseActivity.class);
                intent.putExtra(UniversalLicenseActivity.EXTRA_TARGET_ACTIVITY, activity.getClass().getName());
                activity.startActivity(intent);
                activity.finish();
                return false;
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return true;
        }
    }

    public static boolean isLicensed(Context context) {
        return UniversalLicenseActivity.isLicenseValid(context);
    }

    public static void requireLicense(Activity activity) {
        checkLicense(activity);
    }
}
