package com.aaasolusi.gate;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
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
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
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
 * ALL-IN-ONE GATE (1 File Java, zero Kotlin/third-party deps):
 * Maintenance + Auto-Update + Full-Screen Login Dual Mode (LICENSE_KEY & EMAIL_PASSWORD /email_users)
 * + Auto-Logo fallback (ikon asli aplikasi) + Auto-Lock Real-Time di SELURUH Activity via
 * ActivityLifecycleCallbacks + Watchdog 30 detik.
 *
 * Cukup panggil 1x di SplashActivity / MainActivity:
 *   AaaSolusiGate.init(this);
 *
 * Kompatibel penuh dengan database Aksya Kasir Pro:
 *   - /config.json, /app_update.json, /email_users/{id}.json
 *   - Pencarian lisensi case-insensitive di /keys dan /licenses
 *   - Sinkronisasi status lisensi terverifikasi ke aksya_license_prefs
 *   - Penundaan dialog sampai window siap (mencegah timeout SurfaceSyncGroup saat cold launch)
 */
public class AaaSolusiGate {
    private static final String BASE_URL =
            "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app";
    private static final String PREF = "aaasolusi_gate_pref";
    private static final String KEY_SAVED = "saved_license_key";
    private static final String KEY_EMAIL_SAVED = "saved_email_user";
    private static final String KEY_EMAIL_HASH = "saved_email_hash";

    // App license SharedPreferences kept in sync for SettingsScreen & LicenseHook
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

    private static final String THEME_AKSYA_TEAL = "AKSYA_TEAL";

    private static Dialog activeDialog;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static Runnable watchRunnable;
    private static WeakReference<Activity> activityRef;
    private static boolean lifecycleBound = false;
    private static boolean isLocked = false;
    private static volatile int uiGeneration = 0;
    private static volatile boolean loadingPending = false;
    private static long lastCheckMs = 0L;
    private static JSONObject lastCfg = new JSONObject();
    private static JSONObject lastUpd = new JSONObject();
    private static String lastMsg = null;
    private static boolean lastMaint = false;

    private static final class GateTheme {
        final boolean light;
        final boolean isGlass;
        final int bgTop;
        final int bgBot;
        final int cardBg;
        final int boxBg;
        final int border;
        final int textCol;
        final int mutedCol;
        final int accent;
        final int btnStart;
        final int btnEnd;
        final float cardRadius;
        final float boxRadius;
        final float btnRadius;
        final float secRadius;
        final float chipRadius;

        GateTheme(
                boolean light,
                boolean isGlass,
                int bgTop,
                int bgBot,
                int cardBg,
                int boxBg,
                int border,
                int textCol,
                int mutedCol,
                int accent,
                int btnStart,
                int btnEnd,
                float d
        ) {
            this.light = light;
            this.isGlass = isGlass;
            this.bgTop = bgTop;
            this.bgBot = bgBot;
            this.cardBg = cardBg;
            this.boxBg = boxBg;
            this.border = border;
            this.textCol = textCol;
            this.mutedCol = mutedCol;
            this.accent = accent;
            this.btnStart = btnStart;
            this.btnEnd = btnEnd;
            this.cardRadius = (isGlass ? 30 : 24) * d;
            this.boxRadius = (isGlass ? 22 : 14) * d;
            this.btnRadius = (isGlass ? 26 : 14) * d;
            this.secRadius = (isGlass ? 24 : 12) * d;
            this.chipRadius = (isGlass ? 20 : 12) * d;
        }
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

    private static final class LicenseCheckResult {
        final String error;
        final String cloudKey;
        final String expiry;

        LicenseCheckResult(String error, String cloudKey, String expiry) {
            this.error = error;
            this.cloudKey = cloudKey;
            this.expiry = expiry;
        }
    }

    private static final Application.ActivityLifecycleCallbacks lifecycleCallbacks =
            new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityCreated(Activity a, Bundle b) {}
                @Override public void onActivityStarted(Activity a) {}

                @Override
                public void onActivityResumed(Activity a) {
                    if (isDead(a)) return;
                    activityRef = new WeakReference<>(a);
                    if (isLocked) {
                        if (activeDialog == null || !activeDialog.isShowing()
                                || activeDialog.getOwnerActivity() != a) {
                            runWhenWindowReady(a, () -> {
                                if (isLocked && !isDead(a)) {
                                    showFullScreenLogin(a, lastCfg, lastUpd, lastMsg, lastMaint);
                                }
                            });
                        }
                        return;
                    }
                    if (System.currentTimeMillis() - lastCheckMs >= MIN_RESUME_CHECK_MS) {
                        initInternal(a, false);
                    }
                }

                @Override public void onActivityPaused(Activity a) {}
                @Override public void onActivityStopped(Activity a) {}
                @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                @Override public void onActivityDestroyed(Activity a) {}
            };

    // ---------------------------------------------------------
    // Public API (preserved Smali & app helper signatures)
    // ---------------------------------------------------------

