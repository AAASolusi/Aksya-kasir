package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * ====================================================================================
 * GENERIC LICENSE LOGIN SCREEN (REUSABLE COMPOSABLE)
 * ====================================================================================
 * File ini dirancang agar sepenuhnya independen dan modular, sehingga Anda dapat
 * mengimplementasikan atau menyalin interface login lisensi ini ke aplikasi pengguna lain
 * dengan sangat mudah tanpa ketergantungan pada ViewModel atau navigasi spesifik dari proyek ini.
 *
 * Cara Penggunaan di Aplikasi Lain:
 * 1. Salin file ini, `LicenseManager.kt`, dan `LicenseRepository.kt` ke proyek Anda.
 * 2. Panggil Composable ini di halaman pembuka aplikasi Anda.
 * 3. Kirim callback [onActivationSuccess] untuk menentukan aksi setelah lisensi berhasil diaktifkan.
 * ====================================================================================
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenericLicenseLoginScreen(
    deviceHwid: String,
    initialErrorMessage: String? = null,
    appName: String = "Aksya Kasir Pro",
    appSubtitle: String = "Lisensi Aplikasi & Proteksi Perangkat",
    appFooter: String = "Aksya Kasir Engine • Powered by AAA Solusi",
    telegramAdminUrl: String = "https://t.me/sunriseindonesia1",
    logoDrawableResId: Int? = null, // Hubungkan dengan R.drawable.ic_cashier_logo jika ada
    onVerifyAndActivate: suspend (licenseKey: String) -> GenericLicenseResult,
    onActivationSuccess: (expiryDate: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    // States
    var secretKeyInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(initialErrorMessage) }

    // Clean bright white background with subtle airy luminous tint
    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF0FDFA), // Airy mint-cyan top accent
            Color.White,       // Crisp pure white middle
            Color.White        // Crisp pure white bottom
        )
    )

    val accentGradient = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF007A7E), // Cashier Brand Teal
            Color(0xFF0D9488)  // Bright Brand Teal
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Header Logo / Visual Anchor
            Surface(
                modifier = Modifier
                    .size(96.dp)
                    .shadow(6.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF007A7E).copy(alpha = 0.25f)),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent
            ) {
                if (logoDrawableResId != null) {
                    Image(
                        painter = painterResource(id = logoDrawableResId),
                        contentDescription = "App Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Fallback visual icon if no logo resource is provided
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = "Key Logo",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = appName,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF004D40),
                textAlign = TextAlign.Center
            )

            Text(
                text = appSubtitle,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF007A7E),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            // Main Clean Card Container
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "IDENTITAS PERANGKAT (HWID)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007A7E),
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Interactive HWID copy card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFEAF6F6), RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFB2DFDB), RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("App HWID", deviceHwid)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "HWID berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("generic_hwid_copy"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = deviceHwid,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111D1D),
                                maxLines = 1
                            )
                            Text(
                                text = "Ketuk untuk menyalin",
                                fontSize = 11.sp,
                                color = Color(0xFF007A7E),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy HWID",
                            tint = Color(0xFF007A7E),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "KUNCI LISENSI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007A7E),
                        letterSpacing = 1.sp,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Outlined Text Field for key entry
                    OutlinedTextField(
                        value = secretKeyInput,
                        onValueChange = {
                            secretKeyInput = it.uppercase(java.util.Locale.ROOT)
                            errorMessage = null
                        },
                        label = { Text("Masukkan Lisensi Key (Huruf Kapital)") },
                        placeholder = { Text("Contoh: KEY-XXXX-XXXX") },
                        supportingText = {
                            Text(
                                text = "Wajib memasukkan huruf kapital semua (A-Z)",
                                fontSize = 11.sp,
                                color = Color(0xFF007A7E),
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = "Key Icon",
                                tint = Color(0xFF007A7E)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007A7E),
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generic_secret_key_input")
                    )

                    // Error & Expiration Banner
                    AnimatedVisibility(visible = errorMessage != null) {
                        errorMessage?.let { msg ->
                            val isExpired = msg.contains("expired", ignoreCase = true) ||
                                    msg.contains("kedaluwarsa", ignoreCase = true) ||
                                    msg.contains("habis", ignoreCase = true) ||
                                    msg.contains("berakhir", ignoreCase = true)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                                    .background(
                                        if (isExpired) Color(0xFFFDE8E8) else Color(0xFFF9DEDC),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isExpired) Color(0xFFF87171) else Color(0xFFF2B8B5),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Alert icon",
                                        tint = if (isExpired) Color(0xFFDC2626) else Color(0xFFB3261E),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isExpired) "LISENSI EXPIRED" else "PERINGATAN",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isExpired) Color(0xFF991B1B) else Color(0xFF601410)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isExpired) Color(0xFF7F1D1D) else Color(0xFF370B0A),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Actions Row: Telegram and Login
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Secondary Action: Dapatkan Kunci (Telegram Admin Redirect)
                        OutlinedButton(
                            onClick = {
                                val telegramIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(telegramAdminUrl)
                                )
                                context.startActivity(telegramIntent)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color(0xFF007A7E)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFFEAF6F6),
                                contentColor = Color(0xFF007A7E)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("generic_get_key_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Telegram icon",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Get Lisensi Key",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Primary Action: Login & Activation check
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                val rawKey = secretKeyInput.trim().uppercase(java.util.Locale.ROOT)
                                if (rawKey.isBlank()) {
                                    errorMessage = "Kunci lisensi wajib diisi!"
                                    return@Button
                                }
                                isLoading = true
                                errorMessage = null

                                coroutineScope.launch {
                                    val result = onVerifyAndActivate(rawKey)
                                    isLoading = false
                                    when (result) {
                                        is GenericLicenseResult.Success -> {
                                            onActivationSuccess(result.expiryDate)
                                        }
                                        is GenericLicenseResult.Failure -> {
                                            errorMessage = result.message
                                        }
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("generic_login_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(accentGradient)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Cek...",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Key,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Login",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Short guide card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.75f)),
                border = BorderStroke(1.dp, Color(0xFF007A7E).copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Cara Aktivasi Lisensi:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007A7E)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "1. Salin kode HWID di atas dengan mengetuknya.\n2. Klik 'Get Lisensi Key' untuk mengirim HWID ke Admin Telegram.\n3. Masukkan Lisensi Key (wajib huruf kapital semua), lalu klik 'Login'.\n4. Kunci Lisensi ini mendukung hingga 2 perangkat (Admin & Kasir) secara bersamaan.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color(0xFF3F4948)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Footnote
            Text(
                text = appFooter,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF007A7E),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Result representation for [GenericLicenseLoginScreen].
 */
sealed class GenericLicenseResult {
    data class Success(val expiryDate: String) : GenericLicenseResult()
    data class Failure(val message: String) : GenericLicenseResult()
}
