package com.app.sharebite.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.model.UserProfile
import com.app.sharebite.data.model.UserStats
import com.app.sharebite.ui.components.ShareBiteLoadingState
import com.app.sharebite.ui.components.ShareBiteMessageState
import com.app.sharebite.ui.theme.ShareBiteTheme
import com.app.sharebite.ui.theme.ShareBiteWarning
import kotlinx.coroutines.launch

/**
 * Halaman Profil (dipanggil dari AppNavHost).
 * Composable ini hanya menampilkan state dari ViewModel; tidak ada request API di sini.
 */
@Composable
fun ProfileScreen(
    onEditProfile: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onLoggedOut: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentOnLoggedOut by rememberUpdatedState(onLoggedOut)

    // Muat ulang setiap layar ini tampil (termasuk saat kembali dari Edit Profil).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadProfile()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProfileEvent.ShowMessage -> launch {
                    snackbarHostState.showSnackbar(event.message)
                }
                ProfileEvent.LoggedOut -> currentOnLoggedOut()
            }
        }
    }

    ProfileContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onEditProfile = onEditProfile,
        onOpenHistory = onOpenHistory,
        onOpenNotifications = onOpenNotifications,
        onHelpClick = {
            scope.launch { snackbarHostState.showSnackbar("Halaman bantuan belum tersedia.") }
        },
        onRetry = viewModel::loadProfile,
        onLogoutClick = viewModel::onLogoutClicked,
        onLogoutConfirm = viewModel::confirmLogout,
        onLogoutDismiss = viewModel::onLogoutDismissed,
        onSessionInvalid = onLoggedOut
    )
}

