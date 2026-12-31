package com.aaasolusi.gate;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.CycleInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

/**
 * AaaSolusiGate — Pure Java (zero Kotlin/third-party dependencies) login & license gate.
 * Entry point (compatible with Smali):
 *   invoke-static {p0}, Lcom/aaasolusi/gate/AaaSolusiGate;->init(Landroid/app/Activity;)V
 *
 * Preserves compatibility with the existing Aksya Kasir Pro Firebase RTDB database:
 *   - Reads /config.json, /app_update.json, /email_users/{id}.json
 *   - Checks /keys/{key}.json first, then /licenses/{key}.json (plus case-insensitive lookup)
 *   - Supports both expiryDate/expiryTimestamp and legacy expiry/expiresAt fields
 *   - Syncs verified license state into aksya_license_prefs so the app UI stays in sync
 */
public class AaaSolusiGate implements Runnable, View.OnClickListener,
        Application.ActivityLifecycleCallbacks, DialogInterface.OnClickListener {

    private static final String BASE_URL =
            "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app";
    private static final String PREF = "aaasolusi_gate_pref";
    private static final String KEY_SAVED = "saved_license_key";
    private static final String KEY_EMAIL_SAVED = "saved_email_user";
    private static final String KEY_EMAIL_HASH = "saved_email_hash";

    // Existing app license SharedPreferences kept in sync for seamless integration
    private static final String AKSYA_PREF = "aksya_license_prefs";
    private static final String AKSYA_KEY_DISPLAY = "license_key";
    private static final String AKSYA_KEY_SYNC = "license_sync_key";
    private static final String AKSYA_KEY_EXPIRY = "license_expiry";
    private static final String AKSYA_KEY_LICENSED = "is_licensed";
    private static final String AKSYA_KEY_HWID = "saved_hwid";
    private static final String AKSYA_KEY_WAS_EXPIRED = "was_expired";
    private static final String AKSYA_KEY_EXPIRED_DATE = "expired_date";

    private static final String ERR_NETWORK = "__NETWORK_ERROR__";
    private static final String NET_ERR_FLAG = "__aaa_net_err__";
    private static final long CHECK_INTERVAL_MS = 30_000L;
    private static final long MIN_RESUME_CHECK_MS = 15_000L;

    // Modes for Runnable dispatch
    private static final int MODE_CHECK = 0;
    private static final int MODE_SHOW_LOGIN = 1;
    private static final int MODE_VALIDATE_KEY = 2;
    private static final int MODE_KEY_RESULT = 3;
    private static final int MODE_DISMISS = 4;
    private static final int MODE_WATCHDOG = 5;
    private static final int MODE_LOAD_LOGO = 6;
    private static final int MODE_SET_LOGO = 7;
    private static final int MODE_SHOW_UPDATE = 8;
    private static final int MODE_SHOW_LOADING = 9;
    private static final int MODE_EMAIL_SUBMIT = 10;
    private static final int MODE_EMAIL_RESULT = 11;

    // Button actions
    private static final int ACTION_LOGIN_SUBMIT = 1;
    private static final int ACTION_COPY_HWID = 2;
    private static final int ACTION_BUY_KEY = 3;
    private static final int ACTION_CHECK_UPDATE = 4;
    private static final int ACTION_DOWNLOAD_UPDATE = 5;
    private static final int ACTION_UPDATE_LATER = 6;
    private static final int ACTION_TAB_LOGIN = 7;
    private static final int ACTION_TAB_REGISTER = 8;

    private static WeakReference<Activity> actRef;
    private static Dialog activeDialog;
    private static Handler mainHandler;
    private static AaaSolusiGate watchRunnable;
    private static AaaSolusiGate lifecycleInstance;
    private static boolean lifecycleBound;
    private static boolean isLocked;
    private static boolean lastMaint;
    private static volatile int uiGeneration;
    private static volatile boolean loadingPending;
    private static long lastCheckMs;
    private static JSONObject lastCfg;
    private static JSONObject lastUpd;
    private static String lastMsg;

    private static boolean isEmailMode;
    private static boolean isRegAction;
    private static int authTab;
    private static int emailAccent;
    private static int emailBorder;
    private static int emailBoxBg;
    private static int emailBoxR;
    private static int emailChipR;
    private static int emailMuted;
    private static String emailBtnLabel;
    private static String pendingEmail;
    private static String pendingPass;
    private static String pendingHash;

    private static LinearLayout mainCardView;
    private static TextView mainStatusTv;
    private static ProgressBar mainLoadBar;
    private static Button mainLoginBtn;
    private static Button tabMasukBtn;
    private static Button tabDaftarBtn;
    private static EditText emailInput;
    private static EditText passInput;
    private static EditText passConfirmInput;

    // Instance fields
    private int mode;
    private int btnAction;
    private Activity activity;
    private JSONObject cfg;
    private JSONObject upd;
    private String msg;
    private String keyStr;
    private String hwidStr;
    private String btnText;
    private String adminUrl;
    private String updUrl;
    private String logoUrl;
    private String resolvedCloudKey;
    private String resolvedExpiry;
    private boolean isMaint;
    private boolean isGlass;
    private boolean skipUpd;
    private boolean updForce;
    private int pBorder;
    private int pMuted;
    private LinearLayout cardView;
    private TextView statusTv;
    private EditText keyInput;
    private Button loginBtn;
    private Button updBtn;
    private ProgressBar loadBar;
    private ImageView logoImg;
    private Bitmap logoBmp;

    private static final class Palette {
        int bgBottom;
        int bgTop;
        int cardBg;
        int boxBg;
        int border;
        int accent;
        int gradStart;
        int gradEnd;
        int textColor;
        int muted;
    }

    private static final class KeyLookupResult {
        final String url;
        final String cloudKey;
        final JSONObject data;
        final boolean networkError;

        KeyLookupResult(String url, String cloudKey, JSONObject data, boolean networkError) {
            this.url = url;
            this.cloudKey = cloudKey;
            this.data = data;
            this.networkError = networkError;
        }
    }

    public AaaSolusiGate() {
    }

    // ---------------------------------------------------------
    // Public API (matches original Smali signatures)
    // ---------------------------------------------------------

    public static void init(Activity activity) {
        boolean showLoading = !lifecycleBound;
        initInternal(activity, false, showLoading);
    }

    public static void clearSavedKey(Context context) {
        if (context == null) return;
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_SAVED)
                .apply();
    }

    public static void clearSavedSession(Context context) {
        if (context == null) return;
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_SAVED)
                .remove(KEY_EMAIL_SAVED)
                .remove(KEY_EMAIL_HASH)
                .apply();
        context.getSharedPreferences(AKSYA_PREF, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
    }

    public static void stopWatchdog() {
        if (mainHandler != null && watchRunnable != null) {
            mainHandler.removeCallbacks(watchRunnable);
        }
        watchRunnable = null;
    }

    public static String getConfigUrl() {
        return BASE_URL + "/config.json";
    }

    public static String getUpdateUrl() {
        return BASE_URL + "/app_update.json";
    }

    public static String getLicenseUrl(String key) {
        try {
            return BASE_URL + "/keys/" + URLEncoder.encode(key, "UTF-8") + ".json";
        } catch (Exception e) {
            return BASE_URL + "/keys/" + key + ".json";
        }
    }

    public static boolean isExpired(long timestamp) {
        if (timestamp <= 0L) return false;
        return System.currentTimeMillis() > timestamp;
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xff);
                if (hex.length() == 1) sb.append('0');
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String emailToId(String email) {
        String norm = email.trim().toLowerCase(Locale.US);
        String hash = sha256Hex(norm);
        return hash.length() >= 24 ? hash.substring(0, 24) : hash;
    }

    static boolean isValidGmail(String email) {
        if (email == null) return false;
        String norm = email.trim().toLowerCase(Locale.US);
        return !norm.contains(" ") && norm.endsWith("@gmail.com") && norm.length() > 10;
    }

    static boolean isDateExpired(String expiryDate, long expiryTimestamp) {
        if ("LIFETIME".equalsIgnoreCase(expiryDate)) return false;
        if (expiryDate != null) {
            String trimmed = expiryDate.trim();
            if (trimmed.matches("\\d{2}/\\d{2}/\\d{4}")) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US);
                    Date parsed = sdf.parse(trimmed + " 23:59:59");
                    if (parsed != null) return isExpired(parsed.getTime());
                } catch (Exception ignored) {
                }
            } else if (trimmed.matches("\\d{2}-\\d{2}-\\d{4}")) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US);
                    Date parsed = sdf.parse(trimmed + " 23:59:59");
                    if (parsed != null) return isExpired(parsed.getTime());
                } catch (Exception ignored) {
                }
            } else if (trimmed.matches("\\d{4}-\\d{2}-\\d{2}")) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
                    Date parsed = sdf.parse(trimmed + " 23:59:59");
                    if (parsed != null) return isExpired(parsed.getTime());
                } catch (Exception ignored) {
                }
            }
        }
        return isExpired(expiryTimestamp);
    }

    // ---------------------------------------------------------
    // Internal lifecycle & scheduling
    // ---------------------------------------------------------

    private static void initInternal(Activity activity, boolean skipUpd) {
        initInternal(activity, skipUpd, false);
    }

    private static void ensureMainHandler() {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
    }

    /**
     * Defers fullscreen Dialog creation/show until the host Activity window has a valid token
     * and completed its initial layout pass, preventing SurfaceSyncGroup timeouts on cold launch.
     */
    private static void runWhenWindowReady(final Activity target, final Runnable action) {
        runWhenWindowReady(target, action, 0);
    }

    private static void runWhenWindowReady(final Activity target, final Runnable action, final int attempt) {
        if (isDead(target)) return;
        ensureMainHandler();
        final Window window = target.getWindow();
        final View decor = window == null ? null : window.getDecorView();
        boolean attached = decor != null
                && decor.getWindowToken() != null
                && decor.getWidth() > 0
                && decor.getHeight() > 0
                && decor.isShown();
        if (attached) {
            decor.post(() -> {
                if (!isDead(target)) {
                    action.run();
                }
            });
            return;
        }
        if (attempt >= 20) {
            // Final best-effort run after ~1.6s max
            mainHandler.post(() -> {
                if (!isDead(target)) {
                    action.run();
                }
            });
            return;
        }
        mainHandler.postDelayed(() -> runWhenWindowReady(target, action, attempt + 1), 80L);
    }

    private static boolean showDialogSafely(Dialog dialog, Activity target) {
        if (dialog == null || isDead(target)) return false;
        Window w = target.getWindow();
        if (w == null || w.getDecorView().getWindowToken() == null) return false;
        try {
            dialog.show();
            return true;
        } catch (Exception ignored) {
            if (activeDialog == dialog) {
                activeDialog = null;
            }
            return false;
        }
    }

    private static void initInternal(Activity activity, boolean skipUpd, boolean showLoading) {
        if (activity == null) return;
        bindLifecycle(activity);
        actRef = new WeakReference<>(activity);
        lastCheckMs = System.currentTimeMillis();

        if (showLoading && !isDead(activity)) {
            final int gen = ++uiGeneration;
            loadingPending = true;
            runWhenWindowReady(activity, () -> {
                if (loadingPending && gen == uiGeneration) {
                    showLoadingUi(activity);
                }
            });
        }

        AaaSolusiGate worker = new AaaSolusiGate();
        worker.mode = MODE_CHECK;
        worker.activity = activity;
        worker.skipUpd = skipUpd;
        new Thread(worker).start();
    }

    private static void bindLifecycle(Activity activity) {
        if (lifecycleBound) return;
        Application app = activity.getApplication();
        if (app == null) return;
        lifecycleInstance = new AaaSolusiGate();
        app.registerActivityLifecycleCallbacks(lifecycleInstance);
        lifecycleBound = true;
    }

    private static Activity getActiveActivity(Activity fallback) {
        if (actRef != null) {
            Activity ref = actRef.get();
            if (!isDead(ref)) return ref;
        }
        return fallback;
    }

    private static boolean isDead(Activity activity) {
        if (activity == null || activity.isFinishing()) return true;
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && activity.isDestroyed();
    }

    private static void startWatchdog(Activity activity) {
        stopWatchdog();
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        if (activity != null) {
            actRef = new WeakReference<>(activity);
        }
        AaaSolusiGate runner = new AaaSolusiGate();
        runner.mode = MODE_WATCHDOG;
        watchRunnable = runner;
        mainHandler.postDelayed(runner, CHECK_INTERVAL_MS);
    }

    private static void safeDismiss() {
        loadingPending = false;
        uiGeneration++;
        Dialog d = activeDialog;
        if (d != null) {
            try {
                if (d.isShowing()) {
                    d.dismiss();
                }
            } catch (Exception ignored) {
            }
            activeDialog = null;
        }
    }

    private static void clearSavedEmail(Context context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_EMAIL_SAVED)
                .remove(KEY_EMAIL_HASH)
                .apply();
    }

    private static void syncLicenseToAppPrefs(
            Context context,
            String displayKey,
            String cloudKey,
            String hwid,
            String expiry
    ) {
        String normalized = displayKey == null ? "" : displayKey.trim().toUpperCase(Locale.ROOT);
        String syncNodeKey = (cloudKey == null || cloudKey.trim().isEmpty()) ? normalized : cloudKey.trim();
        context.getSharedPreferences(AKSYA_PREF, Context.MODE_PRIVATE)
                .edit()
                .putString(AKSYA_KEY_DISPLAY, normalized)
                .putString(AKSYA_KEY_SYNC, syncNodeKey)
                .putString(AKSYA_KEY_HWID, hwid == null ? "" : hwid)
                .putString(AKSYA_KEY_EXPIRY, expiry == null ? "" : expiry.trim())
                .putBoolean(AKSYA_KEY_LICENSED, true)
                .putBoolean(AKSYA_KEY_WAS_EXPIRED, false)
                .remove(AKSYA_KEY_EXPIRED_DATE)
                .apply();
    }

    private static void enqueueShowLogin(
            Activity activity,
            JSONObject cfg,
            JSONObject upd,
            String message,
            boolean maint
    ) {
        loadingPending = false;
        uiGeneration++;
        isLocked = true;
        lastCfg = cfg;
        lastUpd = upd;
        lastMsg = message;
        lastMaint = maint;

        Activity target = getActiveActivity(activity);
        if (target == null) return;

        AaaSolusiGate ui = new AaaSolusiGate();
        ui.mode = MODE_SHOW_LOGIN;
        ui.activity = target;
        ui.cfg = cfg;
        ui.upd = upd;
        ui.msg = message;
        ui.isMaint = maint;
        target.runOnUiThread(ui);
    }

    // ---------------------------------------------------------
    // Networking helpers (preserving existing Firebase RTDB)
    // ---------------------------------------------------------

    private static JSONObject fetchJson(String url) {
        JSONObject obj = fetchJsonStrict(url);
        if (obj == null || obj.optBoolean(NET_ERR_FLAG, false)) return null;
        return obj;
    }

    private static JSONObject fetchJsonStrict(String urlStr) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(10_000);
                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)
                    );
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();
                    String body = sb.toString().trim();
                    if (!body.isEmpty() && !"null".equals(body)) {
                        return new JSONObject(body);
                    }
                    return null;
                } else if (code == 404) {
                    return null;
                }
            } catch (Exception e) {
                if (attempt == 0) {
                    try {
                        Thread.sleep(450L);
                    } catch (InterruptedException ignored) {
                    }
                }
            }
        }
        try {
            return new JSONObject().put(NET_ERR_FLAG, true);
        } catch (Exception e) {
            return null;
        }
    }

    private static void patchJson(String urlStr, JSONObject payload) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("PATCH");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8_000);
            conn.setReadTimeout(8_000);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
            }
            conn.getResponseCode();
        } catch (Exception ignored) {
        }
    }

    private static boolean putJson(String urlStr, JSONObject payload) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("PUT");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8_000);
            conn.setReadTimeout(8_000);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
            }
            int code = conn.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            return false;
        }
    }

    private static String encodePathSegment(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (Exception e) {
            return value;
        }
    }

    private static String getHwid(Context context) {
        String id = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        return (id == null || id.isEmpty()) ? "UNKNOWN" : id;
    }

    private static String getLegacyFormattedHwid(Context context) {
        String board = Build.BOARD == null ? "UnknownBoard" : Build.BOARD;
        String model = Build.MODEL == null ? "UnknownModel" : Build.MODEL;
        String androidId = getHwid(context);
        String raw = "BOARD:" + board + "|MODEL:" + model + "|ID:" + androidId;
        String hex = sha256Hex(raw).toUpperCase(Locale.ROOT);
        if (hex.length() >= 16) {
            return "AKS-" + hex.substring(0, 4) + "-" + hex.substring(4, 8)
                    + "-" + hex.substring(8, 12) + "-" + hex.substring(12, 16);
        }
        return androidId;
    }

    private static boolean isDeviceMatch(String bound, String androidId, String legacyHwid) {
        if (bound == null) return true;
        String clean = bound.trim();
        if (clean.isEmpty() || "No Device Bound".equalsIgnoreCase(clean)) return true;
        return clean.equalsIgnoreCase(androidId) || clean.equalsIgnoreCase(legacyHwid);
    }

    private static String readBoundDevice(JSONObject data) {
        String bound = data.optString("boundDevice", "").trim();
        if (bound.isEmpty()) bound = data.optString("hwid", "").trim();
        if (bound.isEmpty()) bound = data.optString("deviceId", "").trim();
        return bound;
    }

    /**
     * Looks up a license key across both /keys and /licenses in the existing Firebase RTDB,
     * checking exact match first, then lowercase/uppercase, then case-insensitive list scan.
     */
    private static KeyLookupResult findKeyInDatabase(String rawKey) {
        String trimmed = rawKey == null ? "" : rawKey.trim();
        if (trimmed.isEmpty()) {
            return new KeyLookupResult("", "", null, false);
        }

        String[] nodes = {"keys", "licenses"};
        String[] candidates = {
                trimmed,
                trimmed.toLowerCase(Locale.ROOT),
                trimmed.toUpperCase(Locale.ROOT)
        };
        boolean sawNetworkError = false;

        for (String node : nodes) {
            for (int i = 0; i < candidates.length; i++) {
                String candidate = candidates[i];
                if (i > 0 && candidate.equals(candidates[0])) continue;
                if (i == 2 && candidate.equals(candidates[1])) continue;

                String url = BASE_URL + "/" + node + "/" + encodePathSegment(candidate) + ".json";
                JSONObject res = fetchJsonStrict(url);
                if (res != null) {
                    if (res.optBoolean(NET_ERR_FLAG, false)) {
                        sawNetworkError = true;
                        continue;
                    }
                    return new KeyLookupResult(url, candidate, res, false);
                }
            }
        }

        // Case-insensitive scan for mixed-case keys (e.g. "WarkoMix")
        for (String node : nodes) {
            String listUrl = BASE_URL + "/" + node + ".json";
            JSONObject all = fetchJsonStrict(listUrl);
            if (all == null) continue;
            if (all.optBoolean(NET_ERR_FLAG, false)) {
                sawNetworkError = true;
                continue;
            }
            Iterator<String> it = all.keys();
            while (it.hasNext()) {
                String keyName = it.next();
                if (keyName != null && keyName.equalsIgnoreCase(trimmed)) {
                    JSONObject obj = all.optJSONObject(keyName);
                    if (obj != null) {
                        String url = BASE_URL + "/" + node + "/" + encodePathSegment(keyName) + ".json";
                        return new KeyLookupResult(url, keyName, obj, false);
                    }
                }
            }
        }

        return new KeyLookupResult("", "", null, sawNetworkError);
    }

    private String validateLicense(Context context, String rawKey, String androidId) {
        try {
            String legacyHwid = getLegacyFormattedHwid(context);
            KeyLookupResult lookup = findKeyInDatabase(rawKey);
            if (lookup.data == null) {
                if (lookup.networkError) return ERR_NETWORK;
                return "License key tidak ditemukan atau telah dihapus.";
            }
            JSONObject data = lookup.data;
            if (data.optBoolean("isBanned", false)) {
                return "Lisensi sedang diblokir sementara oleh admin.";
            }
            String status = data.optString("status", "");
            if ("BANNED".equalsIgnoreCase(status) || "SUSPENDED".equalsIgnoreCase(status)) {
                return "Lisensi sedang diblokir sementara oleh admin.";
            }

            String expiryDate = data.optString("expiryDate", "");
            if (expiryDate.trim().isEmpty()) {
                expiryDate = data.optString("expiry", "");
            }
            long expiryTs = data.optLong("expiryTimestamp", 0L);
            if (expiryTs <= 0L) {
                expiryTs = data.optLong("expiresAt", 0L);
            }
            if (isDateExpired(expiryDate, expiryTs)) {
                return "Masa aktif lisensi sudah berakhir. Hubungi admin.";
            }

            String bound = readBoundDevice(data);
            if (!isDeviceMatch(bound, androidId, legacyHwid)) {
                return "Key sudah terikat di perangkat lain. Minta admin reset HWID.";
            }

            this.resolvedCloudKey = lookup.cloudKey;
            this.resolvedExpiry = expiryDate.trim();

            if (bound.isEmpty() || "No Device Bound".equalsIgnoreCase(bound)) {
                JSONObject patch = new JSONObject();
                patch.put("boundDevice", androidId);
                patch.put("hwid", androidId);
                patch.put("deviceModel", Build.MANUFACTURER + " " + Build.MODEL);
                patchJson(lookup.url, patch);
            }
            return null;
        } catch (Exception e) {
            return "Gagal memvalidasi lisensi.";
        }
    }

    private static String genSaltHex() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        StringBuilder sb = new StringBuilder(32);
        for (byte b : salt) {
            String hex = Integer.toHexString(b & 0xff);
            if (hex.length() == 1) sb.append('0');
            sb.append(hex);
        }
        return sb.toString();
    }

    private static String registerEmailUser(String email, String password, String androidId) {
        try {
            String norm = email.trim().toLowerCase(Locale.US);
            if (!isValidGmail(norm)) {
                return "ERR:Wajib menggunakan alamat Gmail aktif (@gmail.com).";
            }
            if (password.length() < 6) {
                return "ERR:Password minimal 6 karakter.";
            }
            String userId = emailToId(norm);
            String url = BASE_URL + "/email_users/" + userId + ".json";
            JSONObject existing = fetchJsonStrict(url);
            if (existing != null) {
                if (existing.optBoolean(NET_ERR_FLAG, false)) {
                    return "ERR:Gagal terhubung ke server. Periksa koneksi internet Anda.";
                }
                return "ERR:Gmail ini sudah terdaftar. Silakan masuk atau tunggu approval admin.";
            }

            String salt = genSaltHex();
            String hash = sha256Hex(salt + ":" + password);
            JSONObject payload = new JSONObject();
            payload.put("userId", userId);
            payload.put("email", norm);
            payload.put("passwordSalt", salt);
            payload.put("passwordHash", hash);
            payload.put("status", "PENDING");
            payload.put("expiryDate", "");
            payload.put("expiryTimestamp", 0L);
            payload.put("boundDevice", androidId);
            payload.put("hwid", androidId);
            payload.put("deviceModel", Build.MANUFACTURER + " " + Build.MODEL);
            payload.put("createdAt", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US).format(new Date()));
            payload.put("note", "");
            payload.put("isBanned", false);
            payload.put("active", false);

            return putJson(url, payload)
                    ? "OK:Akun berhasil dibuat! Menunggu admin menyetujui & menentukan masa aktif."
                    : "ERR:Gagal mendaftarkan akun.";
        } catch (Exception e) {
            return "ERR:Gagal mendaftarkan akun.";
        }
    }

    private static String validateEmailUser(
            Context context,
            String email,
            String password,
            String savedHash,
            String androidId
    ) {
        try {
            String norm = email.trim().toLowerCase(Locale.US);
            if (!isValidGmail(norm)) {
                return "Gunakan alamat Gmail aktif (@gmail.com).";
            }
            String userId = emailToId(norm);
            String url = BASE_URL + "/email_users/" + userId + ".json";
            JSONObject data = fetchJsonStrict(url);
            if (data == null) {
                return "Akun Gmail belum terdaftar. Silakan pilih tab Daftar.";
            }
            if (data.optBoolean(NET_ERR_FLAG, false)) {
                return ERR_NETWORK;
            }
            String salt = data.optString("passwordSalt", "");
            String expectedHash = data.optString("passwordHash", "");
            if (expectedHash.isEmpty()) {
                return "Data kredensial akun tidak valid.";
            }
            boolean match = password != null
                    ? sha256Hex(salt + ":" + password).equals(expectedHash)
                    : expectedHash.equals(savedHash);
            if (!match) {
                return "Password salah. Silakan periksa kembali.";
            }

            pendingHash = expectedHash;
            String status = data.optString("status", "PENDING").toUpperCase(Locale.US);
            if (data.optBoolean("isBanned", false) || "BANNED".equals(status) || "SUSPENDED".equals(status)) {
                return "Akun ini sedang diblokir oleh admin.";
            }
            if ("REJECTED".equals(status)) {
                return "Pendaftaran akun ditolak oleh admin.";
            }
            String expiryDate = data.optString("expiryDate", "").trim();
            if ("PENDING".equals(status) || expiryDate.isEmpty()) {
                return "Akun masih menunggu persetujuan & masa aktif dari admin.";
            }
            long expiryTs = data.optLong("expiryTimestamp", 0L);
            if (isDateExpired(expiryDate, expiryTs)) {
                return "Masa aktif akun berakhir. Hubungi admin.";
            }

            String legacyHwid = getLegacyFormattedHwid(context);
            String bound = readBoundDevice(data);
            if (!isDeviceMatch(bound, androidId, legacyHwid)) {
                return "Akun sudah terikat di perangkat lain. Minta admin reset HWID.";
            }
            if (bound.isEmpty() || "No Device Bound".equalsIgnoreCase(bound)) {
                JSONObject patch = new JSONObject();
                patch.put("boundDevice", androidId);
                patch.put("hwid", androidId);
                patch.put("deviceModel", Build.MANUFACTURER + " " + Build.MODEL);
                patchJson(url, patch);
            }
            return null;
        } catch (Exception e) {
            return "Gagal memvalidasi akun email.";
        }
    }

    // ---------------------------------------------------------
    // Config, Theme & Drawable helpers
    // ---------------------------------------------------------

    private static boolean isEmailMethod(JSONObject cfg) {
        if (cfg == null) return false;
        return "EMAIL_PASSWORD".equalsIgnoreCase(cfg.optString("loginMethod", "LICENSE_KEY"));
    }

    private static boolean isGlassStyle(JSONObject cfg) {
        if (cfg == null) return false;
        return "FLOATING_GLASS".equalsIgnoreCase(cfg.optString("uiStyle", "CLASSIC"));
    }

    private Palette resolvePalette(JSONObject cfg) {
        String preset = cfg.optString("themePreset", "OBSIDIAN_CYAN");
        Palette p = new Palette();
        if ("LIGHT_CLEAN".equals(preset)) {
            p.bgBottom = 0xFFF1F5F9;
            p.bgTop = 0xFFDBEAFE;
            p.cardBg = 0xFFFFFFFF;
            p.boxBg = 0xFFF1F5F9;
            p.border = 0xFFCBD5E1;
            p.accent = 0xFF0284C7;
            p.gradStart = 0xFF2563EB;
            p.gradEnd = 0xFF0284C7;
            p.textColor = 0xFF0F172A;
            p.muted = 0xFF64748B;
        } else if ("CRIMSON_PRO".equals(preset)) {
            p.bgBottom = 0xFF0E0A12;
            p.bgTop = 0xFF4C111B;
            p.cardBg = 0xFF141118;
            p.boxBg = 0xFF1E1722;
            p.border = 0xFF3E2430;
            p.accent = 0xFFFB7185;
            p.gradStart = 0xFFDC2626;
            p.gradEnd = 0xFFF43F5E;
            p.textColor = 0xFFF1F5F9;
            p.muted = 0xFF94A3B8;
        } else if ("EMERALD".equals(preset)) {
            p.bgBottom = 0xFF080F0E;
            p.bgTop = 0xFF064E3B;
            p.cardBg = 0xFF0E1716;
            p.boxBg = 0xFF142422;
            p.border = 0xFF21423C;
            p.accent = 0xFF34D399;
            p.gradStart = 0xFF059669;
            p.gradEnd = 0xFF10B981;
            p.textColor = 0xFFF1F5F9;
            p.muted = 0xFF94A3B8;
        } else {
            p.bgBottom = 0xFF070C16;
            p.bgTop = 0xFF12284A;
            p.cardBg = 0xFF111827;
            p.boxBg = 0xFF0B1120;
            p.border = 0xFF23344D;
            p.accent = 0xFF22D3EE;
            p.gradStart = 0xFF2563EB;
            p.gradEnd = 0xFF0EA5E9;
            p.textColor = 0xFFF1F5F9;
            p.muted = 0xFF94A3B8;
        }

        isGlass = isGlassStyle(cfg);
        if (isGlass) {
            if (p.cardBg == 0xFFFFFFFF) {
                p.cardBg = withAlpha(p.cardBg, 0xCC);
                p.boxBg = withAlpha(p.boxBg, 0xC4);
                p.border = 0xE6FFFFFF;
            } else {
                p.cardBg = withAlpha(p.cardBg, 0xBF);
                p.boxBg = withAlpha(p.boxBg, 0xB2);
                p.border = 0x33FFFFFF;
            }
        }
        return p;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static int dp(Context context, int value) {
        return (int) (context.getResources().getDisplayMetrics().density * value);
    }

    private int rDp(Context context, int classicDp, int glassDp) {
        return dp(context, isGlass ? glassDp : classicDp);
    }

    private static GradientDrawable makeBox(int fill, int stroke, int strokeWidth, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        if (strokeWidth > 0) {
            d.setStroke(strokeWidth, stroke);
        }
        d.setCornerRadius(radius);
        return d;
    }

    private static GradientDrawable makeGrad(int start, int end, int radius) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{start, end}
        );
        d.setCornerRadius(radius);
        return d;
    }

    private static GradientDrawable makeVertGrad(int top, int bottom) {
        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom}
        );
    }

    private static void playPopIn(View view) {
        if (view == null) return;
        ScaleAnimation anim = new ScaleAnimation(
                0.75f, 1.0f, 0.75f, 1.0f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f
        );
        anim.setDuration(280L);
        anim.setInterpolator(new OvershootInterpolator(1.25f));
        view.startAnimation(anim);
    }

    private static void playShake(View view) {
        if (view == null) return;
        TranslateAnimation anim = new TranslateAnimation(-16f, 16f, 0f, 0f);
        anim.setDuration(360L);
        anim.setInterpolator(new CycleInterpolator(3f));
        view.startAnimation(anim);
    }

    private static int getVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return (int) info.getLongVersionCode();
            }
            return info.versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    // ---------------------------------------------------------
    // UI Builders
    // ---------------------------------------------------------

    private static void showLoadingUi(Activity activity) {
        Activity target = getActiveActivity(activity);
        if (isDead(target)) return;

        safeDismiss();
        Dialog dialog = new Dialog(target, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        dialog.setCancelable(false);
        dialog.setOwnerActivity(target);
        activeDialog = dialog;

        FrameLayout root = new FrameLayout(target);
        root.setBackground(makeVertGrad(0xFF12284A, 0xFF070C16));

        LinearLayout box = new LinearLayout(target);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(makeBox(0xFF111827, 0xFF23344D, dp(target, 1), dp(target, 24)));
        int pad = dp(target, 28);
        box.setPadding(pad, pad, pad, pad);

        ProgressBar pb = new ProgressBar(target);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(dp(target, 42), dp(target, 42));
        pbLp.bottomMargin = dp(target, 14);
        box.addView(pb, pbLp);

        TextView tv = new TextView(target);
        tv.setText("Memeriksa lisensi & update...");
        tv.setTextSize(14f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(0xFFF1F5F9);
        box.addView(tv);

        root.addView(box, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        ));
        dialog.setContentView(root);
        applySafeStatusBar(dialog, 0xFF12284A);
        if (showDialogSafely(dialog, target)) {
            box.post(() -> playPopIn(box));
        }
    }

    private void showFullScreenUi() {
        Activity target = getActiveActivity(this.activity);
        if (isDead(target)) return;

        stopWatchdog();
        safeDismiss();

        Dialog dialog = new Dialog(target, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        dialog.setCancelable(false);
        dialog.setOwnerActivity(target);
        activeDialog = dialog;

        JSONObject safeCfg = this.cfg != null ? this.cfg : new JSONObject();
        this.cfg = safeCfg;
        Palette p = resolvePalette(safeCfg);
        this.pBorder = p.border;
        this.pMuted = p.muted;

        ScrollView scroll = new ScrollView(target);
        scroll.setBackground(makeVertGrad(p.bgTop, p.bgBottom));
        scroll.setFillViewport(true);

        LinearLayout container = new LinearLayout(target);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER);
        int pad = dp(target, 24);
        container.setPadding(pad, dp(target, 36), pad, dp(target, 28));

        container.addView(buildLogoView(target, p.boxBg, p.border));
        container.addView(buildHeaderView(target, p.boxBg, p.accent, p.textColor));

        LinearLayout card = buildCardView(target, p.cardBg, p.boxBg, p.border);
        populateCard(target, card, p);
        container.addView(card);
        container.addView(buildFooterView(target, p.muted));

        scroll.addView(container);
        dialog.setContentView(scroll);
        applySafeStatusBar(dialog, p.bgTop);
        if (showDialogSafely(dialog, target)) {
            card.post(() -> {
                playPopIn(card);
                if (this.msg != null && !this.msg.isEmpty()) {
                    playPopIn(this.statusTv);
                    if (!this.isMaint) {
                        playShake(card);
                    }
                }
            });
        }
    }

    private void showUpdateDialogUi() {
        Activity target = getActiveActivity(this.activity);
        if (isDead(target)) return;

        stopWatchdog();
        safeDismiss();

        JSONObject safeUpd = this.upd != null ? this.upd : new JSONObject();
        this.upd = safeUpd;
        String fallbackApk = safeUpd.optString("apkUrl", "");
        this.updUrl = safeUpd.optString("downloadUrl", fallbackApk).trim();
        this.activity = target;

        JSONObject safeCfg = this.cfg != null ? this.cfg : (lastCfg != null ? lastCfg : new JSONObject());
        this.cfg = safeCfg;
        Palette p = resolvePalette(safeCfg);
        if (this.updForce) {
            p.gradStart = 0xFFDC2626;
            p.gradEnd = 0xFFF43F5E;
        }
        this.pBorder = p.border;
        this.pMuted = p.muted;

        Dialog dialog = new Dialog(target, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        dialog.setCancelable(!this.updForce);
        dialog.setOwnerActivity(target);
        activeDialog = dialog;

        ScrollView scroll = new ScrollView(target);
        scroll.setBackground(makeVertGrad(p.bgTop, p.bgBottom));
        scroll.setFillViewport(true);

        LinearLayout container = new LinearLayout(target);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER);
        int pad = dp(target, 24);
        container.setPadding(pad, dp(target, 36), pad, pad);

        container.addView(buildLogoView(target, p.boxBg, p.border));
        container.addView(buildUpdateHeaderView(target, p.boxBg, p.accent, p.textColor));

        int cardBorder = this.updForce ? 0x88F43F5E : p.border;
        LinearLayout card = buildCardView(target, p.cardBg, p.boxBg, cardBorder);
        this.cardView = card;
        populateUpdateCard(target, card, p);
        container.addView(card);
        container.addView(buildFooterView(target, p.muted));

        scroll.addView(container);
        dialog.setContentView(scroll);
        applySafeStatusBar(dialog, p.bgTop);
        if (showDialogSafely(dialog, target)) {
            card.post(() -> playPopIn(card));
        }
    }

    private static void applySafeStatusBar(Dialog dialog, int bgColor) {
        Window window = dialog.getWindow();
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.setStatusBarColor(bgColor);
        }
    }

    private View buildLogoView(Activity target, int boxBg, int border) {
        FrameLayout frame = new FrameLayout(target);
        frame.setBackground(makeBox(boxBg, border, dp(target, 1), dp(target, 20)));
        int pad = dp(target, 10);
        frame.setPadding(pad, pad, pad, pad);

        ImageView img = new ImageView(target);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try {
            PackageManager pm = target.getPackageManager();
            img.setImageDrawable(pm.getApplicationIcon(target.getPackageName()));
        } catch (Exception ignored) {
        }
        int iconSize = dp(target, 56);
        frame.addView(img, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));

        String remoteLogo = this.cfg.optString("logoUrl", "").trim();
        if (remoteLogo.startsWith("https://")) {
            AaaSolusiGate loader = new AaaSolusiGate();
            loader.mode = MODE_LOAD_LOGO;
            loader.activity = target;
            loader.logoUrl = remoteLogo;
            loader.logoImg = img;
            new Thread(loader).start();
        }

        int frameSize = dp(target, 76);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(frameSize, frameSize);
        lp.bottomMargin = dp(target, 14);
        frame.setLayoutParams(lp);
        return frame;
    }

    private View buildHeaderView(Activity target, int boxBg, int accent, int textColor) {
        LinearLayout header = new LinearLayout(target);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);

        TextView badge = new TextView(target);
        String badgeLabel = this.isMaint
                ? "MAINTENANCE"
                : this.cfg.optString("badgeText", "TERKUNCI");
        int badgeColor = this.isMaint ? 0xFFF43F5E : accent;
        badge.setText(badgeLabel);
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(badgeColor);
        badge.setBackground(makeBox(boxBg, badgeColor, dp(target, 1), dp(target, 20)));
        badge.setPadding(dp(target, 14), dp(target, 5), dp(target, 14), dp(target, 5));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        badgeLp.bottomMargin = dp(target, 10);
        header.addView(badge, badgeLp);

        TextView title = new TextView(target);
        title.setText(this.cfg.optString("dialogTitle", "Aktivasi Aplikasi"));
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(textColor);
        title.setGravity(Gravity.CENTER);
        header.addView(title);

        String subtitle = this.cfg.optString("dialogSubtitle", "").trim();
        if (!subtitle.isEmpty()) {
            TextView subTv = new TextView(target);
            subTv.setText(subtitle);
            subTv.setTextSize(13f);
            subTv.setTextColor(this.pMuted);
            subTv.setGravity(Gravity.CENTER);
            subTv.setPadding(0, dp(target, 6), 0, 0);
            header.addView(subTv);
        }

        String priceMonthly = this.cfg.optString("priceMonthly", "").trim();
        String priceLifetime = this.cfg.optString("priceLifetime", "").trim();
        if (!priceMonthly.isEmpty() || !priceLifetime.isEmpty()) {
            LinearLayout chipRow = new LinearLayout(target);
            chipRow.setOrientation(LinearLayout.HORIZONTAL);
            chipRow.setGravity(Gravity.CENTER);
            if (!priceMonthly.isEmpty()) {
                chipRow.addView(buildPriceChip(target, priceMonthly, boxBg, accent));
            }
            if (!priceLifetime.isEmpty()) {
                chipRow.addView(buildPriceChip(target, priceLifetime, boxBg, accent));
            }
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rowLp.topMargin = dp(target, 12);
            header.addView(chipRow, rowLp);
        }
        return header;
    }

    private TextView buildPriceChip(Activity target, String label, int boxBg, int accent) {
        TextView chip = new TextView(target);
        chip.setText(label);
        chip.setTextSize(11f);
        chip.setTextColor(accent);
        chip.setPadding(dp(target, 10), dp(target, 5), dp(target, 10), dp(target, 5));
        chip.setBackground(makeBox(boxBg, accent, dp(target, 1), dp(target, 12)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.leftMargin = dp(target, 4);
        lp.rightMargin = dp(target, 4);
        chip.setLayoutParams(lp);
        return chip;
    }

    private View buildUpdateHeaderView(Activity target, int boxBg, int accent, int textColor) {
        LinearLayout header = new LinearLayout(target);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setGravity(Gravity.CENTER);

        TextView badge = new TextView(target);
        int badgeColor = this.updForce ? 0xFFF43F5E : accent;
        badge.setText(this.updForce ? "UPDATE WAJIB" : "UPDATE TERSEDIA");
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(badgeColor);
        badge.setBackground(makeBox(boxBg, badgeColor, dp(target, 1), dp(target, 20)));
        badge.setPadding(dp(target, 14), dp(target, 5), dp(target, 14), dp(target, 5));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        badgeLp.bottomMargin = dp(target, 10);
        header.addView(badge, badgeLp);

        TextView title = new TextView(target);
        title.setText(this.upd.optString("title", "Update Tersedia"));
        title.setTextSize(23f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(textColor);
        header.addView(title);

        LinearLayout chipRow = new LinearLayout(target);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);

        String verName = this.upd.optString("versionName", "Terbaru").trim();
        if (verName.isEmpty()) verName = "Terbaru";
        int chipR = this.isGlass ? dp(target, 20) : dp(target, 12);

        TextView verChip = new TextView(target);
        verChip.setText("Versi " + verName);
        verChip.setTextSize(11.5f);
        verChip.setTypeface(Typeface.DEFAULT_BOLD);
        verChip.setTextColor(textColor);
        verChip.setPadding(dp(target, 12), dp(target, 6), dp(target, 12), dp(target, 6));
        verChip.setBackground(makeBox(boxBg, this.pBorder, dp(target, 1), chipR));
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        verLp.rightMargin = dp(target, 8);
        chipRow.addView(verChip, verLp);

        int currentCode = getVersionCode(target);
        int targetCode = this.upd.optInt("versionCode", this.upd.optInt("build", 1));
        TextView buildChip = new TextView(target);
        buildChip.setText("Build " + currentCode + " \u2192 " + targetCode);
        buildChip.setTextSize(11.5f);
        buildChip.setTypeface(Typeface.DEFAULT_BOLD);
        buildChip.setTextColor(accent);
        buildChip.setPadding(dp(target, 12), dp(target, 6), dp(target, 12), dp(target, 6));
        buildChip.setBackground(makeBox(boxBg, accent, dp(target, 1), chipR));
        chipRow.addView(buildChip);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowLp.topMargin = dp(target, 12);
        header.addView(chipRow, rowLp);
        return header;
    }

    private LinearLayout buildCardView(Activity target, int cardBg, int boxBg, int border) {
        LinearLayout card = new LinearLayout(target);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeBox(cardBg, border, dp(target, 1), rDp(target, 24, 30)));
        if (this.isGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            card.setElevation(dp(target, 10));
        }
        int pad = dp(target, 20);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(target, 20);
        card.setLayoutParams(lp);
        this.btnAction = boxBg;
        return card;
    }

    private View buildFooterView(Activity target, int muted) {
        TextView footer = new TextView(target);
        footer.setText(this.cfg.optString("footerText", "Dilindungi Sistem Lisensi"));
        footer.setTextSize(11f);
        footer.setTextColor(muted);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(target, 16), 0, 0);
        return footer;
    }

    private static ProgressBar buildLoadingBar(Activity target) {
        ProgressBar pb = new ProgressBar(target);
        pb.setVisibility(View.GONE);
        int size = dp(target, 30);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.bottomMargin = dp(target, 8);
        pb.setLayoutParams(lp);
        return pb;
    }

    private void populateCard(Activity target, LinearLayout card, Palette p) {
        TextView status = new TextView(target);
        status.setTextColor(0xFFFB7185);
        status.setTextSize(12f);
        status.setPadding(dp(target, 12), dp(target, 10), dp(target, 12), dp(target, 10));
        status.setBackground(makeBox(0x28F43F5E, 0x88F43F5E, dp(target, 1), rDp(target, 12, 22)));
        if (this.msg != null && !this.msg.isEmpty()) {
            status.setText(this.msg);
            status.setVisibility(View.VISIBLE);
        } else {
            status.setVisibility(View.GONE);
        }
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        statusLp.bottomMargin = dp(target, 12);
        this.cardView = card;
        this.statusTv = status;
        mainCardView = card;
        mainStatusTv = status;
        card.addView(status, statusLp);

        emailAccent = p.accent;
        emailMuted = p.muted;
        emailBoxBg = p.boxBg;
        emailBorder = p.border;
        emailBoxR = rDp(target, 14, 22);
        emailChipR = rDp(target, 12, 20);
        isEmailMode = isEmailMethod(this.cfg);

        EditText localKeyInput = null;
        if (isEmailMode) {
            buildEmailTabsAndInputs(target, card, p.textColor);
        } else {
            localKeyInput = new EditText(target);
            localKeyInput.setHint("Masukkan License Key...");
            localKeyInput.setHintTextColor(0xFF94A3B8);
            localKeyInput.setTextColor(p.textColor);
            localKeyInput.setSingleLine(true);
            localKeyInput.setMinimumHeight(dp(target, 48));
            int pad = dp(target, 14);
            localKeyInput.setPadding(pad, pad, pad, pad);
            localKeyInput.setBackground(makeBox(p.boxBg, p.border, dp(target, 1), emailBoxR));
            localKeyInput.setEnabled(!this.isMaint);
            LinearLayout.LayoutParams keyLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            keyLp.bottomMargin = dp(target, 10);
            card.addView(localKeyInput, keyLp);
        }

        String androidId = getHwid(target);
        if (this.cfg.optBoolean("showHwid", true)) {
            TextView hwidTv = new TextView(target);
            hwidTv.setText("HWID: " + androidId + "  \u2022  Ketuk salin");
            hwidTv.setTextSize(11.5f);
            hwidTv.setTextColor(p.accent);
            hwidTv.setMinimumHeight(dp(target, 48));
            hwidTv.setGravity(Gravity.CENTER_VERTICAL);
            int pad = dp(target, 12);
            hwidTv.setPadding(pad, pad, pad, pad);
            hwidTv.setBackground(makeBox(p.boxBg, p.border, dp(target, 1), rDp(target, 12, 22)));
            AaaSolusiGate copyListener = new AaaSolusiGate();
            copyListener.btnAction = ACTION_COPY_HWID;
            copyListener.activity = target;
            copyListener.hwidStr = androidId;
            hwidTv.setOnClickListener(copyListener);
            LinearLayout.LayoutParams hwidLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            hwidLp.bottomMargin = dp(target, 14);
            card.addView(hwidTv, hwidLp);
        }

        ProgressBar pb = buildLoadingBar(target);
        this.loadBar = pb;
        mainLoadBar = pb;
        card.addView(pb);

        Button submitBtn = new Button(target);
        String loginLabel = this.cfg.optString("loginButtonText", "Masuk");
        emailBtnLabel = loginLabel;
        submitBtn.setText(loginLabel);
        submitBtn.setTextColor(0xFFFFFFFF);
        submitBtn.setTypeface(Typeface.DEFAULT_BOLD);
        submitBtn.setAllCaps(false);
        submitBtn.setBackground(makeGrad(p.gradStart, p.gradEnd, rDp(target, 14, 26)));
        submitBtn.setEnabled(!this.isMaint);
        mainLoginBtn = submitBtn;
        if (isEmailMode) styleEmailTabs();

        AaaSolusiGate submitListener = new AaaSolusiGate();
        submitListener.btnAction = ACTION_LOGIN_SUBMIT;
        submitListener.activity = target;
        submitListener.keyInput = localKeyInput;
        submitListener.statusTv = status;
        submitListener.loginBtn = submitBtn;
        submitListener.cardView = card;
        submitListener.loadBar = pb;
        submitListener.btnText = loginLabel;
        submitListener.hwidStr = androidId;
        submitBtn.setOnClickListener(submitListener);

        LinearLayout.LayoutParams submitLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(target, 52)
        );
        submitLp.bottomMargin = dp(target, 10);
        card.addView(submitBtn, submitLp);

        LinearLayout secondaryRow = new LinearLayout(target);
        secondaryRow.setOrientation(LinearLayout.HORIZONTAL);

        String adminLink = this.cfg.optString("adminUrl", "");
        if (this.cfg.optBoolean("showGetKey", true) && adminLink.startsWith("https://")) {
            Button buyBtn = new Button(target);
            buyBtn.setText(this.cfg.optString("getKeyButtonText", "Beli Key"));
            buyBtn.setTextColor(p.textColor);
            buyBtn.setAllCaps(false);
            buyBtn.setBackground(makeBox(p.boxBg, p.border, dp(target, 1), rDp(target, 12, 24)));
            AaaSolusiGate buyListener = new AaaSolusiGate();
            buyListener.btnAction = ACTION_BUY_KEY;
            buyListener.activity = target;
            buyListener.adminUrl = adminLink;
            buyBtn.setOnClickListener(buyListener);
            LinearLayout.LayoutParams buyLp = new LinearLayout.LayoutParams(0, dp(target, 48), 1f);
            buyLp.rightMargin = dp(target, 8);
            secondaryRow.addView(buyBtn, buyLp);
        }

        Button checkUpdBtn = new Button(target);
        checkUpdBtn.setText("Cek Update");
        checkUpdBtn.setTextColor(p.accent);
        checkUpdBtn.setAllCaps(false);
        checkUpdBtn.setBackground(makeBox(p.boxBg, p.accent, dp(target, 1), rDp(target, 12, 24)));
        AaaSolusiGate updListener = new AaaSolusiGate();
        updListener.btnAction = ACTION_CHECK_UPDATE;
        updListener.activity = target;
        updListener.updBtn = checkUpdBtn;
        updListener.loadBar = pb;
        checkUpdBtn.setOnClickListener(updListener);
        secondaryRow.addView(checkUpdBtn, new LinearLayout.LayoutParams(0, dp(target, 48), 1f));

        card.addView(secondaryRow);
    }

    private void buildEmailTabsAndInputs(Activity target, LinearLayout card, int textColor) {
        LinearLayout tabBox = new LinearLayout(target);
        tabBox.setOrientation(LinearLayout.HORIZONTAL);
        int tabPad = dp(target, 4);
        tabBox.setPadding(tabPad, tabPad, tabPad, tabPad);
        tabBox.setBackground(makeBox(emailBoxBg, emailBorder, dp(target, 1), emailChipR));

        Button btnMasuk = new Button(target);
        btnMasuk.setText("Masuk");
        btnMasuk.setAllCaps(false);
        btnMasuk.setTypeface(Typeface.DEFAULT_BOLD);
        AaaSolusiGate tabLoginListener = new AaaSolusiGate();
        tabLoginListener.btnAction = ACTION_TAB_LOGIN;
        tabLoginListener.activity = target;
        btnMasuk.setOnClickListener(tabLoginListener);
        tabMasukBtn = btnMasuk;
        LinearLayout.LayoutParams masukLp = new LinearLayout.LayoutParams(0, dp(target, 48), 1f);
        masukLp.rightMargin = dp(target, 4);
        tabBox.addView(btnMasuk, masukLp);

        Button btnDaftar = new Button(target);
        btnDaftar.setText("Daftar Akun");
        btnDaftar.setAllCaps(false);
        btnDaftar.setTypeface(Typeface.DEFAULT_BOLD);
        AaaSolusiGate tabRegListener = new AaaSolusiGate();
        tabRegListener.btnAction = ACTION_TAB_REGISTER;
        tabRegListener.activity = target;
        btnDaftar.setOnClickListener(tabRegListener);
        tabDaftarBtn = btnDaftar;
        tabBox.addView(btnDaftar, new LinearLayout.LayoutParams(0, dp(target, 48), 1f));

        LinearLayout.LayoutParams tabRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        tabRowLp.bottomMargin = dp(target, 12);
        card.addView(tabBox, tabRowLp);

        boolean enabled = !this.isMaint;
        EditText etEmail = createStyledInput(target, "nama@gmail.com",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, textColor, enabled);
        emailInput = etEmail;
        card.addView(etEmail, inputLayoutParams(target));

        EditText etPass = createStyledInput(target, "Password (min. 6 karakter)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, textColor, enabled);
        passInput = etPass;
        card.addView(etPass, inputLayoutParams(target));

        EditText etConfirm = createStyledInput(target, "Ulangi password baru",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, textColor, enabled);
        etConfirm.setVisibility(View.GONE);
        passConfirmInput = etConfirm;
        card.addView(etConfirm, inputLayoutParams(target));

        styleEmailTabs();
    }

    private EditText createStyledInput(Activity target, String hint, int inputType, int textColor, boolean enabled) {
        EditText et = new EditText(target);
        et.setHint(hint);
        et.setHintTextColor(0xFF94A3B8);
        et.setTextColor(textColor);
        et.setInputType(inputType);
        et.setSingleLine(true);
        et.setMinimumHeight(dp(target, 48));
        et.setEnabled(enabled);
        int pad = dp(target, 14);
        et.setPadding(pad, pad, pad, pad);
        et.setBackground(makeBox(emailBoxBg, emailBorder, dp(target, 1), emailBoxR));
        return et;
    }

    private static LinearLayout.LayoutParams inputLayoutParams(Activity target) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = dp(target, 10);
        return lp;
    }

    private void populateUpdateCard(Activity target, LinearLayout card, Palette p) {
        if (this.updForce) {
            TextView warn = new TextView(target);
            warn.setText("Versi ini wajib diperbarui untuk terus menggunakan aplikasi.");
            warn.setTextSize(12f);
            warn.setTextColor(0xFFFB7185);
            warn.setPadding(dp(target, 12), dp(target, 10), dp(target, 12), dp(target, 10));
            warn.setBackground(makeBox(0x28F43F5E, 0x88F43F5E, dp(target, 1), rDp(target, 12, 22)));
            LinearLayout.LayoutParams warnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            warnLp.bottomMargin = dp(target, 12);
            card.addView(warn, warnLp);
        }

        TextView heading = new TextView(target);
        heading.setText("Yang Baru di Versi Ini");
        heading.setTextSize(12.5f);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setTextColor(p.accent);
        LinearLayout.LayoutParams headLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        headLp.bottomMargin = dp(target, 8);
        card.addView(heading, headLp);

        String changelog = this.upd.optString("changelog", "").trim();
        if (changelog.isEmpty()) {
            changelog = "\u2022 Peningkatan performa & stabilitas aplikasi\n\u2022 Perbaikan bug dan keamanan terbaru";
        }
        TextView logTv = new TextView(target);
        logTv.setText(changelog);
        logTv.setTextSize(13f);
        logTv.setTextColor(p.textColor);
        logTv.setLineSpacing(dp(target, 3), 1f);
        logTv.setPadding(dp(target, 14), dp(target, 12), dp(target, 14), dp(target, 12));
        logTv.setBackground(makeBox(p.boxBg, p.border, dp(target, 1), rDp(target, 14, 22)));
        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        logLp.bottomMargin = dp(target, 16);
        card.addView(logTv, logLp);

        ProgressBar pb = buildLoadingBar(target);
        this.loadBar = pb;
        card.addView(pb);

        Button downloadBtn = new Button(target);
        downloadBtn.setText("Unduh Update Sekarang");
        downloadBtn.setTextColor(0xFFFFFFFF);
        downloadBtn.setTypeface(Typeface.DEFAULT_BOLD);
        downloadBtn.setTextSize(14.5f);
        downloadBtn.setAllCaps(false);
        downloadBtn.setBackground(makeGrad(p.gradStart, p.gradEnd, rDp(target, 14, 26)));
        AaaSolusiGate dlListener = new AaaSolusiGate();
        dlListener.btnAction = ACTION_DOWNLOAD_UPDATE;
        dlListener.activity = target;
        dlListener.cardView = card;
        dlListener.loadBar = pb;
        dlListener.updUrl = this.updUrl;
        downloadBtn.setOnClickListener(dlListener);
        LinearLayout.LayoutParams dlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(target, 52)
        );
        if (!this.updForce) dlLp.bottomMargin = dp(target, 10);
        card.addView(downloadBtn, dlLp);

        if (!this.updForce) {
            Button laterBtn = new Button(target);
            laterBtn.setText("Nanti Saja");
            laterBtn.setTextColor(p.textColor);
            laterBtn.setTypeface(Typeface.DEFAULT_BOLD);
            laterBtn.setTextSize(13f);
            laterBtn.setAllCaps(false);
            laterBtn.setBackground(makeBox(p.boxBg, p.border, dp(target, 1), rDp(target, 12, 24)));
            AaaSolusiGate laterListener = new AaaSolusiGate();
            laterListener.btnAction = ACTION_UPDATE_LATER;
            laterListener.activity = target;
            laterBtn.setOnClickListener(laterListener);
            card.addView(laterBtn, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(target, 48)
            ));
        }
    }

    private static void styleEmailTabs() {
        if (tabMasukBtn != null) {
            if (authTab == 0) {
                tabMasukBtn.setTextColor(0xFFFFFFFF);
                tabMasukBtn.setBackground(makeBox(emailAccent, 0, 0, emailChipR));
            } else {
                tabMasukBtn.setTextColor(emailMuted);
                tabMasukBtn.setBackground(makeBox(0, 0, 0, emailChipR));
            }
        }
        if (tabDaftarBtn != null) {
            if (authTab == 1) {
                tabDaftarBtn.setTextColor(0xFFFFFFFF);
                tabDaftarBtn.setBackground(makeBox(emailAccent, 0, 0, emailChipR));
            } else {
                tabDaftarBtn.setTextColor(emailMuted);
                tabDaftarBtn.setBackground(makeBox(0, 0, 0, emailChipR));
            }
        }
        if (passConfirmInput != null) {
            passConfirmInput.setVisibility(authTab == 1 ? View.VISIBLE : View.GONE);
        }
        if (mainLoginBtn != null) {
            mainLoginBtn.setText(authTab == 1 ? "Daftar Akun" : (emailBtnLabel == null ? "Masuk" : emailBtnLabel));
        }
    }

    private static void setEmailInputsEnabled(boolean enabled) {
        if (emailInput != null) emailInput.setEnabled(enabled);
        if (passInput != null) passInput.setEnabled(enabled);
        if (passConfirmInput != null) passConfirmInput.setEnabled(enabled);
        if (mainLoginBtn != null) mainLoginBtn.setEnabled(enabled);
    }

    private static void showBannerMsg(TextView tv, Context context, String message, boolean isWarning) {
        if (tv == null) return;
        tv.setText(message);
        int textColor = isWarning ? 0xFFF59E0B : 0xFFFB7185;
        int fill = isWarning ? 0x28F59E0B : 0x28F43F5E;
        int stroke = isWarning ? 0x88F59E0B : 0x88F43F5E;
        int radius = emailBoxR > 0 ? emailBoxR : dp(context, 12);
        tv.setTextColor(textColor);
        tv.setBackground(makeBox(fill, stroke, dp(context, 1), radius));
        tv.setVisibility(View.VISIBLE);
        playPopIn(tv);
    }

    private static void showSuccessBanner(TextView tv, Context context) {
        if (tv == null) return;
        tv.setText("\u2713 Lisensi aktif! Membuka aplikasi...");
        tv.setTextColor(0xFF34D399);
        tv.setBackground(makeBox(0x2810B981, 0xFF10B981, dp(context, 1), dp(context, 12)));
        tv.setVisibility(View.VISIBLE);
        playPopIn(tv);
    }

    private void submitEmailAuth() {
        if (emailInput == null || passInput == null) return;
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.US);
        String pass = passInput.getText().toString();
        if (!isValidGmail(email)) {
            showBannerMsg(mainStatusTv, this.activity, "Gunakan alamat Gmail aktif (@gmail.com).", false);
            playShake(mainCardView);
            return;
        }
        if (pass.length() < 6) {
            showBannerMsg(mainStatusTv, this.activity, "Password minimal 6 karakter.", false);
            playShake(mainCardView);
            return;
        }
        if (authTab == 1) {
            String confirm = passConfirmInput == null ? "" : passConfirmInput.getText().toString();
            if (!pass.equals(confirm)) {
                showBannerMsg(mainStatusTv, this.activity, "Konfirmasi password tidak sama.", false);
                playShake(mainCardView);
                return;
            }
        }
        pendingEmail = email;
        pendingPass = pass;
        isRegAction = authTab == 1;
        setEmailInputsEnabled(false);
        if (mainLoadBar != null) {
            mainLoadBar.setVisibility(View.VISIBLE);
            playPopIn(mainLoadBar);
        }
        this.mode = MODE_EMAIL_SUBMIT;
        new Thread(this).start();
    }

    private void handleEmailUiResult() {
        if (mainLoadBar != null) mainLoadBar.setVisibility(View.GONE);
        String result = this.msg;
        if (isRegAction) {
            setEmailInputsEnabled(true);
            if (result == null) result = "ERR:Gagal mendaftarkan akun.";
            boolean ok = result.startsWith("OK:");
            int sep = result.indexOf(':');
            String clean = sep >= 0 ? result.substring(sep + 1) : result;
            showBannerMsg(mainStatusTv, this.activity, clean, ok);
            if (!ok) playShake(mainCardView);
            return;
        }
        if (result == null) {
            this.activity.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_EMAIL_SAVED, pendingEmail)
                    .putString(KEY_EMAIL_HASH, pendingHash)
                    .apply();
            isLocked = false;
            lastMsg = null;
            showSuccessBanner(mainStatusTv, this.activity);
            if (mainLoginBtn != null) {
                mainLoginBtn.setText("\u2713 Berhasil");
                mainLoginBtn.setEnabled(false);
                playPopIn(mainLoginBtn);
            }
            startWatchdog(this.activity);
            scheduleDismiss();
            return;
        }
        if (ERR_NETWORK.equals(result)) {
            result = "Koneksi internet bermasalah. Coba beberapa saat lagi.";
        }
        setEmailInputsEnabled(true);
        boolean isPending = result.toLowerCase(Locale.US).contains("menunggu persetujuan");
        showBannerMsg(mainStatusTv, this.activity, result, isPending);
        if (!isPending) playShake(mainCardView);
    }

    private void scheduleDismiss() {
        if (mainHandler != null) {
            AaaSolusiGate dismiss = new AaaSolusiGate();
            dismiss.mode = MODE_DISMISS;
            mainHandler.postDelayed(dismiss, 800L);
        } else {
            safeDismiss();
        }
    }

    // ---------------------------------------------------------
    // Runnable dispatch
    // ---------------------------------------------------------

    @Override
    public void run() {
        switch (this.mode) {
            case MODE_CHECK:
                runStartupCheck();
                break;
            case MODE_SHOW_LOGIN:
                runWhenWindowReady(getActiveActivity(this.activity), this::showFullScreenUi);
                break;
            case MODE_VALIDATE_KEY:
                this.msg = validateLicense(this.activity, this.keyStr, this.hwidStr);
                this.mode = MODE_KEY_RESULT;
                this.activity.runOnUiThread(this);
                break;
            case MODE_KEY_RESULT:
                handleKeyUiResult();
                break;
            case MODE_DISMISS:
                safeDismiss();
                break;
            case MODE_WATCHDOG: {
                Activity ref = actRef == null ? null : actRef.get();
                if (isDead(ref)) {
                    startWatchdog(null);
                } else {
                    init(ref);
                }
                break;
            }
            case MODE_LOAD_LOGO:
                loadRemoteLogo();
                break;
            case MODE_SET_LOGO:
                if (this.logoImg != null && this.logoBmp != null) {
                    this.logoImg.setImageBitmap(this.logoBmp);
                }
                break;
            case MODE_SHOW_UPDATE:
                runWhenWindowReady(getActiveActivity(this.activity), this::showUpdateDialogUi);
                break;
            case MODE_SHOW_LOADING:
                runWhenWindowReady(getActiveActivity(this.activity), () -> showLoadingUi(this.activity));
                break;
            case MODE_EMAIL_SUBMIT:
                this.msg = isRegAction
                        ? registerEmailUser(pendingEmail, pendingPass, this.hwidStr)
                        : validateEmailUser(this.activity, pendingEmail, pendingPass, null, this.hwidStr);
                this.mode = MODE_EMAIL_RESULT;
                this.activity.runOnUiThread(this);
                break;
            case MODE_EMAIL_RESULT:
                handleEmailUiResult();
                break;
            default:
                break;
        }
    }

    private void runStartupCheck() {
        Activity target = getActiveActivity(this.activity);
        if (target == null) return;

        JSONObject cfgObj = fetchJson(getConfigUrl());
        if (cfgObj == null) {
            cfgObj = lastCfg != null ? lastCfg : new JSONObject();
        }
        JSONObject updObj = fetchJson(getUpdateUrl());
        if (updObj == null) {
            updObj = new JSONObject();
        }

        if (updObj.optBoolean("maintenanceEnabled", false)) {
            String maintMsg = updObj.optString(
                    "maintenanceMessage",
                    "Server sedang perbaikan. Coba lagi nanti."
            );
            enqueueShowLogin(target, cfgObj, updObj, maintMsg, true);
            return;
        }

        if (!this.skipUpd) {
            int currentCode = getVersionCode(target);
            int targetCode = updObj.optInt("versionCode", updObj.optInt("build", 0));
            boolean updEnabled = updObj.optBoolean("isEnabled", updObj.optBoolean("enabled", false));
            if (updEnabled && targetCode > currentCode) {
                int minCode = updObj.optInt("minVersionCode", 1);
                boolean force = updObj.optBoolean("isForceUpdate", false) || currentCode < minCode;
                loadingPending = false;
                uiGeneration++;
                lastCfg = cfgObj;
                lastUpd = updObj;
                AaaSolusiGate updUi = new AaaSolusiGate();
                updUi.mode = MODE_SHOW_UPDATE;
                updUi.activity = target;
                updUi.cfg = cfgObj;
                updUi.upd = updObj;
                updUi.updForce = force;
                target.runOnUiThread(updUi);
                return;
            }
        }

        SharedPreferences gatePrefs = target.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        if (isEmailMethod(cfgObj)) {
            String savedEmail = gatePrefs.getString(KEY_EMAIL_SAVED, "");
            String savedHash = gatePrefs.getString(KEY_EMAIL_HASH, "");
            if (savedEmail != null && !savedEmail.isEmpty() && savedHash != null && !savedHash.isEmpty()) {
                String err = validateEmailUser(target, savedEmail, null, savedHash, getHwid(target));
                if (err == null || ERR_NETWORK.equals(err)) {
                    unlockApp(target, cfgObj, updObj);
                    return;
                }
                clearSavedEmail(target);
                enqueueShowLogin(target, cfgObj, updObj, err, false);
                return;
            }
            enqueueShowLogin(target, cfgObj, updObj, null, false);
            return;
        }

        if (!cfgObj.optBoolean("licenseEnabled", true)) {
            unlockApp(target, cfgObj, updObj);
            return;
        }

        String savedKey = gatePrefs.getString(KEY_SAVED, "");
        if (savedKey == null || savedKey.isEmpty()) {
            // Migrate existing Aksya Kasir Pro saved license seamlessly
            SharedPreferences aksyaPrefs = target.getSharedPreferences(AKSYA_PREF, Context.MODE_PRIVATE);
            String existingSync = aksyaPrefs.getString(AKSYA_KEY_SYNC, "");
            if (existingSync == null || existingSync.trim().isEmpty()) {
                existingSync = aksyaPrefs.getString(AKSYA_KEY_DISPLAY, "");
            }
            if (existingSync != null && !existingSync.trim().isEmpty()) {
                savedKey = existingSync.trim();
            }
        }

        if (savedKey != null && !savedKey.isEmpty()) {
            String hwid = getHwid(target);
            String err = validateLicense(target, savedKey, hwid);
            if (err == null || ERR_NETWORK.equals(err)) {
                if (err == null) {
                    gatePrefs.edit().putString(KEY_SAVED, savedKey).apply();
                    syncLicenseToAppPrefs(target, savedKey, this.resolvedCloudKey, hwid, this.resolvedExpiry);
                }
                unlockApp(target, cfgObj, updObj);
                return;
            }
            clearSavedKey(target);
            enqueueShowLogin(target, cfgObj, updObj, err, false);
            return;
        }

        enqueueShowLogin(target, cfgObj, updObj, null, false);
    }

    private void unlockApp(Activity target, JSONObject cfgObj, JSONObject updObj) {
        loadingPending = false;
        uiGeneration++;
        isLocked = false;
        lastCfg = cfgObj;
        lastUpd = updObj;
        startWatchdog(target);
        AaaSolusiGate dismiss = new AaaSolusiGate();
        dismiss.mode = MODE_DISMISS;
        target.runOnUiThread(dismiss);
    }

    private void handleKeyUiResult() {
        if (this.loadBar != null) this.loadBar.setVisibility(View.GONE);
        if (this.msg == null) {
            this.activity.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_SAVED, this.keyStr)
                    .apply();
            syncLicenseToAppPrefs(
                    this.activity,
                    this.keyStr,
                    this.resolvedCloudKey,
                    this.hwidStr,
                    this.resolvedExpiry
            );
            isLocked = false;
            lastMsg = null;
            showSuccessBanner(this.statusTv, this.activity);
            if (this.loginBtn != null) {
                this.loginBtn.setText("\u2713 Berhasil");
                this.loginBtn.setEnabled(false);
                playPopIn(this.loginBtn);
            }
            startWatchdog(this.activity);
            scheduleDismiss();
            return;
        }
        if (this.loginBtn != null) {
            this.loginBtn.setEnabled(true);
            this.loginBtn.setText(this.btnText);
        }
        if (this.keyInput != null) this.keyInput.setEnabled(true);
        String display = ERR_NETWORK.equals(this.msg)
                ? "Koneksi internet bermasalah. Coba beberapa saat lagi."
                : this.msg;
        showBannerMsg(this.statusTv, this.activity, display, false);
        playShake(this.cardView);
    }

    private void loadRemoteLogo() {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(this.logoUrl).openConnection();
            conn.setConnectTimeout(8_000);
            conn.setReadTimeout(8_000);
            try (InputStream is = conn.getInputStream()) {
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp != null) {
                    this.logoBmp = bmp;
                    this.mode = MODE_SET_LOGO;
                    this.activity.runOnUiThread(this);
                }
            }
        } catch (Exception ignored) {
        }
    }

    // ---------------------------------------------------------
    // Click & Lifecycle handlers
    // ---------------------------------------------------------

    @Override
    public void onClick(View view) {
        switch (this.btnAction) {
            case ACTION_LOGIN_SUBMIT:
                if (isEmailMode) {
                    submitEmailAuth();
                    return;
                }
                String key = this.keyInput == null ? "" : this.keyInput.getText().toString().trim();
                if (key.isEmpty()) {
                    showBannerMsg(this.statusTv, this.activity, "License key wajib diisi.", false);
                    playShake(this.cardView);
                    return;
                }
                this.keyStr = key;
                if (this.keyInput != null) this.keyInput.setEnabled(false);
                if (this.loginBtn != null) {
                    this.loginBtn.setEnabled(false);
                    this.loginBtn.setText("Memeriksa...");
                }
                if (this.loadBar != null) {
                    this.loadBar.setVisibility(View.VISIBLE);
                    playPopIn(this.loadBar);
                }
                this.mode = MODE_VALIDATE_KEY;
                new Thread(this).start();
                break;

            case ACTION_COPY_HWID: {
                ClipboardManager cm = (ClipboardManager)
                        this.activity.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("HWID", this.hwidStr));
                    Toast.makeText(this.activity, "HWID disalin", Toast.LENGTH_SHORT).show();
                }
                break;
            }

            case ACTION_BUY_KEY:
                openHttpsUrl(this.adminUrl, false);
                break;

            case ACTION_CHECK_UPDATE:
                if (this.loadBar != null) {
                    this.loadBar.setVisibility(View.VISIBLE);
                    playPopIn(this.loadBar);
                }
                if (this.updBtn != null) {
                    this.updBtn.setEnabled(false);
                    this.updBtn.setText("Memeriksa...");
                }
                initInternal(this.activity, false, true);
                break;

            case ACTION_DOWNLOAD_UPDATE:
                if (this.updUrl != null && this.updUrl.startsWith("https://")) {
                    if (this.loadBar != null) {
                        this.loadBar.setVisibility(View.VISIBLE);
                        playPopIn(this.loadBar);
                    }
                    openHttpsUrl(this.updUrl, true);
                } else {
                    playShake(this.cardView);
                    Toast.makeText(
                            this.activity,
                            "Link download tidak valid (harus HTTPS)",
                            Toast.LENGTH_SHORT
                    ).show();
                }
                break;

            case ACTION_UPDATE_LATER:
                safeDismiss();
                initInternal(this.activity, true, true);
                break;

            case ACTION_TAB_LOGIN:
                authTab = 0;
                styleEmailTabs();
                break;

            case ACTION_TAB_REGISTER:
                authTab = 1;
                styleEmailTabs();
                break;

            default:
                break;
        }
    }

    private void openHttpsUrl(String url, boolean toastOnError) {
        if (url == null || !url.startsWith("https://")) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            this.activity.startActivity(intent);
        } catch (Exception e) {
            if (toastOnError) {
                Toast.makeText(this.activity, "Gagal membuka browser", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which == DialogInterface.BUTTON_POSITIVE) {
            openHttpsUrl(this.updUrl, false);
        } else if (which == DialogInterface.BUTTON_NEGATIVE) {
            initInternal(this.activity, true);
        }
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
    }

    @Override
    public void onActivityResumed(Activity activity) {
        if (isDead(activity)) return;
        actRef = new WeakReference<>(activity);
        if (isLocked) {
            Dialog d = activeDialog;
            if (d == null || !d.isShowing() || d.getOwnerActivity() != activity) {
                enqueueShowLogin(activity, lastCfg, lastUpd, lastMsg, lastMaint);
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastCheckMs >= MIN_RESUME_CHECK_MS) {
            init(activity);
        }
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
    }
}