    public static void init(final Activity activity) {
        initInternal(activity, !lifecycleBound);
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
        if (watchRunnable != null) {
            mainHandler.removeCallbacks(watchRunnable);
            watchRunnable = null;
        }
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
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String h = Integer.toHexString(b & 0xFF);
                if (h.length() == 1) sb.append('0');
                sb.append(h);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String emailToId(String email) {
        return emailToUserId(email);
    }

    // ---------------------------------------------------------
    // Core check flow & window-ready safety guards
    // ---------------------------------------------------------

    private static void initInternal(final Activity activity, boolean showLoader) {
        if (activity == null) return;
        bindLifecycle(activity);
        activityRef = new WeakReference<>(activity);
        lastCheckMs = System.currentTimeMillis();

        if (showLoader && !isDead(activity)) {
            final int gen = ++uiGeneration;
            loadingPending = true;
            runWhenWindowReady(activity, () -> {
                if (loadingPending && gen == uiGeneration && !isDead(activity)) {
                    showLoadingOverlay(activity, "Memeriksa lisensi & update...");
                }
            });
        }

        new Thread(() -> {
            JSONObject cfg = fetchJson(BASE_URL + "/config.json");
            JSONObject upd = fetchJson(BASE_URL + "/app_update.json");
            if (cfg == null) cfg = lastCfg != null ? lastCfg : new JSONObject();
            if (upd == null) upd = new JSONObject();
            lastCfg = cfg;
            lastUpd = upd;

            Activity target = activeActivity(activity);
            if (target == null) return;

            if (upd.optBoolean("maintenanceEnabled", false)) {
                final String msg = upd.optString("maintenanceMessage", "Server sedang perbaikan.");
                lockAndShow(target, cfg, upd, msg, true);
                return;
            }

            int myCode = getVersionCode(target);
            int latestCode = upd.optInt("versionCode", upd.optInt("build", 0));
            int minCode = upd.optInt("minVersionCode", 1);
            boolean updOn = upd.optBoolean("isEnabled", upd.optBoolean("enabled", false));
            boolean force = updOn && latestCode > myCode
                    && (upd.optBoolean("isForceUpdate", false) || myCode < minCode);

            if (updOn && latestCode > myCode) {
                loadingPending = false;
                uiGeneration++;
                final JSONObject fc = cfg;
                final JSONObject fu = upd;
                target.runOnUiThread(() -> {
                    Activity live = activeActivity(target);
                    if (live != null && !isDead(live)) {
                        stopWatchdog();
                        runWhenWindowReady(live, () -> {
                            if (!isDead(live)) {
                                showUpdateDialog(live, fu, force, () -> checkSessionAsync(live, fc, fu));
                            }
                        });
                    }
                });
                return;
            }
            checkSession(target, cfg, upd);
        }).start();
    }

    private static void checkSessionAsync(Activity activity, JSONObject cfg, JSONObject upd) {
        new Thread(() -> checkSession(activity, cfg, upd)).start();
    }

    private static void bindLifecycle(Activity activity) {
        if (lifecycleBound) return;
        Application app = activity.getApplication();
        if (app == null) return;
        app.registerActivityLifecycleCallbacks(lifecycleCallbacks);
        lifecycleBound = true;
    }

    private static Activity activeActivity(Activity fallback) {
        Activity ref = activityRef != null ? activityRef.get() : null;
        if (ref != null && !isDead(ref)) return ref;
        return fallback != null && !isDead(fallback) ? fallback : null;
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

    private static void applySafeStatusBar(Dialog dialog, int bgColor) {
        Window window = dialog.getWindow();
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.setStatusBarColor(bgColor);
        }
    }

    private static void safeDismiss() {
        loadingPending = false;
        uiGeneration++;
        try {
            if (activeDialog != null && activeDialog.isShowing()) {
                activeDialog.dismiss();
            }
        } catch (Exception ignored) {
        }
        activeDialog = null;
    }

    private static void playShake(View target) {
        if (target == null) return;
        ObjectAnimator anim = ObjectAnimator.ofFloat(
                target, "translationX", 0f, -18f, 18f, -12f, 12f, -6f, 6f, 0f
        );
        anim.setDuration(420L);
        anim.start();
    }

    private static void playPopIn(View target) {
        if (target == null) return;
        target.setScaleX(0.82f);
        target.setScaleY(0.82f);
        target.setAlpha(0f);
        target.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(280L)
                .setInterpolator(new OvershootInterpolator(1.25f))
                .start();
    }

    private static void playFadeDismiss(View rootView, Runnable afterDone) {
        if (rootView == null) {
            safeDismiss();
            if (afterDone != null) afterDone.run();
            return;
        }
        rootView.animate()
                .alpha(0f)
                .scaleX(0.96f)
                .scaleY(0.96f)
                .setDuration(220L)
                .withEndAction(() -> {
                    safeDismiss();
                    if (afterDone != null) afterDone.run();
                })
                .start();
    }

    // ---------------------------------------------------------
    // Theme resolver (honors Firebase presets + Aksya Teal default)
    // ---------------------------------------------------------

    private static GateTheme resolveTheme(Activity activity, JSONObject cfg) {
        float d = activity.getResources().getDisplayMetrics().density;
        JSONObject safe = cfg != null ? cfg : new JSONObject();
        String preset = safe.optString("themePreset", THEME_AKSYA_TEAL).trim();
        if (preset.isEmpty()) preset = THEME_AKSYA_TEAL;

        boolean aksyaTeal = THEME_AKSYA_TEAL.equalsIgnoreCase(preset);
        boolean lightClean = "LIGHT_CLEAN".equalsIgnoreCase(preset);
        boolean light = aksyaTeal || lightClean;
        boolean crimson = "CRIMSON_PRO".equalsIgnoreCase(preset);
        boolean emerald = "EMERALD".equalsIgnoreCase(preset);
        boolean isGlass = aksyaTeal
                ? !"CLASSIC".equalsIgnoreCase(safe.optString("uiStyle", "FLOATING_GLASS"))
                : "FLOATING_GLASS".equalsIgnoreCase(safe.optString("uiStyle", "CLASSIC"));

        int bgTop;
        int bgBot;
        int cardBg;
        int boxBg;
        int border;
        int textCol;
        int mutedCol;
        int accent;
        int btnStart;
        int btnEnd;

        if (aksyaTeal) {
            // Harmonized directly with Aksya Kasir Pro frosted capsule teal palette
            bgTop = 0xFFD9F3F1;
            bgBot = 0xFFF3FAFA;
            cardBg = isGlass ? 0xE6FFFFFF : Color.WHITE;
            boxBg = isGlass ? 0xDCE8F6F5 : 0xFFE8F6F5;
            border = isGlass ? 0x33007A7E : 0xFFB2DFDB;
            textCol = 0xFF0F172A;
            mutedCol = 0xFF64748B;
            accent = 0xFF007A7E;
            btnStart = 0xFF004D40;
            btnEnd = 0xFF007A7E;
        } else if (lightClean) {
            bgTop = 0xFFDBEAFE;
            bgBot = 0xFFF1F5F9;
            cardBg = isGlass ? 0xCCFFFFFF : Color.WHITE;
            boxBg = isGlass ? 0xC4F1F5F9 : 0xFFF1F5F9;
            border = isGlass ? 0xE6FFFFFF : 0xFFCBD5E1;
            textCol = 0xFF0F172A;
            mutedCol = 0xFF64748B;
            accent = 0xFF0284C7;
            btnStart = 0xFF2563EB;
            btnEnd = 0xFF0284C7;
        } else if (crimson) {
            bgTop = 0xFF4C111B;
            bgBot = 0xFF0E0A12;
            cardBg = isGlass ? 0xBF141118 : 0xFF141118;
            boxBg = isGlass ? 0xB21E1722 : 0xFF1E1722;
            border = isGlass ? 0x33FFFFFF : 0xFF3E2430;
            textCol = 0xFFF1F5F9;
            mutedCol = 0xFF94A3B8;
            accent = 0xFFFB7185;
            btnStart = 0xFFDC2626;
            btnEnd = 0xFFF43F5E;
        } else if (emerald) {
            bgTop = 0xFF064E3B;
            bgBot = 0xFF080F0E;
            cardBg = isGlass ? 0xBF0E1716 : 0xFF0E1716;
            boxBg = isGlass ? 0xB2142422 : 0xFF142422;
            border = isGlass ? 0x33FFFFFF : 0xFF21423C;
            textCol = 0xFFF1F5F9;
            mutedCol = 0xFF94A3B8;
            accent = 0xFF34D399;
            btnStart = 0xFF007A7E;
            btnEnd = 0xFF10B981;
        } else {
            bgTop = 0xFF12284A;
            bgBot = 0xFF070C16;
            cardBg = isGlass ? 0xBF111827 : 0xFF111827;
            boxBg = isGlass ? 0xB20B1120 : 0xFF0B1120;
            border = isGlass ? 0x33FFFFFF : 0xFF24344D;
            textCol = 0xFFF1F5F9;
            mutedCol = 0xFF94A3B8;
            accent = 0xFF22D3EE;
            btnStart = 0xFF2563EB;
            btnEnd = 0xFF0EA5E9;
        }

        return new GateTheme(
                light, isGlass, bgTop, bgBot, cardBg, boxBg, border,
                textCol, mutedCol, accent, btnStart, btnEnd, d
        );
    }

    private static void showLoadingOverlay(Activity activity, String message) {
        if (isDead(activity)) return;
        safeDismiss();
        float d = activity.getResources().getDisplayMetrics().density;
        GateTheme theme = resolveTheme(activity, lastCfg);

        Dialog dialog = new Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        dialog.setCancelable(false);
        dialog.setOwnerActivity(activity);
        activeDialog = dialog;

        FrameLayout root = new FrameLayout(activity);
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{theme.bgTop, theme.bgBot}
        ));
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(makeBox(theme.cardBg, theme.border, (int) Math.max(1, d), theme.cardRadius));
        box.setPadding((int) (28 * d), (int) (26 * d), (int) (28 * d), (int) (26 * d));

        ProgressBar pb = new ProgressBar(activity);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams((int) (42 * d), (int) (42 * d));
        pblp.bottomMargin = (int) (14 * d);
        box.addView(pb, pblp);

        TextView msgTv = new TextView(activity);
        msgTv.setText(message);
        msgTv.setTextSize(14f);
        msgTv.setTypeface(Typeface.DEFAULT_BOLD);
        msgTv.setTextColor(theme.textCol);
        msgTv.setGravity(Gravity.CENTER);
        box.addView(msgTv);

        TextView subTv = new TextView(activity);
        subTv.setText("Mohon tunggu sebentar...");
        subTv.setTextSize(11.5f);
        subTv.setTextColor(theme.mutedCol);
        subTv.setGravity(Gravity.CENTER);
        subTv.setPadding(0, (int) (4 * d), 0, 0);
        box.addView(subTv);

        root.addView(box, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        dialog.setContentView(root);
        applySafeStatusBar(dialog, theme.bgTop);
        if (showDialogSafely(dialog, activity)) {
            box.post(() -> playPopIn(box));
        }
    }

    private static void lockAndShow(
            Activity activity,
            JSONObject cfg,
            JSONObject upd,
            String msg,
            boolean isMaint
    ) {
        loadingPending = false;
        uiGeneration++;
        isLocked = true;
        lastCfg = cfg != null ? cfg : new JSONObject();
        lastUpd = upd != null ? upd : new JSONObject();
        lastMsg = msg;
        lastMaint = isMaint;
        activity.runOnUiThread(() -> {
            Activity live = activeActivity(activity);
            if (live != null && !isDead(live)) {
                stopWatchdog();
                runWhenWindowReady(live, () -> {
                    if (isLocked && !isDead(live)) {
                        showFullScreenLogin(live, lastCfg, lastUpd, lastMsg, lastMaint);
                    }
                });
            }
        });
    }

