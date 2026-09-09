# Panduan Implementasi & Injeksi Smali Antarmuka Login Lisensi ke Aplikasi Lain

Dokumen ini menjelaskan langkah demi langkah cara memasang interface aktivasi lisensi ke dalam aplikasi Android lain menggunakan metode decompilation (**APKTool**, **MT Manager**, atau **NP Manager**).

---

## 📁 1. Berkas yang Perlu Disalin ke Folder Smali Aplikasi Target

Salin file/folder smali dari package berikut ke dalam folder `smali/` atau `smali_classesX/` pada aplikasi target:
1. `com/example/ui/LicenseAuthActivity.smali` (dan sub-class composable terkait)
2. `com/example/ui/GenericLicenseLoginScreen*.smali`
3. `com/example/util/LicenseManager.smali`
4. `com/example/util/LicenseHook.smali`
5. `com/example/repository/LicenseRepository*.smali`

---

## 📝 2. Daftarkan Activity di `AndroidManifest.xml`

Buka file `AndroidManifest.xml` pada aplikasi target, lalu tambahkan baris berikut di dalam tag `<application ...>`:

```xml
<activity
    android:name="com.example.ui.LicenseAuthActivity"
    android:exported="true"
    android:label="Aktivasi Lisensi"
    android:theme="@android:style/Theme.Material.Light.NoActionBar" />
```

Pastikan juga permission Internet telah aktif:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

---

## ⚡ 3. Sisipkan Panggilan Smali di Entry Point (MainActivity / SplashActivity)

Buka file `MainActivity.smali` (atau Splash Activity utama) target, cari method `.method protected onCreate(Landroid/os/Bundle;)V`.

Sisipkan kode berikut tepat setelah `invoke-super {p0, p1}, L...;->onCreate(...)V`:

### Opsi Praktis (Menggunakan LicenseHook):
```smali
    # --- CEK LISENSI PERANGKAT ---
    invoke-static {p0}, Lcom/example/util/LicenseHook;->checkLicense(Landroid/app/Activity;)Z
    move-result v0
    if-nez v0, :cond_license_ok
    return-void
    :cond_license_ok
    # --- END CEK LISENSI ---
```

*Catatan: Pastikan jumlah `.locals` di awal method mencukupi (minimal `.locals 2` atau lebih).*

---

## 🔄 4. Alur Kerja Setelah Injeksi
1. Pengguna membuka aplikasi target.
2. `MainActivity.onCreate` mengecek status lisensi via `LicenseHook.checkLicense`.
3. Jika perangkat belum terdaftar atau kunci belum dimasukkan:
   - Aplikasi otomatis menampilkan **`LicenseAuthActivity`** (tampilan login lisensi teal modern).
   - Pengguna menyalin HWID perangkat dan meminta lisensi key via Telegram.
   - Setelah Lisensi Key dimasukkan dan divalidasi oleh Firebase REST API, lisensi otomatis tersimpan permanen di perangkat.
   - Aplikasi akan melanjutkan ke layar utama.