@Composable
internal fun ProfileContent(
    state: ProfileUiState,
    snackbarHostState: SnackbarHostState,
    onEditProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNotifications: () -> Unit,
    onHelpClick: () -> Unit,
    onRetry: () -> Unit,
    onLogoutClick: () -> Unit,
    onLogoutConfirm: () -> Unit,
    onLogoutDismiss: () -> Unit,
    onSessionInvalid: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // Inset sistem sudah ditangani Scaffold di AppNavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            val error = state.error
            val profile = state.profile

            when {
                state.isSessionInvalid -> ShareBiteMessageState(
                    icon = Icons.Outlined.Lock,
                    title = "Sesi tidak valid",
                    message = error?.message.orEmpty(),
                    actionLabel = "Ke Halaman Masuk",
                    onAction = onSessionInvalid
                )

                state.isLoading && profile == null -> ShareBiteLoadingState()

                error != null && profile == null -> ShareBiteMessageState(
                    icon = when (error.type) {
                        ApiErrorType.NO_INTERNET, ApiErrorType.TIMEOUT -> Icons.Outlined.WifiOff
                        else -> Icons.Outlined.ErrorOutline
                    },
                    title = when (error.type) {
                        ApiErrorType.NOT_CONFIGURED -> "Backend belum dikonfigurasi"
                        ApiErrorType.NO_INTERNET, ApiErrorType.TIMEOUT -> "Tidak ada koneksi"
                        else -> "Gagal memuat profil"
                    },
                    message = error.message,
                    actionLabel = "Coba Lagi",
                    onAction = onRetry
                )

                profile != null -> ProfileBody(
                    profile = profile,
                    stats = state.stats,
                    statsFailed = state.statsFailed,
                    onEditProfile = onEditProfile,
                    onOpenHistory = onOpenHistory,
                    onOpenNotifications = onOpenNotifications,
                    onHelpClick = onHelpClick,
                    onRetry = onRetry,
                    onLogoutClick = onLogoutClick
                )
            }

            if (state.isRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }

    if (state.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = onLogoutDismiss,
            title = { Text("Keluar dari akun?") },
            text = { Text("Kamu perlu masuk lagi untuk memakai ShareBite.") },
            confirmButton = {
                TextButton(onClick = onLogoutConfirm) {
                    Text("Keluar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onLogoutDismiss) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ProfileBody(
    profile: UserProfile,
    stats: UserStats?,
    statsFailed: Boolean,
    onEditProfile: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNotifications: () -> Unit,
    onHelpClick: () -> Unit,
    onRetry: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        // ---------- Header ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ShareBite",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                Text(
                    text = "Profil",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenNotifications) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifikasi",
                    tint = colors.primary
                )
            }
        }

        // ---------- Identitas ----------
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProfileAvatar(photoUrl = profile.photoUrl, size = 104.dp, showBadge = true)

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = profile.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = profile.email,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            if (profile.phone.isNotBlank()) {
                Text(
                    text = profile.phone,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onEditProfile,
                shape = RoundedCornerShape(50)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Profil", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ---------- Statistik ----------
        ProfileSectionTitle(title = "Statistik Dampak Kebaikan", chipText = "Bulan Ini")
        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                badgeText = "Pemberi Aktif",
                badgeContainer = colors.primaryContainer,
                badgeContent = colors.primary,
                icon = Icons.Outlined.VolunteerActivism,
                iconContainer = colors.primaryContainer,
                iconTint = colors.primary,
                value = stats?.let { "${it.sharedPortions} Porsi" } ?: "-",
                valueColor = colors.primary,
                caption = "Total Makanan Dibagikan",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                badgeText = "Penyelamat",
                badgeContainer = colors.tertiaryContainer,
                badgeContent = colors.onTertiaryContainer,
                icon = Icons.Filled.Eco,
                iconContainer = colors.tertiaryContainer,
                iconTint = ShareBiteWarning,
                value = stats?.let { "${it.receivedPortions} Porsi" } ?: "-",
                valueColor = ShareBiteWarning,
                caption = "Total Makanan Diambil",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (stats != null) {
            SavedFoodBanner(savedKg = stats.savedFoodKg, icon = Icons.Filled.Eco)
        } else if (statsFailed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Statistik belum dapat dimuat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRetry) { Text("Muat ulang") }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ---------- Pengaturan & Akun ----------
        ProfileSectionTitle(title = "Pengaturan & Akun")
        Spacer(modifier = Modifier.height(10.dp))

        ProfileMenuCard(
            items = listOf(
                ProfileMenuItem(
                    icon = Icons.Outlined.Person,
                    title = "Edit Profil",
                    subtitle = "Ubah nama, foto, kontak",
                    onClick = onEditProfile
                ),
                ProfileMenuItem(
                    icon = Icons.Outlined.History,
                    title = "Riwayat Aktivitas",
                    subtitle = "Lihat rekam jejak berbagi & pengambilan",
                    onClick = onOpenHistory
                ),
                ProfileMenuItem(
                    icon = Icons.Outlined.Notifications,
                    title = "Notifikasi & Pengingat",
                    subtitle = "Atur info makanan baru & aktivitas",
                    onClick = onOpenNotifications
                ),
                ProfileMenuItem(
                    icon = Icons.Outlined.Info,
                    title = "Bantuan & Panduan Berbagi",
                    subtitle = "Standar keamanan & etika berbagi",
                    onClick = onHelpClick
                )
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ---------- Keluar ----------
        Surface(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.errorContainer.copy(alpha = 0.6f)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keluar Akun",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.error
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ---------------- Preview (data contoh HANYA untuk preview) ----------------

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ProfileScreenPreview() {
    ShareBiteTheme {
        ProfileContent(
            state = ProfileUiState(
                isLoading = false,
                profile = UserProfile("u1", "Budi Santoso", "budi.santoso@email.com", "+62 812-3456-7890", null),
                stats = UserStats(sharedPortions = 28, receivedPortions = 14, savedFoodKg = 21.4)
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onEditProfile = {}, onOpenHistory = {}, onOpenNotifications = {}, onHelpClick = {},
            onRetry = {}, onLogoutClick = {}, onLogoutConfirm = {}, onLogoutDismiss = {},
            onSessionInvalid = {}
        )
    }
}