package com.app.sharebite.ui.screens.notification

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.model.NotificationItem
import com.app.sharebite.data.model.NotificationType
import com.app.sharebite.data.remote.ApiConfig
import com.app.sharebite.ui.components.ShareBiteLoadingState
import com.app.sharebite.ui.components.ShareBiteMessageState
import com.app.sharebite.ui.theme.ShareBiteTheme
import kotlinx.coroutines.launch

/**
 * Halaman Notifikasi (entry point yang dipanggil dari AppNavHost).
 * Composable ini hanya menghubungkan ViewModel -> UI. Tidak ada request API di sini.
 */
@Composable
fun NotificationScreen(
    onBack: () -> Unit = {},
    onOpenRequestDetail: (String) -> Unit = {},
    onOpenPickupStatus: (String) -> Unit = {},
    onSessionExpired: () -> Unit = {},
    viewModel: NotificationViewModel = viewModel(factory = NotificationViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentOpenDetail by rememberUpdatedState(onOpenRequestDetail)
    val currentOpenStatus by rememberUpdatedState(onOpenPickupStatus)

    // Mengamati event sekali-pakai dari ViewModel (navigasi & pesan).
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is NotificationEvent.OpenRequestDetail -> currentOpenDetail(event.requestId)
                is NotificationEvent.OpenPickupStatus -> currentOpenStatus(event.requestId)
                is NotificationEvent.ShowMessage -> launch {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    NotificationContent(
        state = state,
        snackbarHostState = snackbarHostState,
        markAllEnabled = ApiConfig.MARK_ALL_READ_SUPPORTED,
        onBack = onBack,
        onRefresh = viewModel::loadNotifications,
        onMarkAllRead = viewModel::markAllAsRead,
        onItemClick = viewModel::onNotificationClicked,
        onSessionExpired = onSessionExpired
    )
}

/** Versi stateless dari halaman (mudah di-preview dan diuji). */
@Composable
internal fun NotificationContent(
    state: NotificationUiState,
    snackbarHostState: SnackbarHostState,
    markAllEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onMarkAllRead: () -> Unit,
    onItemClick: (NotificationItem) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // Inset status bar sudah ditangani Scaffold di AppNavHost.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NotificationTopBar(
                state = state,
                markAllEnabled = markAllEnabled,
                onBack = onBack,
                onRefresh = onRefresh,
                onMarkAllRead = onMarkAllRead
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            val error = state.error

            when {
                state.isSessionExpired -> ShareBiteMessageState(
                    icon = Icons.Outlined.Lock,
                    title = "Sesi berakhir",
                    message = error?.message.orEmpty(),
                    actionLabel = "Masuk Kembali",
                    onAction = onSessionExpired
                )

                state.isLoading && state.items.isEmpty() -> ShareBiteLoadingState()

                error != null && state.items.isEmpty() -> ShareBiteMessageState(
                    icon = when (error.type) {
                        ApiErrorType.NO_INTERNET, ApiErrorType.TIMEOUT -> Icons.Outlined.WifiOff
                        else -> Icons.Outlined.ErrorOutline
                    },
                    title = when (error.type) {
                        ApiErrorType.NOT_CONFIGURED -> "Backend belum dikonfigurasi"
                        ApiErrorType.NO_INTERNET, ApiErrorType.TIMEOUT -> "Tidak ada koneksi"
                        else -> "Gagal memuat notifikasi"
                    },
                    message = error.message,
                    actionLabel = "Coba Lagi",
                    onAction = onRefresh
                )

                state.items.isEmpty() -> ShareBiteMessageState(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "Belum ada notifikasi",
                    message = "Notifikasi permintaan dan pengambilan makanan akan muncul di sini."
                )

                else -> NotificationList(
                    state = state,
                    onItemClick = onItemClick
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
}

@Composable
private fun NotificationTopBar(
    state: NotificationUiState,
    markAllEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onMarkAllRead: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = "Notifikasi",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (markAllEnabled) {
            IconButton(
                onClick = onMarkAllRead,
                enabled = state.unreadCount > 0 && !state.isMarkingAll
            ) {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = "Tandai semua sudah dibaca",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        IconButton(
            onClick = onRefresh,
            enabled = !state.isRefreshing && !state.isLoading
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Muat ulang",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun NotificationList(
    state: NotificationUiState,
    onItemClick: (NotificationItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        state.sections.forEach { section ->
            item(key = "header_${section.group.name}") {
                NotificationSectionHeader(
                    label = section.group.label,
                    unreadCount = section.unreadCount
                )
            }

            items(
                items = section.items,
                key = { "notification_${it.id}" }
            ) { notification ->
                NotificationCard(
                    item = notification,
                    isProcessing = notification.id in state.processingIds,
                    onClick = { onItemClick(notification) }
                )
            }
        }
    }
}

// ---------------- Preview (data contoh HANYA untuk preview) ----------------

private fun previewItems(): List<NotificationItem> {
    val now = System.currentTimeMillis()
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return listOf(
        NotificationItem("1", "Permintaan Baru Masuk",
            "Dimas Anggara mengajukan 1 porsi Nasi Kotak Ayam Bakar.",
            NotificationType.NEW_REQUEST, false, now - 10 * minute, "req-1"),
        NotificationItem("2", "Pengingat Pengambilan Makanan",
            "Waktunya mengambil Nasi Kotak di Gedung F FILKOM UB sebelum 18.00 WIB.",
            NotificationType.PICKUP_REMINDER, false, now - 45 * minute, "req-2"),
        NotificationItem("3", "Permintaan Makanan Disetujui",
            "Resto Sambal Hijau menyetujui permintaanmu. Tiket pengambilan kini aktif.",
            NotificationType.REQUEST_APPROVED, true, now - 2 * hour, "req-3"),
        NotificationItem("4", "Permintaan Belum Disetujui",
            "Maaf, permintaan Pisang Cavendish tidak dapat disetujui karena kuota habis.",
            NotificationType.REQUEST_REJECTED, true, now - day, "req-4"),
        NotificationItem("5", "Pengambilan Selesai",
            "Kamu telah menerima 1 porsi Snack Box. Terima kasih telah mengurangi limbah makanan.",
            NotificationType.PICKUP_COMPLETED, true, now - 2 * day, "req-5")
    )
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun NotificationScreenPreview() {
    val items = previewItems()
    val now = System.currentTimeMillis()
    val sections = items.groupBy { notificationGroupOf(it.createdAt, now) }.map {
        NotificationSection(it.key, it.value)
    }
    ShareBiteTheme {
        NotificationContent(
            state = NotificationUiState(isLoading = false, items = items, sections = sections),
            snackbarHostState = remember { SnackbarHostState() },
            markAllEnabled = true,
            onBack = {},
            onRefresh = {},
            onMarkAllRead = {},
            onItemClick = {},
            onSessionExpired = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationEmptyPreview() {
    ShareBiteTheme {
        NotificationContent(
            state = NotificationUiState(isLoading = false),
            snackbarHostState = remember { SnackbarHostState() },
            markAllEnabled = false,
            onBack = {},
            onRefresh = {},
            onMarkAllRead = {},
            onItemClick = {},
            onSessionExpired = {}
        )
    }
}