    private static void startWatchdog(final Activity activity) {
        stopWatchdog();
        if (activity != null && !isDead(activity)) {
            activityRef = new WeakReference<>(activity);
        }
        watchRunnable = new Runnable() {
            @Override
            public void run() {
                final Activity act = activeActivity(null);
                if (act == null) {
                    mainHandler.postDelayed(this, CHECK_INTERVAL_MS);
                    return;
                }
                if (activeDialog != null && activeDialog.isShowing()) {
                    mainHandler.postDelayed(this, CHECK_INTERVAL_MS);
                    return;
                }
                final Runnable self = this;
                new Thread(() -> {
                    JSONObject upd = fetchJson(BASE_URL + "/app_update.json");
                    if (upd == null) upd = new JSONObject();
                    if (upd.optBoolean("maintenanceEnabled", false)) {
                        final JSONObject cfg = safeCfg();
                        final String msg = upd.optString("maintenanceMessage", "Server sedang perbaikan.");
                        lockAndShow(act, cfg, upd, msg, true);
                        return;
                    }
                    int myCode = getVersionCode(act);
                    int latestCode = upd.optInt("versionCode", upd.optInt("build", 0));
                    int minCode = upd.optInt("minVersionCode", 1);
                    boolean updOn = upd.optBoolean("isEnabled", upd.optBoolean("enabled", false));
                    boolean force = updOn && latestCode > myCode
                            && (upd.optBoolean("isForceUpdate", false) || myCode < minCode);
                    if (force) {
                        final JSONObject fu = upd;
                        act.runOnUiThread(() -> {
                            Activity live = activeActivity(act);
                            if (live != null && !isDead(live)) {
                                stopWatchdog();
                                showUpdateDialog(live, fu, true, () -> {});
                            }
                        });
                        return;
                    }

                    final JSONObject cfg = safeCfg();
                    lastCfg = cfg;
                    if (!cfg.optBoolean("licenseEnabled", true)) {
                        lastCheckMs = System.currentTimeMillis();
                        mainHandler.postDelayed(self, CHECK_INTERVAL_MS);
                        return;
                    }

                    SharedPreferences sp = act.getSharedPreferences(PREF, Context.MODE_PRIVATE);
                    boolean emailMode = "EMAIL_PASSWORD".equalsIgnoreCase(
                            cfg.optString("loginMethod", "LICENSE_KEY")
                    );
                    if (emailMode) {
                        String em = sp.getString(KEY_EMAIL_SAVED, "");
                        String sh = sp.getString(KEY_EMAIL_HASH, "");
                        String err = (em.isEmpty() || sh.isEmpty())
                                ? "Sesi login email berakhir. Silakan masuk kembali."
                                : validateEmailUser(act, em, null, sh, getHwid(act));
                        if (ERR_NETWORK.equals(err)) {
                            lastCheckMs = System.currentTimeMillis();
                            mainHandler.postDelayed(self, CHECK_INTERVAL_MS);
                        } else if (err != null) {
                            sp.edit().remove(KEY_EMAIL_SAVED).remove(KEY_EMAIL_HASH).apply();
                            lockAndShow(act, cfg, upd, err, false);
                        } else {
                            lastCheckMs = System.currentTimeMillis();
                            mainHandler.postDelayed(self, CHECK_INTERVAL_MS);
                        }
                    } else {
                        String saved = sp.getString(KEY_SAVED, "");
                        LicenseCheckResult res = saved.isEmpty()
                                ? new LicenseCheckResult("Sesi login berakhir. Silakan masuk kembali.", "", "")
                                : validateLicense(act, saved, getHwid(act));
                        if (ERR_NETWORK.equals(res.error)) {
                            lastCheckMs = System.currentTimeMillis();
                            mainHandler.postDelayed(self, CHECK_INTERVAL_MS);
                        } else if (res.error != null) {
                            sp.edit().remove(KEY_SAVED).apply();
                            clearAppLicenseFlag(act);
                            lockAndShow(act, cfg, upd, res.error, false);
                        } else {
                            syncLicenseToAppPrefs(act, saved, res.cloudKey, getHwid(act), res.expiry);
                            lastCheckMs = System.currentTimeMillis();
                            mainHandler.postDelayed(self, CHECK_INTERVAL_MS);
                        }
                    }
                }).start();
            }
        };
        mainHandler.postDelayed(watchRunnable, CHECK_INTERVAL_MS);
    }

    private static JSONObject safeCfg() {
        JSONObject c = fetchJson(BASE_URL + "/config.json");
        return c != null ? c : (lastCfg != null ? lastCfg : new JSONObject());
    }

    private static void checkSession(Activity activity, JSONObject cfg, JSONObject upd) {
        if (!cfg.optBoolean("licenseEnabled", true)) {
            activity.runOnUiThread(() -> {
                Activity live = activeActivity(activity);
                if (live == null || isDead(live)) return;
                isLocked = false;
                lastMsg = null;
                lastMaint = false;
                safeDismiss();
                startWatchdog(live);
            });
            return;
        }
        SharedPreferences sp = activity.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        boolean emailMode = "EMAIL_PASSWORD".equalsIgnoreCase(
                cfg.optString("loginMethod", "LICENSE_KEY")
        );
        String hwid = getHwid(activity);
        if (emailMode) {
            String em = sp.getString(KEY_EMAIL_SAVED, "");
            String sh = sp.getString(KEY_EMAIL_HASH, "");
            if (em.isEmpty() || sh.isEmpty()) {
                lockAndShow(activity, cfg, upd, null, false);
                return;
            }
            String err = validateEmailUser(activity, em, null, sh, hwid);
            activity.runOnUiThread(() -> {
                Activity live = activeActivity(activity);
                if (live == null || isDead(live)) return;
                if (err == null || ERR_NETWORK.equals(err)) {
                    isLocked = false;
                    lastMsg = null;
                    lastMaint = false;
                    safeDismiss();
                    startWatchdog(live);
                } else {
                    sp.edit().remove(KEY_EMAIL_SAVED).remove(KEY_EMAIL_HASH).apply();
                    lockAndShow(live, cfg, upd, err, false);
                }
            });
            return;
        }
        String saved = sp.getString(KEY_SAVED, "");
        if (saved.isEmpty()) {
            lockAndShow(activity, cfg, upd, null, false);
            return;
        }
        LicenseCheckResult res = validateLicense(activity, saved, hwid);
        activity.runOnUiThread(() -> {
            Activity live = activeActivity(activity);
            if (live == null || isDead(live)) return;
            if (res.error == null || ERR_NETWORK.equals(res.error)) {
                if (res.error == null) {
                    syncLicenseToAppPrefs(live, saved, res.cloudKey, hwid, res.expiry);
                }
                isLocked = false;
                lastMsg = null;
                lastMaint = false;
                safeDismiss();
                startWatchdog(live);
            } else {
                sp.edit().remove(KEY_SAVED).apply();
                clearAppLicenseFlag(live);
                lockAndShow(live, cfg, upd, res.error, false);
            }
        });
    }

    // ---------------------------------------------------------
    // Validation & compatibility helpers
    // ---------------------------------------------------------

