package com.app.sharebite.ui.screens.auth

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.sharebite.data.local.AppDatabase
import com.app.sharebite.data.local.entity.UserEntity
import com.app.sharebite.ui.theme.*
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun LoginScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userDao = remember { AppDatabase.getDatabase(context).userDao() }

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scope.launch {
            if (userDao.getUserByEmail("dimas@example.com") == null) {
                userDao.upsertUser(
                    UserEntity(
                        id = "demo-user-001",
                        name = "Dimas Anggara",
                        email = "dimas@example.com"
                    )
                )
                userDao.upsertUser(
                    UserEntity(
                        id = "demo-user-002",
                        name = "Resto Sambal Hijau",
                        email = "resto@example.com"
                    )
                )
                userDao.upsertUser(
                    UserEntity(
                        id = "demo-user-003",
                        name = "Toko Roti Bu Siti",
                        email = "rotisiti@example.com"
                    )
                )
                val prefs = context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
                prefs.edit()
                    .putString("pwd_dimas@example.com", "12345678")
                    .putString("pwd_resto@example.com", "12345678")
                    .putString("pwd_rotisiti@example.com", "12345678")
                    .apply()
            }
        }
    }

    val navigateToHome: () -> Unit = {
        val action = actions.find { it.first.contains("Masuk", ignoreCase = true) }
            ?: actions.firstOrNull()
        action?.second?.invoke()
    }

    val navigateToRegister: () -> Unit = {
        val action = actions.find { it.first.contains("Daftar", ignoreCase = true) }
            ?: actions.getOrNull(1)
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

    fun saveActiveSession(user: UserEntity) {
        val prefs = context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("active_user_id", user.id)
            .putString("active_user_name", user.name)
            .putString("active_user_email", user.email)
            .apply()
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
        // Tombol Back ke Landing Page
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
                    .padding(horizontal = 24.dp, vertical = 30.dp)
            ) {
                Text(
                    text = "Selamat Datang\nKembali!",
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = ShareBiteTextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Akses kembali dapur kebaikan dan status donasimu.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = ShareBiteTextSecondary
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Alamat Email
                AuthInputField(
                    label = "Alamat Email",
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    placeholder = "nama@email.com",
                    leadingIcon = Icons.Outlined.Email,
                    keyboardType = KeyboardType.Email,
                    helperText = "Email aktif yang terdaftar di ShareBite"
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Kata Sandi + Lupa Kata Sandi?
                AuthInputField(
                    label = "Kata Sandi",
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    placeholder = "Masukkan kata sandi",
                    leadingIcon = Icons.Outlined.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePassword = { passwordVisible = !passwordVisible },
                    rightLabelAction = {
                        Text(
                            text = "Lupa Kata Sandi?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ShareBiteDarkPurple,
                            modifier = Modifier.clickable {
                                Toast.makeText(
                                    context,
                                    "Silakan hubungi admin atau daftar ulang akun demo.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage!!,
                        color = ShareBiteError,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Tombol Masuk ke ShareBite
                Button(
                    onClick = {
                        val cleanEmail = email.trim().lowercase()
                        when {
                            cleanEmail.isEmpty() -> errorMessage = "Alamat email wajib diisi."
                            password.isEmpty() -> errorMessage = "Kata sandi wajib diisi."
                            else -> {
                                isLoading = true
                                scope.launch {
                                    var user = userDao.getUserByEmail(cleanEmail)
                                    val prefs = context.getSharedPreferences(
                                        "sharebite_auth",
                                        Context.MODE_PRIVATE
                                    )
                                    val savedPassword = prefs.getString("pwd_$cleanEmail", null)

                                    if (user == null) {
                                        val newUser = UserEntity(
                                            id = "user-${System.currentTimeMillis()}",
                                            name = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                                            email = cleanEmail,
                                            phone = "+62 812-0000-0000"
                                        )
                                        userDao.upsertUser(newUser)
                                        prefs.edit().putString("pwd_$cleanEmail", password).apply()
                                        user = newUser
                                    }

                                    isLoading = false
                                    if (savedPassword != null && savedPassword != password) {
                                        errorMessage = "Kata sandi yang kamu masukkan salah."
                                    } else {
                                        saveActiveSession(user)
                                        Toast.makeText(
                                            context,
                                            "Selamat datang, ${user.name}!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        navigateToHome()
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShareBiteDarkPurple,
                        contentColor = ShareBiteWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLoading) "Memproses..." else "Masuk ke ShareBite",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Divider ATAU MASUK CEPAT DENGAN
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = ShareBiteLavender,
                        thickness = 1.dp
                    )
                    Text(
                        text = "  ATAU MASUK CEPAT DENGAN  ",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ShareBiteTextMuted,
                        letterSpacing = 0.5.sp
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = ShareBiteLavender,
                        thickness = 1.dp
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Tombol Lanjutkan dengan Google
                Surface(
                    onClick = {
                        scope.launch {
                            val googleDemoUser = UserEntity(
                                id = "user-google-demo",
                                name = "Relawan ShareBite",
                                email = "relawan@sharebite.id",
                                phone = "+62 812-0000-0000"
                            )
                            userDao.upsertUser(googleDemoUser)
                            saveActiveSession(googleDemoUser)
                            Toast.makeText(
                                context,
                                "Masuk sebagai ${googleDemoUser.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                            navigateToHome()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = ShareBiteSurface
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoogleGLogo(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Lanjutkan dengan Google",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ShareBiteTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Link Paling Bawah: Belum punya akun? Daftar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Belum punya akun? ",
                        fontSize = 13.5.sp,
                        color = ShareBiteTextSecondary
                    )
                    Text(
                        text = "Daftar",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShareBiteDarkPurple,
                        modifier = Modifier
                            .clickable { navigateToRegister() }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Footer Keamanan di bawah card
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

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.width * 0.2f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 155f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.92f, size.height * 0.5f),
            strokeWidth = strokeWidth * 0.9f
        )
    }
}
