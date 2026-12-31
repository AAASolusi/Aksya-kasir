package com.example.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * UniversalLicenseActivity
 * 100% PURE JAVA & PURE ANDROID SDK (Zero Kotlin dependencies, Zero AndroidX requirements).
 * Berjalan mulus di SEMUA APK tanpa resiko NoClassDefFoundError atau Crash Layar Hitam!
 */
public class UniversalLicenseActivity extends Activity {

    public static final String EXTRA_APP_NAME = "extra_app_name";
    public static final String EXTRA_TARGET_ACTIVITY = "extra_target_activity";
    public static final String EXTRA_TELEGRAM_URL = "extra_telegram_url";
    public static final String EXTRA_FIREBASE_URL = "extra_firebase_url";

    public static final String DEFAULT_FIREBASE_URL = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app";
    public static final String DEFAULT_TELEGRAM_URL = "https://t.me/sunriseindonesia1";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ProgressBar progressBar;
    private Button btnActivate;
    private TextView txtError;
    private EditText edtKey;

    public static void start(Context context) {
        start(context, null);
    }

    public static void start(Context context, Class<?> targetActivityClass) {
        if (context == null) return;
        Intent intent = new Intent(context, UniversalLicenseActivity.class);
        if (targetActivityClass != null) {
            intent.putExtra(EXTRA_TARGET_ACTIVITY, targetActivityClass.getName());
        }
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            requestWindowFeature(Window.FEATURE_NO_TITLE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Window window = getWindow();
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                window.setStatusBarColor(Color.parseColor("#0F172A"));
            }
        } catch (Exception ignored) {}

        final String deviceHwid = getDeviceHWID(this);
        String appName = getIntent().getStringExtra(EXTRA_APP_NAME);
        if (appName == null || appName.trim().isEmpty()) {
            appName = "Aktivasi Lisensi Aplikasi";
        }
        final String telegramUrl = getIntent().getStringExtra(EXTRA_TELEGRAM_URL) != null ?
                getIntent().getStringExtra(EXTRA_TELEGRAM_URL) : DEFAULT_TELEGRAM_URL;
        final String firebaseBaseUrl = getIntent().getStringExtra(EXTRA_FIREBASE_URL) != null ?
                getIntent().getStringExtra(EXTRA_FIREBASE_URL) : DEFAULT_FIREBASE_URL;

