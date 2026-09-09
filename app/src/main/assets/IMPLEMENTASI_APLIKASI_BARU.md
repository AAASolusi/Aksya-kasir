# 📦 PANDUAN IMPLEMENTASI SISTEM LISENSI KE APLIKASI PENGGUNA LAIN / BARU

Sistem proteksi lisensi ini telah dirancang secara modular dan self-contained sehingga dapat dengan mudah dipasang ke aplikasi Android baru mana pun (baik menggunakan Kotlin, Java, maupun Smali Injection).

---

## 🚀 Fitur Utama Sistem Lisensi

1. **Inisialisasi & Verifikasi Otomatis**:
   - Membaca Hardware ID (**HWID**) unik berbasis hardware perangkat Android (`BOARD`, `MODEL`, `ANDROID_ID`) dengan enkripsi hash SHA-256 yang konsisten dan anti-spoofing.
   - Memvalidasi kunci lisensi langsung ke server **Firebase Realtime Database REST API** secara online & aman.
2. **Form Aktivasi Informatif**:
   - Jika lisensi belum diisi, salah, terpakai di HP lain, atau sudah kedaluwarsa, aplikasi otomatis menampilkan **Form Aktivasi Lisensi** bergaya Glassmorphism modern.
   - Dilengkapi fitur **Salin HWID dengan 1 Ketukan**, tombol **"Get Lisensi Key"** (langsung redirect ke Admin Telegram), dan pesan status kesalahan/peringatan yang jelas.
3. **Timer Pemantau 24 Jam di Background**:
   - Setelah lisensi aktif, **Timer 24 Jam** (`LicenseExpiryManager`) berjalan di latar belakang untuk mengecek tanggal kedaluwarsa secara berkala.
   - Jika masa berlaku habis saat aplikasi sedang berjalan, sistem langsung mengunci kembali dan mengarahkan pengguna ke layar aktivasi/perpanjangan lisensi.

---

## 📂 Daftar File yang Perlu Disalin ke Aplikasi Baru

Cukup salin berkas-berkas berikut ke dalam proyek aplikasi baru Anda:

| No | Lokasi File Asal | Fungsi / Peran |
|:---|:---|:---|
| 1 | `com/example/license/LicenseSDK.kt` | **Master Controller / SDK API** (Titik masuk utama) |
| 2 | `com/example/ui/LicenseAuthActivity.kt` | **Activity Form Aktivasi Mandiri** (Didaftarkan di AndroidManifest) |
| 3 | `com/example/ui/GenericLicenseLoginScreen.kt` | **UI Composable Aktivasi & Login** (Glassmorphism Teal) |
| 4 | `com/example/repository/LicenseRepository.kt` | **Client REST API Firebase** (OkHttp3 & JSON Parser) |
| 5 | `com/example/util/LicenseManager.kt` | **Pengelola HWID & SharedPreferences Lokal** |
| 6 | `com/example/util/LicenseExpiryManager.kt` | **Timer 24 Jam Pemantau Kedaluwarsa Background** |
| 7 | `com/example/util/LicenseHook.kt` | **Helper Statis untuk Panggilan Java / Smali Injection** |

---

## 🛠️ Langkah-Langkah Integrasi pada Aplikasi Baru

### Langkah 1: Tambahkan Izin Internet & Daftarkan Activity di `AndroidManifest.xml`

Buka `AndroidManifest.xml` di aplikasi baru Anda:

```xml
<manifest ...>
    <!-- Izin Akses Internet untuk verifikasi Firebase -->
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application ...>
        <!-- Daftarkan Activity Lisensi -->
        <activity
            android:name="com.example.ui.LicenseAuthActivity"
            android:exported="true"
            android:label="Aktivasi Lisensi"
            android:theme="@style/Theme.Material3.DayNight.NoActionBar" />
    </application>
</manifest>
```

---

### Langkah 2: Inisialisasi di `Application.kt`

Pada kelas Application aplikasi baru Anda:

```kotlin
import android.app.Application
import com.example.license.LicenseSDK

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Mengaktifkan background monitoring timer 24 jam
        LicenseSDK.init(this)
    }
}
```

---

### Langkah 3: Terapkan Verifikasi di `MainActivity.kt` (Entry Point)

Pada halaman pertama (misal `MainActivity.kt` atau `SplashActivity.kt`):

```kotlin
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.license.LicenseSDK

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Verifikasi HWID & Lisensi ke Firebase
        LicenseSDK.enforceLicense(this) {
            // Lisensi valid & aktif! Buka Dashboard utama aplikasi Anda
            setContent {
                MainDashboardScreen()
            }
        }
    }
}
```

---

## ⚡ Implementasi Menggunakan Smali (Injeksi ke APK Lain)

Jika Anda ingin memasang sistem lisensi ini ke dalam APK lain via decompilation (**MT Manager**, **NP Manager**, atau **APKTool**):

1. Salin seluruh file Smali dari folder `com/example/` ke folder `smali/` APK target.
2. Daftarkan `com.example.ui.LicenseAuthActivity` di `AndroidManifest.xml`.
3. Buka `MainActivity.smali` target, lalu sisipkan cuplikan berikut di dalam `.method protected onCreate(Landroid/os/Bundle;)V`:

```smali
    # --- CEK LISENSI PERANGKAT (AKSYA LICENSE HOOK) ---
    invoke-static {p0}, Lcom/example/util/LicenseHook;->checkLicense(Landroid/app/Activity;)Z
    move-result v0
    if-nez v0, :cond_license_ok
    return-void
    :cond_license_ok
    # --- END CEK LISENSI ---
```
