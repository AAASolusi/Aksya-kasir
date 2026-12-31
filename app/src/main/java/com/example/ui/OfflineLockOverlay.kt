package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.CashierViewModel
import com.example.util.LicenseManager

@Composable
fun OfflineLockOverlay(
    viewModel: CashierViewModel,
    storeName: String,
    adminPhone: String
) {
    val context = LocalContext.current
    var inputCode by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }

    val hwid = remember { LicenseManager.getDeviceHWID(context) }

    // Intercept back button to prevent dismissing while locked
    BackHandler {
        Toast.makeText(context, "Aplikasi terkunci: Hubungkan internet atau masukkan kode verifikasi Admin.", Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = { /* Prevent dismiss by touching outside */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF102027).copy(alpha = 0.85f)),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header Status Pill
                        Surface(
                            color = Color(0xFFFFEBEE),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFCDD2))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD32F2F))
                                )
                                Text(
                                    text = "Koneksi Offline (Terkunci)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFC62828)
                                )
                            }
                        }

                        // Title & Explanation
                        Text(
                            text = "Aplikasi Memerlukan Koneksi Online",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1A1A),
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Aplikasi ini dirancang untuk sinkronisasi realtime ke Cloud Server. Untuk melanjutkan penggunaan saat offline, silakan hubungi Admin Toko untuk mendapatkan otorisasi.",
                            fontSize = 12.sp,
                            color = Color(0xFF555555),
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )

                        // Info Box Device ID & Store
                        Surface(
                            color = Color(0xFFF5F7F8),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE0E6E8)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Toko: ${if (storeName.isNotBlank()) storeName else "Aksya Store"}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF333333)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ID Perangkat (HWID):",
                                            fontSize = 10.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = hwid,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = Color(0xFF007A7E),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("ID Perangkat HWID", hwid))
                                            Toast.makeText(context, "ID Perangkat disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Salin ID", fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // WhatsApp Contact Admin Button
                        Button(
                            onClick = {
                                try {
                                    val targetPhone = if (adminPhone.isNotBlank()) adminPhone else "085888098639"
                                    val formattedPhone = if (targetPhone.startsWith("0")) "62" + targetPhone.substring(1) else targetPhone
                                    val message = "Halo Admin Toko $storeName,\n\nKasir sedang dalam kondisi offline pada perangkat:\nID: $hwid\n\nMohon berikan PIN Admin atau Kode Otorisasi Offline untuk menggunakan aplikasi kasir hari ini. Terima kasih."
                                    val encodedMsg = Uri.encode(message)
                                    val uri = Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=$encodedMsg")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Gagal membuka WhatsApp: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Hubungi Admin via WhatsApp",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)

                        // Input Code / PIN Field
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Masukkan PIN Admin / Kode Otorisasi Offline:",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF333333)
                            )

                            OutlinedTextField(
                                value = inputCode,
                                onValueChange = {
                                    inputCode = it
                                    errorMessage = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Contoh: PIN Admin atau Kode 6 Digit", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF007A7E),
                                    unfocusedBorderColor = Color(0xFFCFD8DC)
                                )
                            )

                            if (errorMessage != null) {
                                Text(
                                    text = errorMessage ?: "",
                                    fontSize = 11.sp,
                                    color = Color(0xFFD32F2F),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Unlock & Check Network Buttons
                        Button(
                            onClick = {
                                if (inputCode.isBlank()) {
                                    errorMessage = "Silakan masukkan PIN Admin atau Kode Otorisasi!"
                                    return@Button
                                }
                                isVerifying = true
                                viewModel.unlockOfflineMode(inputCode) { success, msg ->
                                    isVerifying = false
                                    if (success) {
                                        Toast.makeText(context, "Akses Offline Berhasil Dibuka!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        errorMessage = msg
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007A7E)),
                            shape = RoundedCornerShape(10.dp),
                            enabled = !isVerifying,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isVerifying) "Memverifikasi..." else "Buka Kunci Mode Offline",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Recheck Online Status Button
                        OutlinedButton(
                            onClick = {
                                viewModel.refreshNetworkState()
                                if (viewModel.isOnline.value) {
                                    Toast.makeText(context, "Koneksi online terhubung kembali!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Masih offline. Pastikan WiFi atau Data Seluler aktif.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Periksa Ulang Koneksi Internet",
                                fontSize = 12.sp,
                                color = Color(0xFF555555)
                            )
                        }

                        // Footer hint
                        Text(
                            text = "Aplikasi akan otomatis terbuka ketika koneksi internet aktif kembali.",
                            fontSize = 10.5.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