        // Root Container
        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor("#0F172A"));
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        ScrollView scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
        ));
        scrollView.setFillViewport(true);

        LinearLayout contentLayout = new LinearLayout(this);
        contentLayout.setOrientation(LinearLayout.VERTICAL);
        contentLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dpToPx(24);
        contentLayout.setPadding(pad, pad * 2, pad, pad * 2);

        // App Title
        TextView txtTitle = new TextView(this);
        txtTitle.setText(appName);
        txtTitle.setTextSize(22f);
        txtTitle.setTextColor(Color.parseColor("#38BDF8"));
        txtTitle.setGravity(Gravity.CENTER);
        txtTitle.setTypeface(Typeface.DEFAULT_BOLD);
        txtTitle.setPadding(0, 0, 0, dpToPx(8));
        contentLayout.addView(txtTitle);

        // Subtitle
        TextView txtSub = new TextView(this);
        txtSub.setText("Masukkan kunci lisensi untuk mengaktifkan perangkat ini.");
        txtSub.setTextSize(13f);
        txtSub.setTextColor(Color.parseColor("#94A3B8"));
        txtSub.setGravity(Gravity.CENTER);
        txtSub.setPadding(0, 0, 0, dpToPx(24));
        contentLayout.addView(txtSub);

        // Card HWID
        LinearLayout cardHwid = new LinearLayout(this);
        cardHwid.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bgCard = new GradientDrawable();
        bgCard.setColor(Color.parseColor("#1E293B"));
        bgCard.setCornerRadius(dpToPx(12));
        bgCard.setStroke(dpToPx(1), Color.parseColor("#334155"));
        cardHwid.setBackground(bgCard);
        int pCard = dpToPx(16);
        cardHwid.setPadding(pCard, pCard, pCard, pCard);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.bottomMargin = dpToPx(20);
        cardHwid.setLayoutParams(cardParams);

        TextView lblHwid = new TextView(this);
        lblHwid.setText("HWID PERANGKAT ANDA:");
        lblHwid.setTextSize(11f);
        lblHwid.setTextColor(Color.parseColor("#64748B"));
        lblHwid.setTypeface(Typeface.DEFAULT_BOLD);
        cardHwid.addView(lblHwid);

        LinearLayout rowHwid = new LinearLayout(this);
        rowHwid.setOrientation(LinearLayout.HORIZONTAL);
        rowHwid.setGravity(Gravity.CENTER_VERTICAL);
        rowHwid.setPadding(0, dpToPx(8), 0, 0);

        TextView valHwid = new TextView(this);
        valHwid.setText(deviceHwid);
        valHwid.setTextSize(13f);
        valHwid.setTextColor(Color.parseColor("#F1F5F9"));
        valHwid.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams valParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        valHwid.setLayoutParams(valParams);
        rowHwid.addView(valHwid);

        Button btnCopy = new Button(this);
        btnCopy.setText("SALIN");
        btnCopy.setTextSize(11f);
        btnCopy.setTextColor(Color.WHITE);
        GradientDrawable bgCopy = new GradientDrawable();
        bgCopy.setColor(Color.parseColor("#0284C7"));
        bgCopy.setCornerRadius(dpToPx(6));
        btnCopy.setBackground(bgCopy);
        btnCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager clip = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clip != null) {
                    clip.setPrimaryClip(ClipData.newPlainText("HWID", deviceHwid));
                    Toast.makeText(UniversalLicenseActivity.this, "HWID berhasil disalin!", Toast.LENGTH_SHORT).show();
                }
            }
        });
        rowHwid.addView(btnCopy);
        cardHwid.addView(rowHwid);
        contentLayout.addView(cardHwid);

        // Input License
        edtKey = new EditText(this);
        edtKey.setHint("Masukkan Kunci Lisensi (HURUF KAPITAL)");
        edtKey.setHintTextColor(Color.parseColor("#64748B"));
        edtKey.setTextColor(Color.WHITE);
        edtKey.setTextSize(14f);
        edtKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        edtKey.setFilters(new InputFilter[]{new InputFilter.AllCaps()});
        GradientDrawable bgInput = new GradientDrawable();
        bgInput.setColor(Color.parseColor("#1E293B"));
        bgInput.setCornerRadius(dpToPx(8));
        bgInput.setStroke(dpToPx(1), Color.parseColor("#475569"));
        edtKey.setBackground(bgInput);
        int pInput = dpToPx(14);
        edtKey.setPadding(pInput, pInput, pInput, pInput);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        inputParams.bottomMargin = dpToPx(12);
        edtKey.setLayoutParams(inputParams);
        contentLayout.addView(edtKey);

        // Error message text
        txtError = new TextView(this);
        txtError.setTextSize(12f);
        txtError.setTextColor(Color.parseColor("#F87171"));
        txtError.setVisibility(View.GONE);
        txtError.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams errParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        errParams.bottomMargin = dpToPx(12);
        txtError.setLayoutParams(errParams);
        contentLayout.addView(txtError);

        // Progress bar
        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        pbParams.gravity = Gravity.CENTER_HORIZONTAL;
        pbParams.bottomMargin = dpToPx(12);
        progressBar.setLayoutParams(pbParams);
        contentLayout.addView(progressBar);

        // Button Activate
        btnActivate = new Button(this);
        btnActivate.setText("AKTIFKAN SEKARANG");
        btnActivate.setTextSize(14f);
        btnActivate.setTextColor(Color.WHITE);
        btnActivate.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bgActivate = new GradientDrawable();
        bgActivate.setColor(Color.parseColor("#0D9488"));
        bgActivate.setCornerRadius(dpToPx(8));
        btnActivate.setBackground(bgActivate);
        int pBtn = dpToPx(14);
        btnActivate.setPadding(pBtn, pBtn, pBtn, pBtn);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnParams.bottomMargin = dpToPx(16);
        btnActivate.setLayoutParams(btnParams);
        btnActivate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String key = edtKey.getText() != null ? edtKey.getText().toString().trim().toUpperCase(java.util.Locale.ROOT) : "";
                if (key.isEmpty()) {
                    showError("Silakan masukkan kunci lisensi terlebih dahulu.");
                    return;
                }
                if (!key.equals(key.toUpperCase(java.util.Locale.ROOT))) {
                    showError("Kunci lisensi wajib menggunakan huruf kapital semua (A-Z)!");
                    return;
                }
                processActivation(key, deviceHwid, firebaseBaseUrl);
            }
        });
        contentLayout.addView(btnActivate);

        // Button Telegram
        Button btnTelegram = new Button(this);
        btnTelegram.setText("Hubungi Admin Lisensi (Telegram)");
        btnTelegram.setTextSize(12f);
        btnTelegram.setTextColor(Color.parseColor("#38BDF8"));
        GradientDrawable bgTg = new GradientDrawable();
        bgTg.setColor(Color.TRANSPARENT);
        bgTg.setStroke(dpToPx(1), Color.parseColor("#0284C7"));
        bgTg.setCornerRadius(dpToPx(8));
        btnTelegram.setBackground(bgTg);
        btnTelegram.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent tgIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(telegramUrl));
                    startActivity(tgIntent);
                } catch (Exception e) {
                    Toast.makeText(UniversalLicenseActivity.this, "Telegram: " + telegramUrl, Toast.LENGTH_LONG).show();
                }
            }
        });
        contentLayout.addView(btnTelegram);

        scrollView.addView(contentLayout);
        rootLayout.addView(scrollView);
        setContentView(rootLayout);
    }

    private void setLoading(final boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnActivate.setEnabled(!isLoading);
        btnActivate.setAlpha(isLoading ? 0.5f : 1.0f);
        edtKey.setEnabled(!isLoading);
    }

    private void showError(final String msg) {
        txtError.setText(msg);
        txtError.setVisibility(View.VISIBLE);
    }

    private void processActivation(final String key, final String hwid, final String firebaseBaseUrl) {
        setLoading(true);
        txtError.setVisibility(View.GONE);

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String sanitizedKey = key.trim()
                            .replace(".", "_")
                            .replace("#", "_")
                            .replace("$", "_")
                            .replace("[", "_")
                            .replace("]", "_");

                    String cleanBase = firebaseBaseUrl.replaceAll("/+$", "");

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
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                setLoading(false);
                                showError("Lisensi '" + key + "' tidak ditemukan di database!");
                            }
                        });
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
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                setLoading(false);
                                showError("Lisensi ini telah dinonaktifkan / dicabut oleh admin.");
                            }
                        });
                        return;
                    }

                    if (!dbHwid.trim().isEmpty() && !dbHwid.equalsIgnoreCase(hwid)) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                setLoading(false);
                                showError("Lisensi sudah digunakan di perangkat lain!");
                            }
                        });
                        return;
                    }

                    if (!dbExpiry.trim().isEmpty() && isDateExpired(dbExpiry)) {
                        final String finalExp = dbExpiry;
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                setLoading(false);
                                showError("Lisensi sudah kedaluwarsa pada " + finalExp + ".");
                            }
                        });
                        return;
                    }

                    // Update HWID di Firebase
                    String updateUrl = cleanBase + "/" + foundPath + ".json";
                    JSONObject updateObj = new JSONObject();
                    updateObj.put("hwid", hwid);
                    if (!dbExpiry.trim().isEmpty()) {
                        updateObj.put("expiry", dbExpiry);
                    }
                    httpPut(updateUrl, updateObj.toString());

                    // Simpan ke SharedPreferences
                    saveLicenseLocal(UniversalLicenseActivity.this, key, hwid, dbExpiry);

                    final String finalExpiry = dbExpiry;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            setLoading(false);
                            String info = !finalExpiry.trim().isEmpty() ? " s/d " + finalExpiry : "";
                            Toast.makeText(UniversalLicenseActivity.this, "Lisensi Berhasil Diaktifkan!" + info, Toast.LENGTH_LONG).show();

                            setResult(RESULT_OK);

                            String targetClass = getIntent().getStringExtra(EXTRA_TARGET_ACTIVITY);
                            if (targetClass != null && !targetClass.trim().isEmpty()) {
                                try {
                                    Class<?> clazz = Class.forName(targetClass);
                                    Intent nextIntent = new Intent(UniversalLicenseActivity.this, clazz);
                                    startActivity(nextIntent);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                            finish();
                        }
                    });

                } catch (final Exception e) {
                    e.printStackTrace();
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            setLoading(false);
                            showError("Gagal menghubungkan ke server: " + (e.getMessage() != null ? e.getMessage() : "Periksa koneksi internet"));
                        }
                    });
                }
            }
        });
    }

    private static void saveLicenseLocal(Context context, String key, String hwid, String expiry) {
        try {
            SharedPreferences prefs = context.getSharedPreferences("app_license_prefs", Context.MODE_PRIVATE);
            prefs.edit()
                    .putBoolean("is_licensed", true)
                    .putString("license_key", key)
                    .putString("device_hwid", hwid)
                    .putString("expiry_date", expiry)
                    .putLong("activation_time", System.currentTimeMillis())
                    .apply();
        } catch (Exception ignored) {}
    }

    public static boolean isLicenseValid(Context context) {
        if (context == null) return false;
        try {
            SharedPreferences prefs = context.getSharedPreferences("app_license_prefs", Context.MODE_PRIVATE);
            boolean isLicensed = prefs.getBoolean("is_licensed", false);
            if (!isLicensed) return false;

            String savedHwid = prefs.getString("device_hwid", "");
            String currentHwid = getDeviceHWID(context);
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

    public static String getDeviceHWID(Context context) {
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
            return "HWID-" + (Build.MODEL.hashCode() & 0xFFFFFF);
        }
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
            conn.setInstanceFollowRedirects(true);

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

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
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
