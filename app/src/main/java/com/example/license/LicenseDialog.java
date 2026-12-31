package com.example.license;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * ========================================================================================
 * 📦 ALL-IN-ONE LICENSE DIALOG (1 FOLDER: com.example.license)
 * ========================================================================================
 * 
 * Satu-satunya file yang Anda butuhkan untuk memasang Popup Login Lisensi di aplikasi baru!
 * 100% PURE JAVA & NATIVE ANDROID SDK (Zero Kotlin, Zero AndroidX, Zero Crash).
 * 
 * CARA PAKAI DI SMALI (MainActivity.smali -> onResume / onCreate):
 * ----------------------------------------------------------------------------------------
 *   invoke-static {p0}, Lcom/example/license/LicenseDialog;->show(Landroid/app/Activity;)V
 * ========================================================================================
 */
public class LicenseDialog implements View.OnClickListener, DialogInterface.OnCancelListener, Runnable {

    // Konfigurasi Server & Kontak Admin
    public static final String FIREBASE_URL = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app";
    public static final String TELEGRAM_URL = "https://t.me/sunriseindonesia1";
    public static final String PREF_NAME = "app_license_prefs";

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static AlertDialog sActiveDialog = null;

    private final Activity mActivity;
    private final String mHwid;
    
    // UI Elements
    private EditText mEdtKey;
    private TextView mTxtError;
    private ProgressBar mProgressBar;
    private Button mBtnActivate;
    private Button mBtnCopy;
    private Button mBtnTg;
    private Button mBtnExit;
    private AlertDialog mDialog;

    // State Async Worker
    private int mActionType = 0; // 1: Worker Background, 2: UI Success, 3: UI Error, 4: Build UI
    private String mInputKey = "";
    private String mErrorMsg = "";
    private String mExpiryDate = "";

    public LicenseDialog(Activity activity) {
        this.mActivity = activity;
        this.mHwid = getHWID(activity);
    }

    /**
     * SATU-SATUNYA METODE PEMANGGILAN YANG DIBUTUHKAN:
     * Cek apakah lisensi sudah aktif. Jika belum, tampilkan pop-up dialog.
     */
    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        if (isLicensed(activity)) return;

