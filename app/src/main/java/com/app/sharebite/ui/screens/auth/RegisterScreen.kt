package com.app.sharebite.ui.screens.auth

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.ui.theme.*

@Composable
fun RegisterScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val displayError = errorMessage ?: authViewModel.errorMessage
    val isProcessing = authViewModel.isLoading

    val navigateToLogin: () -> Unit = {
        val action = actions.find {
            it.first.contains("Daftar", ignoreCase = true) ||
                    it.first.contains("Masuk", ignoreCase = true)
        } ?: actions.firstOrNull()
        action?.second?.invoke()
    }

    val navigateBack: () -> Unit = {
        val action = actions.find { it.first.contains("Kembali", ignoreCase = true) }
            ?: actions.lastOrNull()
        action?.second?.invoke()
    }
    BackHandler {
        navigateBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ShareBiteBackground)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        AuthTopBackBar(onBackClick = navigateBack)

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
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Text(
                    text = "Buat Akun Baru",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = ShareBiteTextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Mulai langkah kebaikanmu untuk berbagi dan menyelamatkan makanan.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = ShareBiteTextSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                AuthInputField(
                    label = "Nama Lengkap",
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorMessage = null
                        authViewModel.clearError()
                    },
                    placeholder = "cth. Budi Santoso",
                    leadingIcon = Icons.Outlined.Person
                )

                Spacer(modifier = Modifier.height(14.dp))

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
                    keyboardType = KeyboardType.Email
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthInputField(
                    label = "Nomor Telepon",
                    value = phone,
                    onValueChange = {
                        phone = it
                        errorMessage = null
                        authViewModel.clearError()
                    },
                    placeholder = "Masukkan nomor telp. aktif",
                    leadingIcon = Icons.Outlined.Phone,
                    keyboardType = KeyboardType.Phone
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthInputField(
                    label = "Kata Sandi",
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                        authViewModel.clearError()
                    },
                    placeholder = "Minimal 8 karakter",
                    leadingIcon = Icons.Outlined.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePassword = { passwordVisible = !passwordVisible }
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthInputField(
                    label = "Konfirmasi Kata Sandi",
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                        authViewModel.clearError()
                    },
                    placeholder = "Ulangi kata sandi",
                    leadingIcon = Icons.Outlined.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = confirmPasswordVisible,
                    onTogglePassword = { confirmPasswordVisible = !confirmPasswordVisible }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = ShareBiteLavender,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShieldBadgeIcon(
                        tint = ShareBiteDarkPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Gunakan kombinasi minimal 8 karakter dengan huruf kapital dan angka untuk keamanan ekstra.",
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = ShareBiteTextSecondary
                    )
                }

                if (displayError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = displayError,
                        color = ShareBiteError,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Tombol Daftar ke ShareBite (Terhubung ke Supabase)
                Button(
                    onClick = {
                        val cleanName = fullName.trim()
                        val cleanEmail = email.trim().lowercase()
                        val cleanPhone = phone.trim()

                        when {
                            cleanName.isEmpty() -> errorMessage = "Nama lengkap tidak boleh kosong."
                            cleanEmail.isEmpty() || !cleanEmail.contains("@") ->
                                errorMessage = "Masukkan alamat email yang valid."
                            cleanPhone.isEmpty() -> errorMessage = "Nomor telepon wajib diisi."
                            password.length < 8 -> errorMessage = "Kata sandi minimal 8 karakter."
                            password != confirmPassword ->
                                errorMessage = "Konfirmasi kata sandi tidak cocok."
                            else -> {
                                authViewModel.register(
                                    context = context,
                                    fullName = cleanName,
                                    email = cleanEmail,
                                    phone = cleanPhone,
                                    password = password
                                ) {
                                    context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
                                        .edit()
                                        .putString("active_user_name", cleanName)
                                        .putString("active_user_email", cleanEmail)
                                        .apply()

                                    Toast.makeText(
                                        context,
                                        "Akun berhasil dibuat! Silakan masuk.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navigateToLogin()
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
                        text = if (isProcessing) "Mendaftarkan..." else "Daftar ke ShareBite",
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

                Spacer(modifier = Modifier.height(14.dp))

                val termsText = buildAnnotatedString {
                    append("Dengan mendaftar, kamu menyetujui ")
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append("Ketentuan Layanan")
                    }
                    append(" & ")
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append("Kebijakan Privasi")
                    }
                    append(" ShareBite.")
                }
                Text(
                    text = termsText,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                    color = ShareBiteTextMuted,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sudah punya akun? ",
                        fontSize = 13.5.sp,
                        color = ShareBiteTextSecondary
                    )
                    Text(
                        text = "Masuk",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShareBiteDarkPurple,
                        modifier = Modifier
                            .clickable { navigateToLogin() }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
internal fun AuthTopBackBar(
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { onBackClick() }
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(color = ShareBiteLavender, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali ke Landing Page",
                    tint = ShareBiteDarkPurple,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Kembali",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ShareBiteDarkPurple
            )
        }
    }
}

@Composable
internal fun AuthInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    rightLabelAction: (@Composable () -> Unit)? = null,
    helperText: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ShareBiteTextPrimary
            )
            rightLabelAction?.invoke()
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    fontSize = 13.5.sp,
                    color = ShareBiteTextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = ShareBiteTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (isPassword && onTogglePassword != null) {
                {
                    IconButton(onClick = onTogglePassword) {
                        PasswordEyeIcon(
                            isVisible = passwordVisible,
                            tint = ShareBiteTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = ShareBiteSurface,
                unfocusedContainerColor = ShareBiteSurface,
                disabledContainerColor = ShareBiteSurface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = ShareBiteDarkPurple,
                focusedTextColor = ShareBiteTextPrimary,
                unfocusedTextColor = ShareBiteTextPrimary
            )
        )

        if (helperText != null) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = helperText,
                fontSize = 11.5.sp,
                color = ShareBiteTextMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
internal fun PasswordEyeIcon(
    isVisible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val eyePath = Path().apply {
            moveTo(w * 0.1f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.15f, w * 0.9f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.85f, w * 0.1f, h * 0.5f)
            close()
        }
        drawPath(path = eyePath, color = tint, style = Stroke(width = 1.8.dp.toPx()))
        drawCircle(color = tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f))
        if (!isVisible) {
            drawLine(
                color = tint,
                start = Offset(w * 0.2f, h * 0.8f),
                end = Offset(w * 0.8f, h * 0.2f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
internal fun ShieldBadgeIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.52f)
            quadraticTo(w * 0.86f, h * 0.78f, w * 0.5f, h * 0.94f)
            quadraticTo(w * 0.14f, h * 0.78f, w * 0.14f, h * 0.52f)
            lineTo(w * 0.14f, h * 0.22f)
            close()
        }
        drawPath(path = path, color = tint, style = Stroke(width = 1.8.dp.toPx()))
    }
}