# ==============================================================================
# SNIPPET SMALI UNTUK MEMANGGIL INTERFACE LOGIN / LISENSI
# ==============================================================================
# Tempelkan kode ini di dalam method onCreate() pada MainActivity.smali atau SplashActivity.smali
# Tepat setelah baris: invoke-super {p0, p1}, L.../Activity;->onCreate(Landroid/os/Bundle;)V
# ==============================================================================

# --- OPSI 1: MENGGUNAKAN LicenseHook (Paling Praktis & Aman) ---
# Tambahkan 1 register tambahan pada .locals (misal jika .locals 2 ubah jadi .locals 3)

    invoke-static {p0}, Lcom/example/util/LicenseHook;->checkLicense(Landroid/app/Activity;)Z

    move-result v0

    if-nez v0, :cond_license_passed

    return-void

    :cond_license_passed


# ==============================================================================
# --- OPSI 2: DIRECT INTENT (Tanpa class helper, langsung panggil Activity) ---
# ==============================================================================

    # 1. Cek apakah lisensi sudah aktif di SharedPreferences
    invoke-static {p0}, Lcom/example/util/LicenseManager;->isLicensed(Landroid/content/Context;)Z

    move-result v0

    if-nez v0, :cond_license_ok

    # 2. Jika belum aktif, buat Intent ke LicenseAuthActivity
    new-instance v1, Landroid/content/Intent;

    const-class v2, Lcom/example/ui/LicenseAuthActivity;

    invoke-direct {v1, p0, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    # 3. Jalankan activity lisensi login
    invoke-virtual {p0, v1}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V

    # 4. Hentikan activity target agar user tidak bisa bypass
    invoke-virtual {p0}, Landroid/app/Activity;->finish()V

    # 5. Hentikan eksekusi onCreate saat ini
    return-void

    :cond_license_ok