    private static void syncLicenseToAppPrefs(
            Context context,
            String displayKey,
            String cloudKey,
            String hwid,
            String expiry
    ) {
        String normalized = displayKey == null ? "" : displayKey.trim().toUpperCase(Locale.ROOT);
        String syncNodeKey = (cloudKey == null || cloudKey.trim().isEmpty())
                ? normalized
                : cloudKey.trim();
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

    private static void clearAppLicenseFlag(Context context) {
        context.getSharedPreferences(AKSYA_PREF, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(AKSYA_KEY_LICENSED, false)
                .apply();
    }

    private static String emailToUserId(String email) {
        String full = sha256Hex(email.trim().toLowerCase(Locale.US));
        return full.length() > 24 ? full.substring(0, 24) : full;
    }

    private static boolean isValidGmail(String email) {
        if (email == null) return false;
        String t = email.trim().toLowerCase(Locale.US);
        if (!t.endsWith("@gmail.com")) return false;
        String local = t.substring(0, t.length() - 10);
        return local.length() >= 3 && local.length() <= 64
                && !local.startsWith(".") && !local.endsWith(".") && !local.contains("..");
    }

    private static String generateSaltHex() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        StringBuilder sb = new StringBuilder(salt.length * 2);
        for (byte b : salt) {
            String h = Integer.toHexString(b & 0xFF);
            if (h.length() == 1) sb.append('0');
            sb.append(h);
        }
        return sb.toString();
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

    private static boolean isDateExpired(String expiryDate, long expiryTimestamp) {
        if ("LIFETIME".equalsIgnoreCase(expiryDate)) return false;
        if (expiryDate != null) {
            String trimmed = expiryDate.trim();
            String[] formats = {"dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd"};
            String[] regexes = {"\\d{2}/\\d{2}/\\d{4}", "\\d{2}-\\d{2}-\\d{4}", "\\d{4}-\\d{2}-\\d{2}"};
            for (int i = 0; i < formats.length; i++) {
                if (trimmed.matches(regexes[i])) {
                    try {
                        Date end = new SimpleDateFormat(formats[i] + " HH:mm:ss", Locale.US)
                                .parse(trimmed + " 23:59:59");
                        if (end != null) return isExpired(end.getTime());
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return isExpired(expiryTimestamp);
    }

    private static String encodePathSegment(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (Exception e) {
            return value;
        }
    }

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

        // Case-insensitive fallback scan across /keys and /licenses
        for (String node : nodes) {
            JSONObject all = fetchJsonStrict(BASE_URL + "/" + node + ".json");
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

    private static String validateEmailUser(
            Context context,
            String email,
            String plainPassword,
            String savedHash,
            String hwid
    ) {
        try {
            String cleanEmail = email.trim().toLowerCase(Locale.US);
            if (!isValidGmail(cleanEmail)) return "Gunakan alamat Gmail aktif (@gmail.com).";
            String userId = emailToUserId(cleanEmail);
            JSONObject data = fetchJsonStrict(BASE_URL + "/email_users/" + userId + ".json");
            if (data == null) return "Akun Gmail belum terdaftar. Silakan pilih tab Daftar.";
            if (data.optBoolean(NET_ERR_FLAG, false)) return ERR_NETWORK;

            String salt = data.optString("passwordSalt", "");
            String storedHash = data.optString("passwordHash", "");
            if (storedHash.isEmpty()) return "Data kredensial akun tidak valid.";
            boolean ok = plainPassword != null
                    ? sha256Hex(salt + ":" + plainPassword).equals(storedHash)
                    : storedHash.equals(savedHash);
            if (!ok) return "Password salah. Silakan periksa kembali.";

            String st = data.optString("status", "PENDING").toUpperCase(Locale.US);
            if (data.optBoolean("isBanned", false) || "BANNED".equals(st) || "SUSPENDED".equals(st)) {
                return "Akun ini sedang diblokir oleh admin.";
            }
            if ("REJECTED".equals(st)) return "Pendaftaran akun ditolak oleh admin.";
            String expStr = data.optString("expiryDate", "").trim();
            if ("PENDING".equals(st) || expStr.isEmpty()) {
                return "Akun masih menunggu persetujuan & masa aktif dari admin.";
            }
            long expMs = data.optLong("expiryTimestamp", 0L);
            if (isDateExpired(expStr, expMs)) {
                return "Masa aktif akun berakhir (" + expStr + ").";
            }

            String legacyHwid = getLegacyFormattedHwid(context);
            String bound = readBoundDevice(data);
            if (!isDeviceMatch(bound, hwid, legacyHwid)) {
                return "Akun sudah terikat di perangkat lain. Minta admin reset HWID.";
            }
            if (bound.isEmpty() || "No Device Bound".equalsIgnoreCase(bound)) {
                JSONObject patch = new JSONObject();
                patch.put("boundDevice", hwid);
                patch.put("hwid", hwid);
                patch.put("deviceModel", Build.MANUFACTURER + " " + Build.MODEL);
                patch.put("lastLogin", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US).format(new Date()));
                patchJson(BASE_URL + "/email_users/" + userId + ".json", patch);
            }
            return null;
        } catch (Exception e) {
            return "Gagal memvalidasi akun email.";
        }
    }

    private static String registerEmailUser(String email, String password, String hwid) {
        try {
            String cleanEmail = email.trim().toLowerCase(Locale.US);
            if (!isValidGmail(cleanEmail)) {
                return "ERR:Wajib menggunakan alamat Gmail aktif (@gmail.com).";
            }
            if (password.length() < 6) {
                return "ERR:Password minimal 6 karakter.";
            }
            String userId = emailToUserId(cleanEmail);
            JSONObject existing = fetchJsonStrict(BASE_URL + "/email_users/" + userId + ".json");
            if (existing != null && existing.optBoolean(NET_ERR_FLAG, false)) {
                return "ERR:Gagal terhubung ke server. Periksa koneksi internet Anda.";
            }
            if (existing != null) {
                return "ERR:Gmail ini sudah terdaftar. Silakan masuk atau tunggu approval admin.";
            }
            String salt = generateSaltHex();
            String hash = sha256Hex(salt + ":" + password);
            JSONObject payload = new JSONObject();
            payload.put("userId", userId);
            payload.put("email", cleanEmail);
            payload.put("passwordSalt", salt);
            payload.put("passwordHash", hash);
            payload.put("status", "PENDING");
            payload.put("expiryDate", "");
            payload.put("expiryTimestamp", 0L);
            payload.put("boundDevice", hwid);
            payload.put("hwid", hwid);
            payload.put("deviceModel", Build.MANUFACTURER + " " + Build.MODEL);
            payload.put("createdAt", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US).format(new Date()));
            payload.put("note", "");
            payload.put("isBanned", false);
            payload.put("active", false);
            boolean ok = putJson(BASE_URL + "/email_users/" + userId + ".json", payload);
            return ok
                    ? "OK:Akun berhasil dibuat! Menunggu admin menyetujui & menentukan masa aktif."
                    : "ERR:Gagal mendaftarkan akun.";
        } catch (Exception e) {
            return "ERR:Gagal mendaftarkan akun.";
        }
    }

    private static LicenseCheckResult validateLicense(Context context, String key, String hwid) {
        try {
            String legacyHwid = getLegacyFormattedHwid(context);
            KeyLookupResult lookup = findKeyInDatabase(key);
            if (lookup.data == null) {
                if (lookup.networkError) return new LicenseCheckResult(ERR_NETWORK, "", "");
                return new LicenseCheckResult("License key tidak ditemukan atau telah dihapus.", "", "");
            }
            JSONObject data = lookup.data;
            String st = data.optString("status", "");
            if (data.optBoolean("isBanned", false)
                    || "BANNED".equalsIgnoreCase(st)
                    || "SUSPENDED".equalsIgnoreCase(st)) {
                return new LicenseCheckResult("Lisensi sedang diblokir sementara oleh admin.", "", "");
            }

            String expStr = data.optString("expiryDate", data.optString("expiry", "")).trim();
            long expMs = data.optLong("expiryTimestamp", data.optLong("expiresAt", 0L));
            if (isDateExpired(expStr, expMs)) {
                String label = expStr.isEmpty() ? "" : " (" + expStr + ")";
                return new LicenseCheckResult("Masa aktif lisensi sudah berakhir" + label + ".", "", "");
            }

            String bound = readBoundDevice(data);
            if (!isDeviceMatch(bound, hwid, legacyHwid)) {
                return new LicenseCheckResult(
                        "Key sudah terikat di perangkat lain. Minta admin reset HWID.", "", ""
                );
            }
            if (bound.isEmpty() || "No Device Bound".equalsIgnoreCase(bound)) {
                JSONObject patch = new JSONObject();
                patch.put("boundDevice", hwid);
                patch.put("hwid", hwid);
                patch.put("deviceModel", Build.MANUFACTURER + " " + Build.MODEL);
                patch.put("lastLogin", new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.US).format(new Date()));
                patchJson(lookup.url, patch);
            }
            return new LicenseCheckResult(null, lookup.cloudKey, expStr);
        } catch (Exception e) {
            return new LicenseCheckResult("Gagal memvalidasi lisensi.", "", "");
        }
    }

    // ---------------------------------------------------------
    // UI helpers & Fullscreen Login / Update Screens
    // ---------------------------------------------------------

    /** Jika logoUrl kosong / gagal dimuat, otomatis tampilkan ikon asli aplikasi pengguna. */
    private static void bindAppLogo(final Activity activity, final ImageView target, final String logoUrl) {
        try {
            target.setImageDrawable(
                    activity.getPackageManager().getApplicationIcon(activity.getPackageName())
            );
        } catch (Exception ignored) {
        }
        if (logoUrl == null || !logoUrl.startsWith("https://")) return;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(logoUrl).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                if (c.getResponseCode() >= 200 && c.getResponseCode() < 300) {
                    InputStream is = c.getInputStream();
                    final Bitmap bmp = BitmapFactory.decodeStream(is);
                    is.close();
                    if (bmp != null) {
                        activity.runOnUiThread(() -> {
                            if (!isDead(activity)) target.setImageBitmap(bmp);
                        });
                    }
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private static GradientDrawable makeBox(int fill, int stroke, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        if (strokePx > 0) gd.setStroke(strokePx, stroke);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    private static void showFullScreenLogin(
            Activity activity,
            JSONObject cfg,
            JSONObject upd,
            String err,
            boolean isMaint
    ) {
        if (isDead(activity)) return;
        safeDismiss();
        float d = activity.getResources().getDisplayMetrics().density;
        GateTheme theme = resolveTheme(activity, cfg);

        Dialog dialog = new Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        dialog.setCancelable(false);
        dialog.setOwnerActivity(activity);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        activeDialog = dialog;

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{theme.bgTop, theme.bgBot}
        ));

        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        int p = (int) (24 * d);
        wrap.setPadding(p, (int) (36 * d), p, p);

        // Auto-Logo (URL HTTPS jika diisi, otomatis ikon asli aplikasi jika kosong)
        FrameLayout logoBox = new FrameLayout(activity);
        logoBox.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), 20 * d));
        int lp = (int) (10 * d);
        logoBox.setPadding(lp, lp, lp, lp);
        ImageView logoImg = new ImageView(activity);
        logoImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logoBox.addView(logoImg, new FrameLayout.LayoutParams(
                (int) (56 * d), (int) (56 * d), Gravity.CENTER
        ));
        bindAppLogo(activity, logoImg, cfg.optString("logoUrl", "").trim());
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams((int) (76 * d), (int) (76 * d));
        logoLp.bottomMargin = (int) (14 * d);
        wrap.addView(logoBox, logoLp);

        // Badge pill
        int badgeColor = isMaint ? 0xFFF43F5E : theme.accent;
        TextView badge = new TextView(activity);
        badge.setText(isMaint ? "MAINTENANCE" : cfg.optString("badgeText", "TERKUNCI"));
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(badgeColor);
        badge.setPadding((int) (14 * d), (int) (5 * d), (int) (14 * d), (int) (5 * d));
        badge.setBackground(makeBox(theme.boxBg, badgeColor, (int) Math.max(1, d), 20 * d));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(-2, -2);
        badgeLp.bottomMargin = (int) (10 * d);
        wrap.addView(badge, badgeLp);

        // Title & Subtitle
        TextView title = new TextView(activity);
        title.setText(cfg.optString("dialogTitle", "Aktivasi Aplikasi"));
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(theme.textCol);
        wrap.addView(title);

        String sub = cfg.optString("dialogSubtitle", "").trim();
        if (!sub.isEmpty()) {
            TextView subTv = new TextView(activity);
            subTv.setText(sub);
            subTv.setTextSize(13f);
            subTv.setGravity(Gravity.CENTER);
            subTv.setTextColor(theme.mutedCol);
            subTv.setPadding(0, (int) (6 * d), 0, 0);
            wrap.addView(subTv);
        }

        // Price Chips
        String pMon = cfg.optString("priceMonthly", "").trim();
        String pLife = cfg.optString("priceLifetime", "").trim();
        if (!pMon.isEmpty() || !pLife.isEmpty()) {
            LinearLayout priceRow = new LinearLayout(activity);
            priceRow.setOrientation(LinearLayout.HORIZONTAL);
            priceRow.setGravity(Gravity.CENTER);
            for (String lbl : new String[]{pMon, pLife}) {
                if (lbl.isEmpty()) continue;
                TextView chip = new TextView(activity);
                chip.setText(lbl);
                chip.setTextSize(11f);
                chip.setTypeface(Typeface.DEFAULT_BOLD);
                chip.setTextColor(theme.accent);
                chip.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
                chip.setBackground(makeBox(theme.boxBg, theme.accent, (int) Math.max(1, d), theme.chipRadius));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
                clp.leftMargin = (int) (4 * d);
                clp.rightMargin = (int) (4 * d);
                priceRow.addView(chip, clp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.topMargin = (int) (12 * d);
            wrap.addView(priceRow, rlp);
        }

        // Main Card
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeBox(theme.cardBg, theme.border, (int) Math.max(1, d), theme.cardRadius));
        if (theme.isGlass && Build.VERSION.SDK_INT >= 21) {
            card.setElevation(10 * d);
        }
        int cp = (int) (20 * d);
        card.setPadding(cp, cp, cp, cp);

        // Error / Maintenance / Success Banner
        TextView status = new TextView(activity);
        status.setTextSize(12f);
        status.setTextColor(isMaint ? 0xFFF59E0B : 0xFFFB7185);
        status.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
        status.setBackground(makeBox(
                isMaint ? 0x28F59E0B : 0x28F43F5E,
                isMaint ? 0x88F59E0B : 0x88F43F5E,
                (int) Math.max(1, d),
                theme.boxRadius
        ));
        status.setVisibility(err != null && !err.isEmpty() ? View.VISIBLE : View.GONE);
        status.setText(err != null ? err : "");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.bottomMargin = (int) (12 * d);
        card.addView(status, slp);

        boolean isEmailMode = "EMAIL_PASSWORD".equalsIgnoreCase(
                cfg.optString("loginMethod", "LICENSE_KEY")
        );
        final int[] authTab = new int[]{0};
        int ep = (int) (14 * d);

        // License Key Input
        EditText keyInput = new EditText(activity);
        keyInput.setHint("Masukkan License Key...");
        keyInput.setHintTextColor(theme.mutedCol);
        keyInput.setTextColor(theme.textCol);
        keyInput.setSingleLine(true);
        keyInput.setEnabled(!isMaint);
        keyInput.setMinHeight((int) (48 * d));
        keyInput.setPadding(ep, ep, ep, ep);
        keyInput.setBackground(makeBox(
                theme.boxBg,
                (err != null && !err.isEmpty() && !isMaint) ? 0xFFF43F5E : theme.border,
                (int) Math.max(1, d),
                theme.boxRadius
        ));

        // Email & Password Inputs
        EditText emailInput = new EditText(activity);
        emailInput.setHint("nama@gmail.com");
        emailInput.setHintTextColor(theme.mutedCol);
        emailInput.setTextColor(theme.textCol);
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setSingleLine(true);
        emailInput.setEnabled(!isMaint);
        emailInput.setMinHeight((int) (48 * d));
        emailInput.setPadding(ep, ep, ep, ep);
        emailInput.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.boxRadius));

        EditText passInput = new EditText(activity);
        passInput.setHint("Password (min. 6 karakter)");
        passInput.setHintTextColor(theme.mutedCol);
        passInput.setTextColor(theme.textCol);
        passInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passInput.setSingleLine(true);
        passInput.setEnabled(!isMaint);
        passInput.setMinHeight((int) (48 * d));
        passInput.setPadding(ep, ep, ep, ep);
        passInput.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.boxRadius));