        LicenseDialog runner = new LicenseDialog(activity);
        runner.mActionType = 4; // Build UI
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runner.run();
        } else {
            MAIN_HANDLER.post(runner);
        }
    }

    public static void showIfNeeded(Activity activity) {
        show(activity);
    }

    /**
     * Memeriksa status lisensi lokal perangkat secara cepat.
     */
    public static boolean isLicensed(Context context) {
        if (context == null) return false;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            boolean licensed = prefs.getBoolean("is_licensed", false);
            if (!licensed) return false;

            String savedHwid = prefs.getString("device_hwid", "");
            String currentHwid = getHWID(context);
            if (!savedHwid.equalsIgnoreCase(currentHwid)) {
                return false;
            }

            String expiry = prefs.getString("expiry_date", "");
            if (expiry != null && !expiry.trim().isEmpty() && !expiry.equalsIgnoreCase("PERMANENT")) {
                if (isDateExpired(expiry)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Mendapatkan HWID Unik Perangkat (16 Karakter SHA-256).
     */
    public static String getHWID(Context context) {
        try {
            String androidId = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (androidId == null || androidId.trim().isEmpty() || "9774d56d682e549c".equals(androidId)) {
                androidId = Build.SERIAL;
            }
            String raw = androidId + "|" + Build.MANUFACTURER + "|" + Build.MODEL + "|" + Build.BOARD;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8 && i < digest.length; i++) {
                sb.append(String.format("%02X", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return "HWID-" + (Build.MODEL != null ? (Build.MODEL.hashCode() & 0xFFFFFF) : "999999");
        }
    }

    /**
     * Mereset data lisensi lokal (untuk pengujian).
     */
    public static void resetLicense(Context context) {
        if (context == null) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit().clear().apply();
        } catch (Exception ignored) {}
    }

    /**
     * Membangun dan menampilkan pop-up dialog di atas layar.
     */
    private void buildAndShow() {
        if (mActivity == null || mActivity.isFinishing()) return;
        if (sActiveDialog != null && sActiveDialog.isShowing()) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(mActivity, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
        builder.setCancelable(false); // Modal non-cancelable

        ScrollView scrollView = new ScrollView(mActivity);
        scrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout root = new LinearLayout(mActivity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Color.parseColor("#0F172A")); // Slate 900

        // Title
        TextView txtTitle = new TextView(mActivity);
        txtTitle.setText("Aktivasi Lisensi Pengguna");
        txtTitle.setTextSize(18f);
        txtTitle.setTextColor(Color.parseColor("#38BDF8")); // Cyan
        txtTitle.setTypeface(Typeface.DEFAULT_BOLD);
        txtTitle.setGravity(Gravity.CENTER);
        txtTitle.setPadding(0, 0, 0, dp(6));
        root.addView(txtTitle);

        // Subtitle
        TextView txtSub = new TextView(mActivity);
        txtSub.setText("Aplikasi ini memerlukan lisensi aktif untuk dapat digunakan.");
        txtSub.setTextSize(12f);
        txtSub.setTextColor(Color.parseColor("#94A3B8"));
        txtSub.setGravity(Gravity.CENTER);
        txtSub.setPadding(0, 0, 0, dp(16));
        root.addView(txtSub);

        // Card HWID
        LinearLayout cardHwid = new LinearLayout(mActivity);
        cardHwid.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bgCard = new GradientDrawable();
        bgCard.setColor(Color.parseColor("#1E293B"));
        bgCard.setCornerRadius(dp(8));
        bgCard.setStroke(dp(1), Color.parseColor("#334155"));
        cardHwid.setBackground(bgCard);
        int pCard = dp(12);
        cardHwid.setPadding(pCard, pCard, pCard, pCard);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.bottomMargin = dp(14);
        cardHwid.setLayoutParams(cardParams);

        TextView lblHwid = new TextView(mActivity);
        lblHwid.setText("HWID PERANGKAT:");
        lblHwid.setTextSize(10f);
        lblHwid.setTextColor(Color.parseColor("#64748B"));
        lblHwid.setTypeface(Typeface.DEFAULT_BOLD);
        cardHwid.addView(lblHwid);

        LinearLayout rowHwid = new LinearLayout(mActivity);
        rowHwid.setOrientation(LinearLayout.HORIZONTAL);
        rowHwid.setGravity(Gravity.CENTER_VERTICAL);
        rowHwid.setPadding(0, dp(4), 0, 0);

        TextView valHwid = new TextView(mActivity);
        valHwid.setText(mHwid);
        valHwid.setTextSize(12f);
        valHwid.setTextColor(Color.parseColor("#F1F5F9"));
        valHwid.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams valParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        valHwid.setLayoutParams(valParams);
        rowHwid.addView(valHwid);

        mBtnCopy = new Button(mActivity);
        mBtnCopy.setText("SALIN");
        mBtnCopy.setTextSize(10f);
        mBtnCopy.setTextColor(Color.WHITE);
        GradientDrawable bgCopy = new GradientDrawable();
        bgCopy.setColor(Color.parseColor("#0284C7"));
        bgCopy.setCornerRadius(dp(4));
        mBtnCopy.setBackground(bgCopy);
        mBtnCopy.setOnClickListener(this);
        rowHwid.addView(mBtnCopy);
        cardHwid.addView(rowHwid);
        root.addView(cardHwid);

        // Input Box Lisensi
        mEdtKey = new EditText(mActivity);
        mEdtKey.setHint("Masukkan Kunci Lisensi (HURUF KAPITAL)");
        mEdtKey.setHintTextColor(Color.parseColor("#64748B"));
        mEdtKey.setTextColor(Color.WHITE);
        mEdtKey.setTextSize(13f);
        mEdtKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        mEdtKey.setFilters(new InputFilter[]{new InputFilter.AllCaps()});
        GradientDrawable bgInput = new GradientDrawable();
        bgInput.setColor(Color.parseColor("#1E293B"));
        bgInput.setCornerRadius(dp(6));
        bgInput.setStroke(dp(1), Color.parseColor("#475569"));
        mEdtKey.setBackground(bgInput);
        int pInput = dp(12);
        mEdtKey.setPadding(pInput, pInput, pInput, pInput);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        inputParams.bottomMargin = dp(10);
        mEdtKey.setLayoutParams(inputParams);
        root.addView(mEdtKey);

        // Pesan Error
        mTxtError = new TextView(mActivity);
        mTxtError.setTextSize(11f);
        mTxtError.setTextColor(Color.parseColor("#F87171"));
        mTxtError.setVisibility(View.GONE);
        mTxtError.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams errParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        errParams.bottomMargin = dp(10);
        mTxtError.setLayoutParams(errParams);
        root.addView(mTxtError);

        // Indikator Loading
        mProgressBar = new ProgressBar(mActivity);
        mProgressBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pbParams = new LinearLayout.LayoutParams(dp(32), dp(32));
        pbParams.gravity = Gravity.CENTER_HORIZONTAL;
        pbParams.bottomMargin = dp(10);
        mProgressBar.setLayoutParams(pbParams);
        root.addView(mProgressBar);

        // Tombol Aktivasi
        mBtnActivate = new Button(mActivity);
        mBtnActivate.setText("AKTIFKAN LISENSI");
        mBtnActivate.setTextSize(13f);
        mBtnActivate.setTextColor(Color.WHITE);
        mBtnActivate.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bgActivate = new GradientDrawable();
        bgActivate.setColor(Color.parseColor("#0D9488")); // Teal
        bgActivate.setCornerRadius(dp(6));
        mBtnActivate.setBackground(bgActivate);
        int pBtn = dp(12);
        mBtnActivate.setPadding(pBtn, pBtn, pBtn, pBtn);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.bottomMargin = dp(10);
        mBtnActivate.setLayoutParams(btnParams);
        mBtnActivate.setOnClickListener(this);
        root.addView(mBtnActivate);

        // Tombol Telegram & Keluar
        LinearLayout rowBottom = new LinearLayout(mActivity);
        rowBottom.setOrientation(LinearLayout.HORIZONTAL);
        rowBottom.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        mBtnTg = new Button(mActivity);
        mBtnTg.setText("Admin (Telegram)");
        mBtnTg.setTextSize(11f);
        mBtnTg.setTextColor(Color.parseColor("#38BDF8"));
        GradientDrawable bgTg = new GradientDrawable();
        bgTg.setColor(Color.TRANSPARENT);
        bgTg.setStroke(dp(1), Color.parseColor("#0284C7"));
        bgTg.setCornerRadius(dp(6));
        mBtnTg.setBackground(bgTg);
        LinearLayout.LayoutParams tgParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        tgParams.rightMargin = dp(6);
        mBtnTg.setLayoutParams(tgParams);
        mBtnTg.setOnClickListener(this);
        rowBottom.addView(mBtnTg);

        mBtnExit = new Button(mActivity);
        mBtnExit.setText("Keluar");
        mBtnExit.setTextSize(11f);
        mBtnExit.setTextColor(Color.parseColor("#EF4444"));
        GradientDrawable bgExit = new GradientDrawable();
        bgExit.setColor(Color.TRANSPARENT);
        bgExit.setStroke(dp(1), Color.parseColor("#EF4444"));
        bgExit.setCornerRadius(dp(6));
        mBtnExit.setBackground(bgExit);
        LinearLayout.LayoutParams exitParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        mBtnExit.setLayoutParams(exitParams);
        mBtnExit.setOnClickListener(this);
        rowBottom.addView(mBtnExit);
        root.addView(rowBottom);

        scrollView.addView(root);
        builder.setView(scrollView);

        mDialog = builder.create();
        mDialog.setOnCancelListener(this);
        sActiveDialog = mDialog;
        mDialog.show();
    }

    @Override
    public void onClick(View v) {
        if (v == mBtnCopy) {
            ClipboardManager clip = (ClipboardManager) mActivity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clip != null) {
                clip.setPrimaryClip(ClipData.newPlainText("HWID", mHwid));
                Toast.makeText(mActivity, "HWID berhasil disalin!", Toast.LENGTH_SHORT).show();
            }
        } else if (v == mBtnTg) {
            try {
                Intent tgIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM_URL));
                mActivity.startActivity(tgIntent);
            } catch (Exception e) {
                Toast.makeText(mActivity, "Telegram: " + TELEGRAM_URL, Toast.LENGTH_LONG).show();
            }
        } else if (v == mBtnExit) {
            if (mDialog != null) {
                mDialog.dismiss();
            }
            mActivity.finish();
        } else if (v == mBtnActivate) {
            String key = mEdtKey.getText() != null ? mEdtKey.getText().toString().trim().toUpperCase(Locale.ROOT) : "";
            if (key.isEmpty()) {
                mTxtError.setText("Silakan masukkan kunci lisensi.");
                mTxtError.setVisibility(View.VISIBLE);
                return;
            }

            mProgressBar.setVisibility(View.VISIBLE);
            mBtnActivate.setEnabled(false);
            mBtnActivate.setAlpha(0.5f);
            mEdtKey.setEnabled(false);
            mTxtError.setVisibility(View.GONE);

            // Eksekusi verifikasi di Thread latar belakang
            LicenseDialog worker = new LicenseDialog(mActivity);
            worker.mEdtKey = this.mEdtKey;
            worker.mTxtError = this.mTxtError;
            worker.mProgressBar = this.mProgressBar;
            worker.mBtnActivate = this.mBtnActivate;
            worker.mDialog = this.mDialog;
            worker.mActionType = 1; // Network execution
            worker.mInputKey = key;
            new Thread(worker).start();
        }
    }

    @Override
    public void onCancel(DialogInterface d) {
        mActivity.finish();
    }

    @Override
    public void run() {
        if (mActionType == 4) {
            buildAndShow();
        } else if (mActionType == 1) {
            doNetworkValidation();
        } else if (mActionType == 2) {
            // Sukses
            if (mProgressBar != null) mProgressBar.setVisibility(View.GONE);
            String info = !mExpiryDate.trim().isEmpty() ? " s/d " + mExpiryDate : "";
            Toast.makeText(mActivity, "Lisensi Berhasil Diaktifkan!" + info, Toast.LENGTH_LONG).show();
            if (sActiveDialog != null && sActiveDialog.isShowing()) {
                sActiveDialog.dismiss();
            }
        } else if (mActionType == 3) {
            // Error
            if (mProgressBar != null) mProgressBar.setVisibility(View.GONE);
            if (mBtnActivate != null) {
                mBtnActivate.setEnabled(true);
                mBtnActivate.setAlpha(1.0f);
            }
            if (mEdtKey != null) mEdtKey.setEnabled(true);
            if (mTxtError != null) {
                mTxtError.setText(mErrorMsg);
                mTxtError.setVisibility(View.VISIBLE);
            }
        }
    }

    private void doNetworkValidation() {
        try {
            String sanitizedKey = mInputKey.trim()
                    .replace(".", "_")
                    .replace("#", "_")
                    .replace("$", "_")
                    .replace("[", "_")
                    .replace("]", "_");

            String cleanBase = FIREBASE_URL.replaceAll("/+$", "");
            String foundPath = "";
            JSONObject foundObj = null;
            String rawValue = null;

            String[] endpoints = new String[]{"keys", "licenses"};
            for (String ep : endpoints) {
                String urlStr = cleanBase + "/" + ep + "/" + sanitizedKey + ".json";
                PairResponse res = httpGet(urlStr);
                if (res.code >= 200 && res.code < 300 && res.body != null && !res.body.equals("null")) {
                    foundPath = ep + "/" + sanitizedKey;
                    rawValue = res.body;
                    if (res.body.trim().startsWith("{")) {
                        foundObj = new JSONObject(res.body);
                    }
                    break;
                }
            }

            if (foundPath.isEmpty()) {
                postError("Lisensi '" + mInputKey + "' tidak ditemukan di server!");
                return;
            }

            String dbHwid = foundObj != null ? foundObj.optString("hwid", "") : "";
            String dbExpiry = "";
            if (foundObj != null) {
                dbExpiry = foundObj.optString("expiry", "");
            } else if (rawValue != null) {
                dbExpiry = rawValue.trim().replace("\"", "");
            }
            boolean isRevoked = foundObj != null && foundObj.optBoolean("revoked", false);

            if (isRevoked) {
                postError("Lisensi ini telah dinonaktifkan oleh admin.");
                return;
            }

            if (!dbHwid.trim().isEmpty() && !dbHwid.equalsIgnoreCase(mHwid)) {
                postError("Lisensi sudah digunakan di perangkat lain!");
                return;
            }

            if (!dbExpiry.trim().isEmpty() && isDateExpired(dbExpiry)) {
                postError("Lisensi sudah kedaluwarsa pada " + dbExpiry + ".");
                return;
            }

            // Kunci HWID di Firebase
            String updateUrl = cleanBase + "/" + foundPath + ".json";
            JSONObject updateObj = new JSONObject();
            updateObj.put("hwid", mHwid);
            if (!dbExpiry.trim().isEmpty()) {
                updateObj.put("expiry", dbExpiry);
            }
            httpPut(updateUrl, updateObj.toString());

            // Simpan ke SharedPreferences lokal
            saveLocal(mActivity, mInputKey, mHwid, dbExpiry);

            // Tampilkan sukses di UI
            LicenseDialog callback = new LicenseDialog(mActivity);
            callback.mProgressBar = this.mProgressBar;
            callback.mDialog = this.mDialog;
            callback.mActionType = 2;
            callback.mExpiryDate = dbExpiry;
            MAIN_HANDLER.post(callback);

        } catch (Exception e) {
            postError("Gagal koneksi: " + (e.getMessage() != null ? e.getMessage() : "Cek koneksi internet"));
        }
    }

    private void postError(String msg) {
        LicenseDialog callback = new LicenseDialog(mActivity);
        callback.mProgressBar = this.mProgressBar;
        callback.mBtnActivate = this.mBtnActivate;
        callback.mEdtKey = this.mEdtKey;
        callback.mTxtError = this.mTxtError;
        callback.mActionType = 3;
        callback.mErrorMsg = msg;
        MAIN_HANDLER.post(callback);
    }

    private static void saveLocal(Context context, String key, String hwid, String expiry) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                    .putBoolean("is_licensed", true)
                    .putString("license_key", key)
                    .putString("device_hwid", hwid)
                    .putString("expiry_date", expiry)
                    .putLong("activation_time", System.currentTimeMillis())
                    .apply();
        } catch (Exception ignored) {}
    }

    private static boolean isDateExpired(String dateStr) {
        String[] formats = new String[]{"yyyy-MM-dd", "dd-MM-yyyy", "yyyy/MM/dd", "dd/MM/yyyy"};
        long now = System.currentTimeMillis();
        for (String fmt : formats) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(fmt, Locale.US);
                Date d = sdf.parse(dateStr);
                if (d != null) {
                    long expMs = d.getTime() + 86400000L - 1000L;
                    return now > expMs;
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    private static PairResponse httpGet(String urlStr) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(12000);
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                return new PairResponse(code, sb.toString());
            }
            return new PairResponse(code, null);
        } catch (Exception e) {
            return new PairResponse(500, null);
        }
    }

    private static boolean httpPut(String urlStr, String jsonBody) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("PUT");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(12000);
            conn.setDoOutput(true);
            OutputStreamWriter writer = new OutputStreamWriter(conn.getOutputStream(), "UTF-8");
            writer.write(jsonBody);
            writer.flush();
            writer.close();
            return conn.getResponseCode() >= 200 && conn.getResponseCode() < 300;
        } catch (Exception e) {
            return false;
        }
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                mActivity.getResources().getDisplayMetrics()
        );
    }

    private static class PairResponse {
        final int code;
        final String body;
        PairResponse(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }
}
