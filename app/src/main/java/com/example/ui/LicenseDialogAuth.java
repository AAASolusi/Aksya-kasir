package com.example.ui;

import android.app.Activity;
import com.example.license.LicenseDialog;

/**
 * LicenseDialogAuth (Compatibility Bridge)
 * Mengalihkan panggilan ke modul utama com.example.license.LicenseDialog.
 */
public class LicenseDialogAuth {

    public static void showIfNeeded(Activity activity) {
        LicenseDialog.show(activity);
    }

    public static void showDialog(Activity activity) {
        LicenseDialog.show(activity);
    }
}