        EditText passConfirmInput = new EditText(activity);
        passConfirmInput.setHint("Ulangi password baru");
        passConfirmInput.setHintTextColor(theme.mutedCol);
        passConfirmInput.setTextColor(theme.textCol);
        passConfirmInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passConfirmInput.setSingleLine(true);
        passConfirmInput.setEnabled(!isMaint);
        passConfirmInput.setVisibility(View.GONE);
        passConfirmInput.setMinHeight((int) (48 * d));
        passConfirmInput.setPadding(ep, ep, ep, ep);
        passConfirmInput.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.boxRadius));

        final Button[] loginBtnRef = new Button[1];
        if (isEmailMode) {
            LinearLayout tabRow = new LinearLayout(activity);
            tabRow.setOrientation(LinearLayout.HORIZONTAL);
            int tp = (int) (4 * d);
            tabRow.setPadding(tp, tp, tp, tp);
            tabRow.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.chipRadius));

            Button tabMasuk = new Button(activity);
            tabMasuk.setText("Masuk");
            tabMasuk.setAllCaps(false);
            tabMasuk.setTextSize(12.5f);
            tabMasuk.setTypeface(Typeface.DEFAULT_BOLD);

            Button tabDaftar = new Button(activity);
            tabDaftar.setText("Daftar Akun");
            tabDaftar.setAllCaps(false);
            tabDaftar.setTextSize(12.5f);
            tabDaftar.setTypeface(Typeface.DEFAULT_BOLD);

            Runnable styleTabs = () -> {
                tabMasuk.setTextColor(authTab[0] == 0 ? Color.WHITE : theme.mutedCol);
                tabMasuk.setBackground(makeBox(
                        authTab[0] == 0 ? theme.accent : Color.TRANSPARENT,
                        Color.TRANSPARENT, 0, theme.chipRadius
                ));
                tabDaftar.setTextColor(authTab[0] == 1 ? Color.WHITE : theme.mutedCol);
                tabDaftar.setBackground(makeBox(
                        authTab[0] == 1 ? theme.accent : Color.TRANSPARENT,
                        Color.TRANSPARENT, 0, theme.chipRadius
                ));
                passConfirmInput.setVisibility(authTab[0] == 1 ? View.VISIBLE : View.GONE);
                if (loginBtnRef[0] != null) {
                    loginBtnRef[0].setText(
                            authTab[0] == 1 ? "Daftar Akun" : cfg.optString("loginButtonText", "Masuk")
                    );
                }
            };
            tabMasuk.setOnClickListener(v -> {
                authTab[0] = 0;
                styleTabs.run();
            });
            tabDaftar.setOnClickListener(v -> {
                authTab[0] = 1;
                styleTabs.run();
            });
            styleTabs.run();

            LinearLayout.LayoutParams t1lp = new LinearLayout.LayoutParams(0, (int) (48 * d), 1f);
            t1lp.rightMargin = (int) (4 * d);
            tabRow.addView(tabMasuk, t1lp);
            tabRow.addView(tabDaftar, new LinearLayout.LayoutParams(0, (int) (48 * d), 1f));

            LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(-1, -2);
            trlp.bottomMargin = (int) (12 * d);
            card.addView(tabRow, trlp);

            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
            elp.bottomMargin = (int) (10 * d);
            card.addView(emailInput, elp);

            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
            plp.bottomMargin = (int) (10 * d);
            card.addView(passInput, plp);

            LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(-1, -2);
            pclp.bottomMargin = (int) (10 * d);
            card.addView(passConfirmInput, pclp);
        } else {
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
            ilp.bottomMargin = (int) (10 * d);
            card.addView(keyInput, ilp);
        }

        // HWID Box
        final String hwid = getHwid(activity);
        if (cfg.optBoolean("showHwid", true)) {
            TextView hwidTv = new TextView(activity);
            hwidTv.setText("HWID: " + hwid + "  •  Ketuk salin");
            hwidTv.setTextColor(theme.accent);
            hwidTv.setTextSize(11.5f);
            hwidTv.setMinHeight((int) (48 * d));
            hwidTv.setGravity(Gravity.CENTER_VERTICAL);
            int hp = (int) (12 * d);
            hwidTv.setPadding(hp, hp, hp, hp);
            hwidTv.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.boxRadius));
            hwidTv.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("HWID", hwid));
                    playPopIn(hwidTv);
                    Toast.makeText(activity, "HWID disalin", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
            hlp.bottomMargin = (int) (12 * d);
            card.addView(hwidTv, hlp);
        }

        // Inline Loading Indicator Row
        LinearLayout loadRow = new LinearLayout(activity);
        loadRow.setOrientation(LinearLayout.HORIZONTAL);
        loadRow.setGravity(Gravity.CENTER);
        loadRow.setVisibility(View.GONE);
        loadRow.setPadding((int) (8 * d), (int) (6 * d), (int) (8 * d), (int) (8 * d));
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams((int) (22 * d), (int) (22 * d));
        pblp.rightMargin = (int) (8 * d);
        loadRow.addView(new ProgressBar(activity), pblp);
        TextView loadLabel = new TextView(activity);
        loadLabel.setText("Memverifikasi...");
        loadLabel.setTextSize(12f);
        loadLabel.setTextColor(theme.accent);
        loadLabel.setTypeface(Typeface.DEFAULT_BOLD);
        loadRow.addView(loadLabel);
        LinearLayout.LayoutParams lrlp = new LinearLayout.LayoutParams(-1, -2);
        lrlp.bottomMargin = (int) (8 * d);
        card.addView(loadRow, lrlp);

        Button updBtn = new Button(activity);
        updBtn.setText("Cek Update");
        updBtn.setAllCaps(false);
        updBtn.setTextSize(12f);
        updBtn.setTextColor(theme.accent);
        updBtn.setBackground(makeBox(theme.boxBg, theme.accent, (int) Math.max(1, d), theme.secRadius));

        // Gradient Login Button
        Button loginBtn = new Button(activity);
        loginBtnRef[0] = loginBtn;
        loginBtn.setText(cfg.optString("loginButtonText", "Masuk"));
        loginBtn.setAllCaps(false);
        loginBtn.setTypeface(Typeface.DEFAULT_BOLD);
        loginBtn.setTextColor(Color.WHITE);
        loginBtn.setEnabled(!isMaint);
        GradientDrawable bBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{theme.btnStart, theme.btnEnd}
        );
        bBg.setCornerRadius(theme.btnRadius);
        loginBtn.setBackground(bBg);

        int errorTextCol = theme.light ? 0xFFBE123C : 0xFFFB7185;
        int okTextCol = theme.light ? 0xFF047857 : 0xFF34D399;
        int warnTextCol = theme.light ? 0xFFC2410C : 0xFFF59E0B;

        loginBtn.setOnClickListener(v -> {
            if (isEmailMode) {
                String em = emailInput.getText().toString().trim().toLowerCase(Locale.US);
                String pw = passInput.getText().toString();
                String pw2 = passConfirmInput.getText().toString();
                if (!isValidGmail(em)) {
                    showBanner(status, "Gunakan alamat Gmail aktif (@gmail.com).", errorTextCol, 0x28F43F5E, 0x88F43F5E, d, theme.boxRadius);
                    playShake(card);
                    return;
                }
                if (pw.length() < 6) {
                    showBanner(status, "Password minimal 6 karakter.", errorTextCol, 0x28F43F5E, 0x88F43F5E, d, theme.boxRadius);
                    playShake(card);
                    return;
                }
                if (authTab[0] == 1 && !pw.equals(pw2)) {
                    showBanner(status, "Konfirmasi password tidak sama.", errorTextCol, 0x28F43F5E, 0x88F43F5E, d, theme.boxRadius);
                    playShake(card);
                    return;
                }
                loginBtn.setEnabled(false);
                emailInput.setEnabled(false);
                passInput.setEnabled(false);
                passConfirmInput.setEnabled(false);
                updBtn.setEnabled(false);
                final boolean isReg = (authTab[0] == 1);
                loadLabel.setText(isReg ? "Mendaftarkan akun..." : "Memverifikasi akun...");
                loadRow.setVisibility(View.VISIBLE);
                playPopIn(loadRow);
                new Thread(() -> {
                    if (isReg) {
                        String raw = registerEmailUser(em, pw, hwid);
                        final boolean isOk = raw != null && raw.startsWith("OK:");
                        final String msgOut = raw != null
                                ? raw.substring(raw.indexOf(':') + 1)
                                : "Gagal mendaftarkan akun.";
                        activity.runOnUiThread(() -> {
                            if (isDead(activity)) return;
                            loadRow.setVisibility(View.GONE);
                            loginBtn.setEnabled(true);
                            emailInput.setEnabled(true);
                            passInput.setEnabled(true);
                            passConfirmInput.setEnabled(true);
                            updBtn.setEnabled(true);
                            showBanner(
                                    status, msgOut,
                                    isOk ? warnTextCol : errorTextCol,
                                    isOk ? 0x28F59E0B : 0x28F43F5E,
                                    isOk ? 0x88F59E0B : 0x88F43F5E,
                                    d, theme.boxRadius
                            );
                            if (!isOk) playShake(card);
                        });
                    } else {
                        String res = validateEmailUser(activity, em, pw, null, hwid);
                        String savedHash = "";
                        if (res == null) {
                            JSONObject uObj = fetchJson(BASE_URL + "/email_users/" + emailToUserId(em) + ".json");
                            if (uObj != null) savedHash = uObj.optString("passwordHash", "");
                        }
                        final String finalHash = savedHash;
                        activity.runOnUiThread(() -> {
                            if (isDead(activity)) return;
                            loadRow.setVisibility(View.GONE);
                            if (res == null && !finalHash.isEmpty()) {
                                activity.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                                        .putString(KEY_EMAIL_SAVED, em)
                                        .putString(KEY_EMAIL_HASH, finalHash)
                                        .apply();
                                isLocked = false;
                                lastMsg = null;
                                lastMaint = false;
                                showBanner(status, "✓ Akun aktif! Membuka aplikasi...", okTextCol, 0x2810B981, 0xFF10B981, d, theme.boxRadius);
                                GradientDrawable okBg = new GradientDrawable(
                                        GradientDrawable.Orientation.LEFT_RIGHT,
                                        new int[]{0xFF059669, 0xFF10B981}
                                );
                                okBg.setCornerRadius(theme.btnRadius);
                                loginBtn.setBackground(okBg);
                                loginBtn.setText("✓ Berhasil");
                                playPopIn(loginBtn);
                                startWatchdog(activity);
                                mainHandler.postDelayed(() -> playFadeDismiss(scroll, null), 800L);
                            } else {
                                loginBtn.setEnabled(true);
                                emailInput.setEnabled(true);
                                passInput.setEnabled(true);
                                passConfirmInput.setEnabled(true);
                                updBtn.setEnabled(true);
                                String errMsg = ERR_NETWORK.equals(res)
                                        ? "Koneksi internet bermasalah. Coba beberapa saat lagi."
                                        : (res != null ? res : "Gagal login.");
                                boolean isPending = errMsg.toLowerCase(Locale.US).contains("menunggu persetujuan");
                                showBanner(
                                        status, errMsg,
                                        isPending ? warnTextCol : errorTextCol,
                                        isPending ? 0x28F59E0B : 0x28F43F5E,
                                        isPending ? 0x88F59E0B : 0x88F43F5E,
                                        d, theme.boxRadius
                                );
                                if (!isPending) playShake(card);
                            }
                        });
                    }
                }).start();
                return;
            }

            String k = keyInput.getText().toString().trim();
            if (k.isEmpty()) {
                showBanner(status, "License key wajib diisi.", errorTextCol, 0x28F43F5E, 0x88F43F5E, d, theme.boxRadius);
                keyInput.setBackground(makeBox(theme.boxBg, 0xFFF43F5E, (int) Math.max(1, d), theme.boxRadius));
                playShake(card);
                return;
            }
            loginBtn.setEnabled(false);
            keyInput.setEnabled(false);
            updBtn.setEnabled(false);
            loginBtn.setText("Memeriksa...");
            loadLabel.setText("Memverifikasi lisensi...");
            loadRow.setVisibility(View.VISIBLE);
            playPopIn(loadRow);
            new Thread(() -> {
                LicenseCheckResult res = validateLicense(activity, k, hwid);
                activity.runOnUiThread(() -> {
                    if (isDead(activity)) return;
                    loadRow.setVisibility(View.GONE);
                    if (res.error == null) {
                        activity.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                                .edit()
                                .putString(KEY_SAVED, k)
                                .apply();
                        syncLicenseToAppPrefs(activity, k, res.cloudKey, hwid, res.expiry);
                        isLocked = false;
                        lastMsg = null;
                        lastMaint = false;
                        showBanner(status, "✓ Lisensi aktif! Membuka aplikasi...", okTextCol, 0x2810B981, 0xFF10B981, d, theme.boxRadius);
                        keyInput.setBackground(makeBox(theme.boxBg, 0xFF10B981, (int) Math.max(1, d), theme.boxRadius));
                        GradientDrawable okBg = new GradientDrawable(
                                GradientDrawable.Orientation.LEFT_RIGHT,
                                new int[]{0xFF059669, 0xFF10B981}
                        );
                        okBg.setCornerRadius(theme.btnRadius);
                        loginBtn.setBackground(okBg);
                        loginBtn.setText("✓ Berhasil");
                        playPopIn(loginBtn);
                        startWatchdog(activity);
                        mainHandler.postDelayed(() -> playFadeDismiss(scroll, null), 800L);
                    } else {
                        loginBtn.setEnabled(true);
                        keyInput.setEnabled(true);
                        updBtn.setEnabled(true);
                        loginBtn.setText(cfg.optString("loginButtonText", "Masuk"));
                        String msg = ERR_NETWORK.equals(res.error)
                                ? "Koneksi internet bermasalah. Coba beberapa saat lagi."
                                : res.error;
                        showBanner(status, msg, errorTextCol, 0x28F43F5E, 0x88F43F5E, d, theme.boxRadius);
                        keyInput.setBackground(makeBox(theme.boxBg, 0xFFF43F5E, (int) Math.max(1, d), theme.boxRadius));
                        playShake(card);
                    }
                });
            }).start();
        });

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, (int) (52 * d));
        blp.bottomMargin = (int) (10 * d);
        card.addView(loginBtn, blp);

        // Secondary Row: Beli Key + Cek Update
        LinearLayout secRow = new LinearLayout(activity);
        secRow.setOrientation(LinearLayout.HORIZONTAL);
        String adminUrl = cfg.optString("adminUrl", "");
        if (cfg.optBoolean("showGetKey", true) && adminUrl.startsWith("https://")) {
            Button getBtn = new Button(activity);
            getBtn.setText(cfg.optString("getKeyButtonText", "Beli Key"));
            getBtn.setAllCaps(false);
            getBtn.setTextSize(12f);
            getBtn.setTextColor(theme.textCol);
            getBtn.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.secRadius));
            getBtn.setOnClickListener(v -> {
                try {
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(adminUrl)));
                } catch (Exception ignored) {
                    Toast.makeText(activity, "Gagal membuka tautan admin", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, (int) (48 * d), 1f);
            glp.rightMargin = (int) (8 * d);
            secRow.addView(getBtn, glp);
        }
        updBtn.setOnClickListener(v -> {
            updBtn.setEnabled(false);
            loadLabel.setText("Memeriksa pembaruan...");
            loadRow.setVisibility(View.VISIBLE);
            playPopIn(loadRow);
            initInternal(activity, true);
        });
        secRow.addView(updBtn, new LinearLayout.LayoutParams(0, (int) (48 * d), 1f));
        card.addView(secRow);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.topMargin = (int) (20 * d);
        wrap.addView(card, cardLp);

        // Footer
        TextView footer = new TextView(activity);
        footer.setText(cfg.optString("footerText", "Dilindungi Sistem Lisensi"));
        footer.setTextSize(11f);
        footer.setGravity(Gravity.CENTER);
        footer.setTextColor(theme.mutedCol);
        footer.setPadding(0, (int) (16 * d), 0, 0);
        wrap.addView(footer);

        scroll.addView(wrap);
        dialog.setContentView(scroll);
        applySafeStatusBar(dialog, theme.bgTop);
        if (showDialogSafely(dialog, activity)) {
            card.post(() -> {
                playPopIn(card);
                if (err != null && !err.isEmpty()) {
                    playPopIn(status);
                    if (!isMaint) playShake(card);
                }
            });
        }
    }

    private static void showBanner(
            TextView status,
            String text,
            int textColor,
            int bgColor,
            int borderColor,
            float d,
            float radius
    ) {
        status.setText(text);
        status.setTextColor(textColor);
        status.setBackground(makeBox(bgColor, borderColor, (int) Math.max(1, d), radius));
        status.setVisibility(View.VISIBLE);
        playPopIn(status);
    }

    private static void showUpdateDialog(
            Activity activity,
            JSONObject upd,
            boolean force,
            Runnable onLater
    ) {
        if (isDead(activity)) return;
        safeDismiss();
        float d = activity.getResources().getDisplayMetrics().density;
        JSONObject cfg = lastCfg != null ? lastCfg : new JSONObject();
        GateTheme theme = resolveTheme(activity, cfg);
        int btnStart = force ? 0xFFDC2626 : theme.btnStart;
        int btnEnd = force ? 0xFFF43F5E : theme.btnEnd;
        int badgeCol = force ? 0xFFF43F5E : theme.accent;

        String dl = upd.optString("downloadUrl", upd.optString("apkUrl", "")).trim();
        String verName = upd.optString("versionName", "Terbaru").trim();
        if (verName.isEmpty()) verName = "Terbaru";
        int latestCode = upd.optInt("versionCode", upd.optInt("build", 1));
        int myCode = getVersionCode(activity);
        String rawLog = upd.optString("changelog", "").trim();
        String notes = !rawLog.isEmpty()
                ? rawLog
                : "• Peningkatan performa & stabilitas aplikasi\n• Perbaikan bug dan keamanan terbaru";

        Dialog dialog = new Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen);
        dialog.setCancelable(!force);
        dialog.setOwnerActivity(activity);
        activeDialog = dialog;

        ScrollView root = new ScrollView(activity);
        root.setFillViewport(true);
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{theme.bgTop, theme.bgBot}
        ));

        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        int pad = (int) (24 * d);
        wrap.setPadding(pad, (int) (36 * d), pad, pad);

        // Auto-Logo (matches Login screen 76dp rounded box)
        FrameLayout logoBox = new FrameLayout(activity);
        logoBox.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), 20 * d));
        int lp = (int) (10 * d);
        logoBox.setPadding(lp, lp, lp, lp);
        ImageView logoImg = new ImageView(activity);
        logoImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logoBox.addView(logoImg, new FrameLayout.LayoutParams(
                (int) (56 * d), (int) (56 * d), Gravity.CENTER
        ));
        bindAppLogo(activity, logoImg, cfg.optString("logoUrl", "").trim());
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams((int) (76 * d), (int) (76 * d));
        logoLp.bottomMargin = (int) (14 * d);
        wrap.addView(logoBox, logoLp);

        // Status Badge Pill
        TextView badge = new TextView(activity);
        badge.setText(force ? "UPDATE WAJIB" : "UPDATE TERSEDIA");
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(badgeCol);
        badge.setPadding((int) (14 * d), (int) (5 * d), (int) (14 * d), (int) (5 * d));
        badge.setBackground(makeBox(theme.boxBg, badgeCol, (int) Math.max(1, d), 20 * d));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(-2, -2);
        badgeLp.bottomMargin = (int) (10 * d);
        wrap.addView(badge, badgeLp);

        // Title
        TextView title = new TextView(activity);
        title.setText(upd.optString("title", "Update Tersedia"));
        title.setTextSize(23f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(theme.textCol);
        wrap.addView(title);

        // Version Comparison Chips
        LinearLayout verRow = new LinearLayout(activity);
        verRow.setOrientation(LinearLayout.HORIZONTAL);
        verRow.setGravity(Gravity.CENTER);
        TextView verChip = new TextView(activity);
        verChip.setText("Versi " + verName);
        verChip.setTextSize(11.5f);
        verChip.setTypeface(Typeface.DEFAULT_BOLD);
        verChip.setTextColor(theme.textCol);
        verChip.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
        verChip.setBackground(makeBox(theme.cardBg, theme.border, (int) Math.max(1, d), theme.chipRadius));
        LinearLayout.LayoutParams vcLp = new LinearLayout.LayoutParams(-2, -2);
        vcLp.setMarginEnd((int) (8 * d));
        verRow.addView(verChip, vcLp);

        TextView buildChip = new TextView(activity);
        buildChip.setText("Build " + myCode + " → " + latestCode);
        buildChip.setTextSize(11.5f);
        buildChip.setTypeface(Typeface.DEFAULT_BOLD);
        buildChip.setTextColor(theme.accent);
        buildChip.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
        buildChip.setBackground(makeBox(theme.boxBg, theme.accent, (int) Math.max(1, d), theme.chipRadius));
        verRow.addView(buildChip, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout.LayoutParams vrLp = new LinearLayout.LayoutParams(-1, -2);
        vrLp.topMargin = (int) (12 * d);
        wrap.addView(verRow, vrLp);

        // Main Card (matches Login screen glass surface)
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeBox(
                theme.cardBg,
                force ? 0x88F43F5E : theme.border,
                (int) Math.max(1, d),
                theme.cardRadius
        ));
        if (theme.isGlass && Build.VERSION.SDK_INT >= 21) {
            card.setElevation(10 * d);
        }
        int cp = (int) (20 * d);
        card.setPadding(cp, cp, cp, cp);

        if (force) {
            TextView warn = new TextView(activity);
            warn.setText("Versi ini wajib diperbarui untuk terus menggunakan aplikasi.");
            warn.setTextSize(12f);
            warn.setTextColor(theme.light ? 0xFFBE123C : 0xFFFB7185);
            warn.setPadding((int) (12 * d), (int) (10 * d), (int) (12 * d), (int) (10 * d));
            warn.setBackground(makeBox(0x28F43F5E, 0x88F43F5E, (int) Math.max(1, d), theme.boxRadius));
            LinearLayout.LayoutParams wlLp = new LinearLayout.LayoutParams(-1, -2);
            wlLp.bottomMargin = (int) (12 * d);
            card.addView(warn, wlLp);
        }

        TextView logHdr = new TextView(activity);
        logHdr.setText("Yang Baru di Versi Ini");
        logHdr.setTextSize(12.5f);
        logHdr.setTypeface(Typeface.DEFAULT_BOLD);
        logHdr.setTextColor(theme.accent);
        LinearLayout.LayoutParams lhLp = new LinearLayout.LayoutParams(-1, -2);
        lhLp.bottomMargin = (int) (8 * d);
        card.addView(logHdr, lhLp);

        TextView logBox = new TextView(activity);
        logBox.setText(notes);
        logBox.setTextSize(13f);
        logBox.setTextColor(theme.textCol);
        logBox.setLineSpacing(3 * d, 1f);
        logBox.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
        logBox.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.boxRadius));
        LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(-1, -2);
        lbLp.bottomMargin = (int) (16 * d);
        card.addView(logBox, lbLp);

        LinearLayout loadRow = new LinearLayout(activity);
        loadRow.setOrientation(LinearLayout.HORIZONTAL);
        loadRow.setGravity(Gravity.CENTER);
        loadRow.setVisibility(View.GONE);
        loadRow.setPadding((int) (6 * d), (int) (4 * d), (int) (6 * d), (int) (8 * d));
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams((int) (20 * d), (int) (20 * d));
        pbLp.setMarginEnd((int) (8 * d));
        loadRow.addView(new ProgressBar(activity), pbLp);
        TextView loadTv = new TextView(activity);
        loadTv.setText("Membuka tautan unduhan...");
        loadTv.setTextSize(12f);
        loadTv.setTypeface(Typeface.DEFAULT_BOLD);
        loadTv.setTextColor(theme.accent);
        loadRow.addView(loadTv);
        LinearLayout.LayoutParams lrLp = new LinearLayout.LayoutParams(-1, -2);
        lrLp.bottomMargin = (int) (8 * d);
        card.addView(loadRow, lrLp);

        Button dlBtn = new Button(activity);
        dlBtn.setText("Unduh Update Sekarang");
        dlBtn.setAllCaps(false);
        dlBtn.setTextColor(Color.WHITE);
        dlBtn.setTypeface(Typeface.DEFAULT_BOLD);
        dlBtn.setTextSize(14.5f);
        GradientDrawable dlBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{btnStart, btnEnd}
        );
        dlBg.setCornerRadius(theme.btnRadius);
        dlBtn.setBackground(dlBg);
        dlBtn.setOnClickListener(v -> {
            if (!dl.startsWith("https://")) {
                playShake(card);
                Toast.makeText(activity, "Link download tidak valid (harus HTTPS)", Toast.LENGTH_SHORT).show();
                return;
            }
            dlBtn.setEnabled(false);
            dlBtn.setText("Membuka unduhan...");
            loadRow.setVisibility(View.VISIBLE);
            playPopIn(loadRow);
            mainHandler.postDelayed(() -> {
                if (isDead(activity)) return;
                loadRow.setVisibility(View.GONE);
                dlBtn.setEnabled(true);
                dlBtn.setText("Unduh Update Sekarang");
                try {
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(dl)));
                } catch (Exception ignored) {
                    Toast.makeText(activity, "Gagal membuka browser", Toast.LENGTH_SHORT).show();
                }
            }, 380L);
        });
        LinearLayout.LayoutParams dlLp = new LinearLayout.LayoutParams(-1, (int) (52 * d));
        dlLp.bottomMargin = !force ? (int) (10 * d) : 0;
        card.addView(dlBtn, dlLp);

        if (!force) {
            Button laterBtn = new Button(activity);
            laterBtn.setText("Nanti Saja");
            laterBtn.setAllCaps(false);
            laterBtn.setTextColor(theme.textCol);
            laterBtn.setTypeface(Typeface.DEFAULT_BOLD);
            laterBtn.setTextSize(13f);
            laterBtn.setBackground(makeBox(theme.boxBg, theme.border, (int) Math.max(1, d), theme.secRadius));
            laterBtn.setOnClickListener(v -> playFadeDismiss(root, onLater));
            card.addView(laterBtn, new LinearLayout.LayoutParams(-1, (int) (48 * d)));
        }

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.topMargin = (int) (20 * d);
        wrap.addView(card, cardLp);

        TextView footer = new TextView(activity);
        footer.setText(cfg.optString("footerText", "Dilindungi Sistem Lisensi • Pembaruan Resmi"));
        footer.setTextSize(11f);
        footer.setGravity(Gravity.CENTER);
        footer.setTextColor(theme.mutedCol);
        footer.setPadding(0, (int) (16 * d), 0, 0);
        wrap.addView(footer);

        root.addView(wrap);
        dialog.setContentView(root);
        applySafeStatusBar(dialog, theme.bgTop);
        if (showDialogSafely(dialog, activity)) {
            card.post(() -> playPopIn(card));
        }
    }

    // ---------------------------------------------------------
    // System & Networking helpers
    // ---------------------------------------------------------

    private static boolean isDead(Activity a) {
        return a == null || a.isFinishing() || (Build.VERSION.SDK_INT >= 17 && a.isDestroyed());
    }

    private static String getHwid(Context c) {
        String id = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
        return id != null ? id : "UNKNOWN";
    }

    @SuppressWarnings("deprecation")
    private static int getVersionCode(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    private static JSONObject fetchJson(String urlStr) {
        JSONObject res = fetchJsonStrict(urlStr);
        return (res != null && res.optBoolean(NET_ERR_FLAG, false)) ? null : res;
    }

    /** Membedakan server benar-benar mengembalikan null (dihapus) vs gangguan jaringan/timeout/5xx. */
    private static JSONObject fetchJsonStrict(String urlStr) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);
                int code = c.getResponseCode();
                if (code >= 200 && code < 300) {
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8)
                    );
                    StringBuilder sb = new StringBuilder();
                    String l;
                    while ((l = br.readLine()) != null) sb.append(l);
                    br.close();
                    String s = sb.toString().trim();
                    return (!s.isEmpty() && !"null".equals(s)) ? new JSONObject(s) : null;
                }
                if (code == 404) return null;
            } catch (Exception ignored) {
                if (attempt == 0) {
                    try {
                        Thread.sleep(450L);
                    } catch (Exception ignoredSleep) {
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

    private static void patchJson(String urlStr, JSONObject body) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
            c.setRequestMethod("PATCH");
            c.setDoOutput(true);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            c.getResponseCode();
        } catch (Exception ignored) {
        }
    }

    private static boolean putJson(String urlStr, JSONObject body) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
            c.setRequestMethod("PUT");
            c.setDoOutput(true);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            int code = c.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception ignored) {
            return false;
        }
    }
}
