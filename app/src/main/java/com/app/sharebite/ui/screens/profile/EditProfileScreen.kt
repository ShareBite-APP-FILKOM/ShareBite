package com.app.sharebite.ui.screens.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ---------- Warna Sharebite ----------
private val PurpleDark = Color(0xFF4A1A6B)       // tombol utama & judul
private val PurpleMedium = Color(0xFF7B3FA3)
private val PurpleBorder = Color(0xFFD7BFEA)     // border input
private val PurpleField = Color(0xFFF4EAFB)      // isi input aktif
private val PurpleLocked = Color(0xFFEDE3F3)     // isi input terkunci
private val ScreenBg = Color(0xFFFDF6FF)         // latar halaman
private val CancelBg = Color(0xFFF0E8F5)         // tombol batal
private val TextDark = Color(0xFF2B1B3A)
private val TextHint = Color(0xFF8F8199)
private val SuccessBg = Color(0xFFE8F5E9)
private val SuccessBorder = Color(0xFF8CCB91)
private val SuccessText = Color(0xFF2E7D32)

// ---------- Data default (belum terhubung ke login/register) ----------
private const val DEFAULT_NAMA = "INI NAMA "
private const val DEFAULT_EMAIL = "blablabla@email.com"
private const val DEFAULT_TELEPON = "+62 812-1234-0000"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfilScreen(
    onBackClick: () -> Unit = {},
    onChangePhotoClick: () -> Unit = {},
) {
    var namaLengkap by remember { mutableStateOf(DEFAULT_NAMA) }
    var nomorTelepon by remember { mutableStateOf(DEFAULT_TELEPON) }
    val email = DEFAULT_EMAIL // email tidak bisa diubah

    var showSuccess by remember { mutableStateOf(false) }

    // Banner sukses hilang otomatis setelah 3 detik
    LaunchedEffect(showSuccess) {
        if (showSuccess) {
            delay(3000)
            showSuccess = false
        }
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Edit Profil",
                        color = PurpleDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = PurpleDark,
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = ScreenBg,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Banner sukses
            AnimatedVisibility(
                visible = showSuccess,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                SuccessBanner(
                    message = "Perubahan profil berhasil disimpan.",
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            Spacer(Modifier.height(8.dp))

            // Foto profil
            ProfilePhoto(onChangePhotoClick = onChangePhotoClick)

            Spacer(Modifier.height(20.dp))

            // Kartu form
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    FieldLabel("Nama Lengkap")
                    ProfileTextField(
                        value = namaLengkap,
                        onValueChange = { namaLengkap = it },
                    )

                    Spacer(Modifier.height(16.dp))

                    FieldLabel("Alamat Email")
                    ProfileTextField(
                        value = email,
                        onValueChange = {},
                        enabled = false,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Terkunci",
                                tint = TextHint,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    Text(
                        text = "Alamat email tidak dapat diubah.",
                        color = TextHint,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    Spacer(Modifier.height(16.dp))

                    FieldLabel("Nomor Telepon")
                    ProfileTextField(
                        value = nomorTelepon,
                        onValueChange = { nomorTelepon = it },
                        keyboardType = KeyboardType.Phone,
                    )

                    Spacer(Modifier.height(24.dp))

                    // Tombol Simpan
                    Button(
                        onClick = { showSuccess = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PurpleDark,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = "Simpan Perubahan",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Tombol Batal: kembalikan ke data default
                    Button(
                        onClick = {
                            namaLengkap = DEFAULT_NAMA
                            nomorTelepon = DEFAULT_TELEPON
                            showSuccess = false
                            onBackClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CancelBg,
                            contentColor = TextDark,
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp),
                    ) {
                        Text(
                            text = "Batal",
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SuccessBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SuccessBg,
        border = BorderStroke(1.dp, SuccessBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = SuccessText,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                color = SuccessText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ProfilePhoto(onChangePhotoClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Placeholder foto. Ganti dengan Image(painterResource(R.drawable.xxx))
        // atau AsyncImage (Coil) jika sudah ada foto asli.
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(
                    brush = Brush.linearGradient(listOf(PurpleMedium, PurpleDark)),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "Foto profil",
                tint = Color.White,
                modifier = Modifier.size(52.dp),
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .clickable(onClick = onChangePhotoClick)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                tint = PurpleDark,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Ganti Foto",
                color = PurpleDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = TextDark,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun ProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = PurpleField,
            unfocusedContainerColor = PurpleField,
            disabledContainerColor = PurpleLocked,
            focusedIndicatorColor = PurpleMedium,
            unfocusedIndicatorColor = PurpleBorder,
            disabledIndicatorColor = PurpleBorder,
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark,
            disabledTextColor = TextHint,
            cursorColor = PurpleDark,
        ),
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditProfilScreenPreview() {
    EditProfilScreen()
}
