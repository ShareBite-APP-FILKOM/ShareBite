package com.app.sharebite.ui.screens.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.ui.theme.*

@Composable
fun ForgotPasswordScreen(
    onBackToLogin: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current

    var email by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isEmailSent by rememberSaveable { mutableStateOf(false) }

    val displayError = errorMessage ?: authViewModel.errorMessage
    val isProcessing = authViewModel.isLoading

    BackHandler {
        authViewModel.clearError()
        onBackToLogin()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ShareBiteBackground)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthTopBackBar(
            onBackClick = {
                authViewModel.clearError()
                onBackToLogin()
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.08f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = ShareBiteWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 30.dp)
            ) {
                Text(
                    text = "Lupa Kata Sandi?",
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = ShareBiteTextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Masukkan alamat email yang terdaftar di ShareBite untuk menerima tautan pengaturan ulang kata sandi.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = ShareBiteTextSecondary
                )

                Spacer(modifier = Modifier.height(22.dp))

                if (isEmailSent) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ShareBiteLavender
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(ShareBiteDarkPurple, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = ShareBiteWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tautan Pemulihan Terkirim",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ShareBiteTextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Kami telah mengirimkan tautan atur ulang kata sandi ke $email. Silakan periksa kotak masuk atau folder spam emailmu.",
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = ShareBiteTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            authViewModel.clearError()
                            onBackToLogin()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShareBiteDarkPurple,
                            contentColor = ShareBiteWhite
                        )
                    ) {
                        Text(
                            text = "Kembali ke Halaman Masuk",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Belum menerima email? ",
                            fontSize = 13.sp,
                            color = ShareBiteTextSecondary
                        )
                        Text(
                            text = "Kirim Ulang",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteDarkPurple,
                            modifier = Modifier
                                .clickable { isEmailSent = false }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        )
                    }
                } else {
                    AuthInputField(
                        label = "Alamat Email",
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                            authViewModel.clearError()
                        },
                        placeholder = "nama@email.com",
                        leadingIcon = Icons.Outlined.Email,
                        keyboardType = KeyboardType.Email,
                        helperText = "Pastikan email sesuai dengan akun yang pernah didaftarkan"
                    )

                    if (displayError != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = displayError,
                            color = ShareBiteError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            val cleanEmail = email.trim().lowercase()
                            when {
                                cleanEmail.isEmpty() ->
                                    errorMessage = "Alamat email wajib diisi."
                                !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                                    errorMessage = "Masukkan format alamat email yang valid."
                                else -> {
                                    errorMessage = null
                                    authViewModel.resetPassword(
                                        context = context,
                                        email = cleanEmail
                                    ) {
                                        isEmailSent = true
                                        Toast.makeText(
                                            context,
                                            "Tautan pemulihan kata sandi dikirim!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        enabled = !isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShareBiteDarkPurple,
                            contentColor = ShareBiteWhite
                        )
                    ) {
                        Text(
                            text = if (isProcessing) "Mengirim Tautan..." else "Kirim Tautan Pemulihan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ingat kata sandimu? ",
                            fontSize = 13.5.sp,
                            color = ShareBiteTextSecondary
                        )
                        Text(
                            text = "Masuk",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteDarkPurple,
                            modifier = Modifier
                                .clickable {
                                    authViewModel.clearError()
                                    onBackToLogin()
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            ShieldBadgeIcon(
                tint = ShareBiteTextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Dilindungi enkripsi sistem dan verifikasi relawan lokal.",
                fontSize = 11.5.sp,
                color = ShareBiteTextMuted
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}