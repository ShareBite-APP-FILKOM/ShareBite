package com.app.sharebite.ui.screens.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.ui.components.ShareBiteLoadingState
import com.app.sharebite.ui.components.ShareBiteMessageState
import com.app.sharebite.ui.theme.ShareBiteTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------- Warna Edit Profil (dipertahankan dari desain awal) ----------
private val PurpleDark = Color(0xFF4A1A6B)
private val PurpleMedium = Color(0xFF7B3FA3)
private val PurpleBorder = Color(0xFFD7BFEA)
private val PurpleField = Color(0xFFF4EAFB)
private val PurpleLocked = Color(0xFFEDE3F3)
private val ScreenBg = Color(0xFFFDF6FF)
private val CancelBg = Color(0xFFF0E8F5)
private val TextDark = Color(0xFF2B1B3A)
private val TextHint = Color(0xFF8F8199)
private val SuccessBg = Color(0xFFE8F5E9)
private val SuccessBorder = Color(0xFF8CCB91)
private val SuccessText = Color(0xFF2E7D32)

/**
 * Halaman Edit Profil. Nama dan telepon dapat diubah, email terkunci.
 * Data dimuat dan disimpan lewat EditProfileViewModel -> ProfileRepository -> Supabase.
 */
@Composable
fun EditProfileScreen(
    onBack: () -> Unit = {},
    onSessionInvalid: () -> Unit = {},
    viewModel: EditProfileViewModel = viewModel(factory = EditProfileViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSuccess by remember { mutableStateOf(false) }
    val currentOnBack by rememberUpdatedState(onBack)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is EditProfileEvent.ShowMessage -> launch {
                    snackbarHostState.showSnackbar(event.message)
                }
                EditProfileEvent.Saved -> {
                    showSuccess = true
                    delay(1200)
                    currentOnBack()
                }
            }
        }
    }

    EditProfileContent(
        state = state,
        snackbarHostState = snackbarHostState,
        showSuccess = showSuccess,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onSave = viewModel::saveProfile,
        onRetry = viewModel::loadProfile,
        onSessionInvalid = onSessionInvalid
    )
}

@Composable
internal fun EditProfileContent(
    state: EditProfileUiState,
    snackbarHostState: SnackbarHostState,
    showSuccess: Boolean,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    onSessionInvalid: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { EditProfileTopBar(onBack = onBack, enabled = !state.isSaving) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            val loadError = state.loadError

            when {
                loadError?.type == ApiErrorType.UNAUTHORIZED -> ShareBiteMessageState(
                    icon = Icons.Outlined.Lock,
                    title = "Sesi tidak valid",
                    message = loadError.message,
                    actionLabel = "Ke Halaman Masuk",
                    onAction = onSessionInvalid
                )

                state.isLoading -> ShareBiteLoadingState()

                loadError != null && !state.isLoaded -> ShareBiteMessageState(
                    icon = when (loadError.type) {
                        ApiErrorType.NO_INTERNET, ApiErrorType.TIMEOUT -> Icons.Outlined.WifiOff
                        else -> Icons.Outlined.ErrorOutline
                    },
                    title = when (loadError.type) {
                        ApiErrorType.NOT_CONFIGURED -> "Backend belum dikonfigurasi"
                        ApiErrorType.NO_INTERNET, ApiErrorType.TIMEOUT -> "Tidak ada koneksi"
                        else -> "Gagal memuat profil"
                    },
                    message = loadError.message,
                    actionLabel = "Coba Lagi",
                    onAction = onRetry
                )

                else -> EditProfileForm(
                    state = state,
                    showSuccess = showSuccess,
                    onNameChange = onNameChange,
                    onPhoneChange = onPhoneChange,
                    onSave = onSave,
                    onCancel = onBack
                )
            }
        }
    }
}

@Composable
private fun EditProfileTopBar(onBack: () -> Unit, enabled: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp)
    ) {
        IconButton(
            onClick = onBack,
            enabled = enabled,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = PurpleDark
            )
        }
        Text(
            text = "Edit Profil",
            modifier = Modifier.align(Alignment.Center),
            color = PurpleDark,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
    }
}

@Composable
private fun EditProfileForm(
    state: EditProfileUiState,
    showSuccess: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = showSuccess,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            SuccessBanner(
                message = "Perubahan profil berhasil disimpan.",
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        ProfileAvatar(photoUrl = state.photoUrl, size = 96.dp, showBadge = false)

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                FieldLabel("Nama Lengkap")
                ProfileTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    enabled = !state.isSaving,
                    errorText = state.nameError,
                    capitalization = KeyboardCapitalization.Words
                )

                Spacer(Modifier.height(16.dp))

                FieldLabel("Alamat Email")
                ProfileTextField(
                    value = state.email,
                    onValueChange = {},
                    enabled = false,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Terkunci",
                            tint = TextHint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                Text(
                    text = "Alamat email tidak dapat diubah.",
                    color = TextHint,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(Modifier.height(16.dp))

                FieldLabel("Nomor Telepon")
                ProfileTextField(
                    value = state.phone,
                    onValueChange = onPhoneChange,
                    enabled = !state.isSaving,
                    errorText = state.phoneError,
                    keyboardType = KeyboardType.Phone
                )

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurpleDark,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = if (state.isSaving) "Menyimpan..." else "Simpan Perubahan",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = onCancel,
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CancelBg,
                        contentColor = TextDark
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(text = "Batal", fontWeight = FontWeight.Medium, fontSize = 15.sp)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SuccessBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SuccessBg,
        border = BorderStroke(1.dp, SuccessBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = SuccessText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                color = SuccessText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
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
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun ProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = errorText != null,
        supportingText = errorText?.let { message -> { Text(message) } },
        shape = RoundedCornerShape(12.dp),
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = PurpleField,
            unfocusedContainerColor = PurpleField,
            disabledContainerColor = PurpleLocked,
            errorContainerColor = PurpleField,
            focusedIndicatorColor = PurpleMedium,
            unfocusedIndicatorColor = PurpleBorder,
            disabledIndicatorColor = PurpleBorder,
            errorIndicatorColor = MaterialTheme.colorScheme.error,
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark,
            disabledTextColor = TextHint,
            cursorColor = PurpleDark
        )
    )
}

// ---------------- Preview (data contoh HANYA untuk preview) ----------------

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditProfilePreview() {
    ShareBiteTheme {
        EditProfileContent(
            state = EditProfileUiState(
                isLoading = false,
                isLoaded = true,
                name = "Budi Santoso",
                phone = "+62 812-3456-7890",
                email = "budi.santoso@email.com",
                phoneError = "Nomor telepon harus 9 sampai 15 digit."
            ),
            snackbarHostState = remember { SnackbarHostState() },
            showSuccess = false,
            onBack = {}, onNameChange = {}, onPhoneChange = {}, onSave = {}, onRetry = {},
            onSessionInvalid = {}
        )
    }
}