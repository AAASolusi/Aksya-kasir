package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val forceUpdate: Boolean = false,
    val releaseDate: String? = null,
    val fileSizeBytes: Long = 0L
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val info: AppUpdateInfo,
        val currentVersion: String,
        val currentCode: Int
    ) : UpdateCheckResult()

    data class NoUpdateAvailable(
        val currentVersion: String,
        val currentCode: Int
    ) : UpdateCheckResult()

    data class Error(val message: String) : UpdateCheckResult()
}

enum class DownloadStatus {
    IDLE,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class DownloadProgress(
    val status: DownloadStatus = DownloadStatus.IDLE,
    val progress: Float = 0f, // 0.0 - 1.0
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedFile: File? = null,
    val errorMessage: String? = null
)

class AppUpdateManager(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val currentVersionName: String
        get() = BuildConfig.VERSION_NAME

    val currentVersionCode: Int
        get() = BuildConfig.VERSION_CODE

    /**
     * Mengecek pembaruan ke URL endpoint JSON atau GitHub Releases API
     */
    suspend fun checkForUpdates(customEndpointUrl: String? = null): UpdateCheckResult = withContext(Dispatchers.IO) {
        val url = customEndpointUrl?.trim()?.ifBlank { null } ?: DEFAULT_UPDATE_URL
        if (url.isBlank()) {
            return@withContext UpdateCheckResult.Error("URL endpoint pembaruan belum dikonfigurasi.")
        }

        try {
            val request = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .addHeader("User-Agent", "KasirApp-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errMsg = when (response.code) {
                        404 -> "Rilis belum ditemukan (HTTP 404). Pastikan repositori Publik dan sudah ada Release + file APK yang diunggah di GitHub."
                        403 -> "Batas akses GitHub sementara (HTTP 403). Silakan coba lagi beberapa saat."
                        else -> "Gagal memeriksa update (HTTP ${response.code})"
                    }
                    return@withContext UpdateCheckResult.Error(errMsg)
                }

                val bodyString = response.body?.string()
                    ?: return@withContext UpdateCheckResult.Error("Respon server kosong.")

                val updateInfo = parseUpdateResponse(url, bodyString)
                    ?: return@withContext UpdateCheckResult.Error("Format respon pembaruan tidak valid atau tidak ditemukan file APK.")

                // Bandingkan versi: baik versionCode maupun semantic versionName
                val isNewer = isNewerVersion(updateInfo.versionCode, updateInfo.versionName)
                if (isNewer) {
                    UpdateCheckResult.UpdateAvailable(
                        info = updateInfo,
                        currentVersion = currentVersionName,
                        currentCode = currentVersionCode
                    )
                } else {
                    UpdateCheckResult.NoUpdateAvailable(
                        currentVersion = currentVersionName,
                        currentCode = currentVersionCode
                    )
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("Koneksi gagal: ${e.localizedMessage ?: "Terjadi kesalahan jaringan"}")
        }
    }

    /**
     * Parsing respon baik dari custom JSON maupun GitHub Releases API
     */
    private fun parseUpdateResponse(url: String, jsonStr: String): AppUpdateInfo? {
        return try {
            val json = JSONObject(jsonStr)

            // Cek jika ini respon dari GitHub Releases API (memiliki key "tag_name" dan "assets")
            if (json.has("tag_name") && json.has("assets")) {
                val tagName = json.optString("tag_name", "").removePrefix("v").trim()
                val releaseName = json.optString("name", "Versi Baru")
                val body = json.optString("body", "Peningkatan performa dan perbaikan bug.")
                val publishedAt = json.optString("published_at", "")

                val assets = json.optJSONArray("assets") ?: JSONArray()
                var apkDownloadUrl = ""
                var apkSize = 0L

                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        apkDownloadUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }

                if (apkDownloadUrl.isBlank()) {
                    // Fallback to html_url or tarball if no direct apk
                    return null
                }

                val parsedCode = parseVersionNameToCode(tagName)
                AppUpdateInfo(
                    versionCode = parsedCode,
                    versionName = tagName.ifBlank { releaseName },
                    apkUrl = apkDownloadUrl,
                    changelog = body,
                    forceUpdate = body.contains("[FORCE]", ignoreCase = true) || body.contains("force_update: true", ignoreCase = true),
                    releaseDate = publishedAt,
                    fileSizeBytes = apkSize
                )
            } else {
                // Standar Custom JSON Endpoint
                // Contoh:
                // {
                //   "versionCode": 2,
                //   "versionName": "1.1.0",
                //   "apkUrl": "https://example.com/app.apk",
                //   "changelog": "1. Fitur baru...\n2. Perbaikan...",
                //   "forceUpdate": false
                // }
                val code = json.optInt("versionCode", 1)
                val name = json.optString("versionName", "1.0")
                val apkUrl = json.optString("apkUrl", "")
                val changelog = json.optString("changelog", "Pembaruan versi terbaru.")
                val force = json.optBoolean("forceUpdate", false)
                val releaseDate = json.optString("releaseDate", "").takeIf { it.isNotBlank() && it != "null" }
                val size = json.optLong("fileSizeBytes", 0L)

                if (apkUrl.isBlank()) return null

                AppUpdateInfo(
                    versionCode = code,
                    versionName = name,
                    apkUrl = apkUrl,
                    changelog = changelog,
                    forceUpdate = force,
                    releaseDate = releaseDate,
                    fileSizeBytes = size
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun isNewerVersion(remoteCode: Int, remoteName: String): Boolean {
        // Bandingkan semantic version string terlebih dahulu (contoh: "1.3" vs "1.3", "1.4" vs "1.3", "1.2.0" vs "1.3.0")
        val comparison = compareVersionStrings(remoteName, currentVersionName)
        if (comparison > 0) return true
        if (comparison < 0) return false

        // Jika versi teks identik (misal sama-sama "1.3"), cek apakah remote versionCode lebih tinggi (jika ada nilai valid)
        if (remoteCode > 0 && currentVersionCode > 0) {
            return remoteCode > currentVersionCode
        }

        return false
    }

    private fun compareVersionStrings(v1: String, v2: String): Int {
        val clean1 = v1.removePrefix("v").removePrefix("V").trim()
        val clean2 = v2.removePrefix("v").removePrefix("V").trim()

        val parts1 = clean1.split(".").mapNotNull { it.replace(Regex("[^0-9]"), "").toIntOrNull() }
        val parts2 = clean2.split(".").mapNotNull { it.replace(Regex("[^0-9]"), "").toIntOrNull() }

        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val num1 = parts1.getOrElse(i) { 0 }
            val num2 = parts2.getOrElse(i) { 0 }
            if (num1 != num2) return num1.compareTo(num2)
        }
        return 0
    }

    private fun parseVersionNameToCode(versionName: String): Int {
        val clean = versionName.replace(Regex("[^0-9.]"), "")
        val parts = clean.split(".").mapNotNull { it.toIntOrNull() }
        if (parts.isEmpty()) return 1
        var code = 0
        var multiplier = 10000
        for (part in parts.take(3)) {
            code += part * multiplier
            multiplier /= 100
        }
        return if (code > 0) code else 1
    }

    /**
     * Download file APK dengan streaming dan laporan progress berkala (0.0 s/d 1.0)
     */
    fun downloadApk(apkUrl: String, fileName: String = "KasirApp_Update.apk"): Flow<DownloadProgress> = flow {
        emit(DownloadProgress(status = DownloadStatus.DOWNLOADING, progress = 0f))

        try {
            val downloadDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Bersihkan file APK lama di direktori updates
            downloadDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".apk")) file.delete()
            }

            val targetFile = File(downloadDir, fileName)

            val request = Request.Builder()
                .url(apkUrl)
                .addHeader("User-Agent", "KasirApp-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    emit(DownloadProgress(status = DownloadStatus.FAILED, errorMessage = "Server mengembalikan kode ${response.code}"))
                    return@flow
                }

                val body = response.body ?: run {
                    emit(DownloadProgress(status = DownloadStatus.FAILED, errorMessage = "Body file APK kosong"))
                    return@flow
                }

                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                val inputStream: InputStream = body.byteStream()
                val outputStream = FileOutputStream(targetFile)

                val buffer = ByteArray(8192)
                var bytesRead: Int
                var lastEmittedProgress = 0

                outputStream.use { out ->
                    inputStream.use { input ->
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            out.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead

                            val progress = if (totalBytes > 0) {
                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0.5f
                            }

                            val currentPct = (progress * 100).toInt()
                            if (currentPct > lastEmittedProgress || downloadedBytes == totalBytes) {
                                lastEmittedProgress = currentPct
                                emit(
                                    DownloadProgress(
                                        status = DownloadStatus.DOWNLOADING,
                                        progress = progress,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes
                                    )
                                )
                            }
                        }
                    }
                }

                emit(
                    DownloadProgress(
                        status = DownloadStatus.COMPLETED,
                        progress = 1.0f,
                        downloadedBytes = downloadedBytes,
                        totalBytes = totalBytes,
                        downloadedFile = targetFile
                    )
                )
            }
        } catch (e: Exception) {
            emit(
                DownloadProgress(
                    status = DownloadStatus.FAILED,
                    errorMessage = e.localizedMessage ?: "Terjadi kesalahan saat mengunduh APK."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Membuka paket installer APK menggunakan FileProvider
     */
    fun installApk(file: File) {
        if (!file.exists() || file.length() == 0L) return

        try {
            // Cek izin instalasi aplikasi tidak dikenal di Android 8.0+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    val permissionIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(permissionIntent)
                    // Masih tetap coba jalankan installer
                }
            }

            val apkUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(installIntent)
        } catch (e: Exception) {
            // Fallback intent
            try {
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val fallbackIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                    data = apkUri
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            } catch (e2: Exception) {
                // Ignore or log
            }
        }
    }

    companion object {
        // Default Official GitHub Releases API Endpoint
        const val DEFAULT_UPDATE_URL = "https://api.github.com/repos/AAASolusi/Aksya-kasir/releases/latest"
    }
}
