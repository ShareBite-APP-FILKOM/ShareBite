package com.app.sharebite.ui.screens.kelola_permintaan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.PickupStatus
import com.app.sharebite.data.model.RequestDirection

private val BrandPurple = Color(0xFF5D2E7F)
private val BrandPurpleSoft = Color(0xFFF3EBF9)
private val StatusPendingBg = Color(0xFFFFF6DF)
private val StatusPendingFg = Color(0xFF9A6700)
private val StatusConfirmedBg = Color(0xFFE6F6EC)
private val StatusConfirmedFg = Color(0xFF1E7E43)
private val StatusCancelledBg = Color(0xFFFDECEC)
private val StatusCancelledFg = Color(0xFFB42318)

@Composable
fun ManageRequestsScreen(
    viewModel: ManageRequestsViewModel = viewModel(),
    onOutgoingPickupClick: ((Long) -> Unit)? = null,
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showApproveDialog by remember { mutableStateOf(false) }
    var showRejectConfirmDialog by remember { mutableStateOf(false) }
    var showRejectReasonDialog by remember { mutableStateOf(false) }
    var rejectReasonInput by remember { mutableStateOf("") }

    var completingItem by remember { mutableStateOf<ManageRequestItem?>(null) }
    var showCompletedDialog by remember { mutableStateOf(false) }
    var showHistoryScreen by remember { mutableStateOf(false) }

    val openCompleteFor: (ManageRequestItem) -> Unit = { target ->
        completingItem = target
    }

    LaunchedEffect(Unit) {
        viewModel.feedbackEvent.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (showCompletedDialog) {
        CompletedPickupSuccessDialog(
            onDismiss = { showCompletedDialog = false },
            onViewHistory = {
                showCompletedDialog = false
                viewModel.closeDetail()
                showHistoryScreen = true
            }
        )
    }

    if (showHistoryScreen) {
        PickupHistoryScreen(
            viewModel = viewModel,
            onBack = { showHistoryScreen = false }
        )
        return
    }

    val activeCompleteItem = completingItem
    if (activeCompleteItem != null) {
        val isProcessing = uiState.processingPickupIds.contains(activeCompleteItem.pickupId)
        CompletePickupScreen(
            item = activeCompleteItem,
            isProcessing = isProcessing,
            onBack = { completingItem = null },
            onConfirmComplete = { pickupId ->
                viewModel.completeRequest(pickupId)
                completingItem = null
                showCompletedDialog = true
            }
        )
        return
    }

    val activeDetail = uiState.selectedRequest
    if (activeDetail != null) {
        val isProcessing = uiState.processingPickupIds.contains(activeDetail.pickupId)
        val savedReason = uiState.rejectionReasons[activeDetail.pickupId]

        PickupStatusDetailScreen(
            item = activeDetail,
            rejectionReason = savedReason,
            isProcessing = isProcessing,
            snackbarHostState = snackbarHostState,
            onBack = { viewModel.closeDetail() },
            onClickApprove = { showApproveDialog = true },
            onClickReject = {
                rejectReasonInput = ""
                showRejectConfirmDialog = true
            },
            onClickComplete = { openCompleteFor(activeDetail) }
        )

        if (showApproveDialog) {
            AlertDialog(
                onDismissRequest = { if (!isProcessing) showApproveDialog = false },
                icon = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BrandPurpleSoft,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = BrandPurple
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = "Setujui Permintaan?",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Apakah kamu yakin ingin menyetujui permintaan pengambilan makanan ini?"
                    )
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showApproveDialog = false },
                        enabled = !isProcessing
                    ) {
                        Text("Batal")
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showApproveDialog = false
                            viewModel.confirmRequest(activeDetail.pickupId)
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple)
                    ) {
                        Text("Setujui")
                    }
                }
            )
        }

        if (showRejectConfirmDialog) {
            AlertDialog(
                onDismissRequest = { if (!isProcessing) showRejectConfirmDialog = false },
                icon = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusCancelledBg,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = StatusCancelledFg
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = "Tolak Permintaan?",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Apakah kamu yakin ingin menolak permintaan pengambilan makanan ini?"
                    )
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showRejectConfirmDialog = false },
                        enabled = !isProcessing
                    ) {
                        Text("Kembali")
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showRejectConfirmDialog = false
                            showRejectReasonDialog = true
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple)
                    ) {
                        Text("Lanjutkan")
                    }
                }
            )
        }

        if (showRejectReasonDialog) {
            AlertDialog(
                onDismissRequest = { if (!isProcessing) showRejectReasonDialog = false },
                icon = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusCancelledBg,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = StatusCancelledFg
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = "Alasan Penolakan?",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = rejectReasonInput,
                            onValueChange = { rejectReasonInput = it },
                            placeholder = { Text("Isi kolom teks...") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showRejectReasonDialog = false },
                        enabled = !isProcessing
                    ) {
                        Text("Kembali")
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val reason = rejectReasonInput
                            showRejectReasonDialog = false
                            viewModel.cancelRequest(
                                pickupId = activeDetail.pickupId,
                                reason = reason
                            )
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusCancelledFg)
                    ) {
                        Text("Ya, Tolak", color = Color.White)
                    }
                }
            )
        }
        return
    }

    RequestListScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSelectDirection = viewModel::selectDirection,
        onSelectFilter = viewModel::selectFilter,
        onRefresh = viewModel::loadRequests,
        onOpenDetail = { item ->
            if (!item.isOwner && onOutgoingPickupClick != null) {
                onOutgoingPickupClick(item.pickupId)
            } else {
                viewModel.openDetail(item)
            }
        },
        onOpenCompletePickup = openCompleteFor,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestListScreen(
    uiState: ManageRequestsUiState,
    snackbarHostState: SnackbarHostState,
    onSelectDirection: (RequestDirection) -> Unit,
    onSelectFilter: (RequestStatusFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (ManageRequestItem) -> Unit,
    onOpenCompletePickup: (ManageRequestItem) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ShareBite",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandPurple
                        )
                        Text(
                            text = "Aktivitas / Permintaan Masuk",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Muat ulang"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Kelola dan tinjau permintaan makanan yang masuk dari penerima.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DirectionToggleButton(
                    label = "Pengambilan Saya",
                    badgeText = null,
                    selected = uiState.selectedDirection == RequestDirection.OUTGOING,
                    onClick = { onSelectDirection(RequestDirection.OUTGOING) },
                    modifier = Modifier.weight(1f)
                )
                DirectionToggleButton(
                    label = "Permintaan Masuk",
                    badgeText = uiState.items.count {
                        it.direction == RequestDirection.INCOMING &&
                                it.status.equals(
                                    PickupStatus.PENDING,
                                    ignoreCase = true
                                )
                    }.takeIf { it > 0 }?.toString(),
                    selected = uiState.selectedDirection == RequestDirection.INCOMING,
                    onClick = { onSelectDirection(RequestDirection.INCOMING) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedFilter == RequestStatusFilter.ALL,
                    onClick = { onSelectFilter(RequestStatusFilter.ALL) },
                    label = { Text("Semua (${uiState.directionItems.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandPurple,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = uiState.selectedFilter == RequestStatusFilter.PENDING,
                    onClick = { onSelectFilter(RequestStatusFilter.PENDING) },
                    label = { Text("Menunggu (${uiState.pendingCount})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusPendingBg,
                        selectedLabelColor = StatusPendingFg
                    )
                )
                FilterChip(
                    selected = uiState.selectedFilter == RequestStatusFilter.CONFIRMED,
                    onClick = { onSelectFilter(RequestStatusFilter.CONFIRMED) },
                    label = { Text("Disetujui (${uiState.confirmedCount})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StatusConfirmedBg,
                        selectedLabelColor = StatusConfirmedFg
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BrandPurple)
                    }
                }

                uiState.errorMessage != null -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusCancelledBg)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = uiState.errorMessage.orEmpty(),
                                color = StatusCancelledFg,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandPurple)
                            ) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }

                uiState.filteredItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada permintaan makanan pada kategori ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.filteredItems, key = { it.pickupId }) { item ->
                            val isProcessing = uiState.processingPickupIds.contains(item.pickupId)
                            RequestFoodCard(
                                item = item,
                                isProcessing = isProcessing,
                                onReviewClick = { onOpenDetail(item) },
                                onCompleteClick = { onOpenCompletePickup(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionToggleButton(
    label: String,
    badgeText: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) BrandPurple else BrandPurpleSoft,
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else BrandPurple,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeText != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) Color.White else BrandPurple
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) BrandPurple else Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RequestFoodCard(
    item: ManageRequestItem,
    isProcessing: Boolean,
    onReviewClick: () -> Unit,
    onCompleteClick: () -> Unit
) {
    val isPending = item.status.equals(PickupStatus.PENDING, ignoreCase = true)
    val isConfirmed = item.status.equals(PickupStatus.CONFIRMED, ignoreCase = true)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandPurpleSoft)
            ) {
                RequestFoodPhoto(
                    item = item,
                    modifier = Modifier.fillMaxSize()
                )

                if (!item.foodLocation.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = item.foodLocation.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                StatusPillBadge(
                    status = item.status,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.foodName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BrandPurpleSoft
                ) {
                    Text(
                        text = "${item.requestedQuantity} Porsi",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandPurple,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (item.isOwner) "${item.requesterName} • Penerima" else "${item.ownerName} • Pemberi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isPending -> StatusPendingBg
                    isConfirmed -> StatusConfirmedBg
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when {
                        isPending -> (if (item.isOwner) "Menunggu persetujuan darimu sebelum porsi disiapkan untuk penerima." else "Menunggu persetujuan dari pemberi makanan.")
                        isConfirmed -> "Permintaan telah kamu setujui. Menunggu penerima tiba di lokasi pengambilan."
                        else -> "Status permintaan: ${PickupStatus.label(item.status)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isPending -> StatusPendingFg
                        isConfirmed -> StatusConfirmedFg
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Diminta: ${formatRequestDate(item.requestDate)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (isConfirmed && item.isOwner) {
                Button(
                    onClick = onCompleteClick,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Selesaikan Pengambilan", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = onReviewClick,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = if (isPending && item.isOwner) "Tinjau Permintaan" else "Lihat Status Pengambilan",
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickupStatusDetailScreen(
    item: ManageRequestItem,
    rejectionReason: String?,
    isProcessing: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onClickApprove: () -> Unit,
    onClickReject: () -> Unit,
    onClickComplete: () -> Unit
) {
    val normalizedStatus = item.status.lowercase()
    val isPending = normalizedStatus == PickupStatus.PENDING
    val isConfirmed = normalizedStatus == PickupStatus.CONFIRMED
    val isCompleted = normalizedStatus == PickupStatus.COMPLETED
    val isRejected = normalizedStatus == PickupStatus.REJECTED
    val isCancelled = normalizedStatus == PickupStatus.CANCELLED
    val isTerminal = isRejected || isCancelled

    val stepBadgeText = when {
        isRejected -> "Ditolak"
        isCancelled -> "Dibatalkan"
        isCompleted -> "Langkah 4 dari 4"
        isConfirmed -> "Langkah 3 dari 4"
        else -> "Langkah 2 dari 4"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Status Pengambilan",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        RequestFoodPhoto(
                            item = item,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.foodName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (item.isOwner) "Penerima: ${item.requesterName} • ${item.requestedQuantity} Porsi" else "Pemberi: ${item.ownerName} • ${item.requestedQuantity} Porsi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPillBadge(status = item.status)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pemberi: ${item.ownerName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandPurple
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Status Alur Pengambilan",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isTerminal) StatusCancelledBg else BrandPurpleSoft
                            ) {
                                Text(
                                    text = stepBadgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isTerminal) StatusCancelledFg else BrandPurple,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        TimelineStepRow(
                            title = "Permintaan Dikirim",
                            subtitle = "Permintaan ${item.requestedQuantity} porsi telah diterima sistem ShareBite.",
                            timeText = formatRequestDate(item.requestDate),
                            completed = true,
                            active = false
                        )

                        if (isTerminal) {
                            TimelineStepRow(
                                title = if (isRejected) "Ditolak" else "Dibatalkan",
                                subtitle = if (isRejected) {
                                    rejectionReason?.let {
                                        "Permintaan ditolak.\nAlasan Penolakan: $it"
                                    } ?: "Permintaan tidak disetujui."
                                } else {
                                    "Permintaan dibatalkan oleh penerima makanan."
                                },
                                timeText = formatRequestDate(if (isCancelled) item.cancelledAt else item.statusUpdatedAt),
                                completed = false,
                                active = true,
                                isError = true
                            )
                        } else {
                            TimelineStepRow(
                                title = "Menunggu Persetujuan",
                                subtitle = if (isPending) {
                                    "Menunggu konfirmasi persetujuan dari pemberi makanan."
                                } else {
                                    "Permintaan telah ditinjau oleh pemberi makanan."
                                },
                                timeText = formatRequestDate(item.requestDate),
                                completed = !isPending,
                                active = isPending
                            )
                            TimelineStepRow(
                                title = "Disetujui",
                                subtitle = if (isConfirmed || isCompleted) {
                                    "Permintaan disetujui. Silakan ambil makanan sesuai lokasi dan jadwal."
                                } else {
                                    "Pemberi akan mengonfirmasi ketersediaan porsi dan lokasi."
                                },
                                timeText = formatRequestDate(item.approvedAt),
                                completed = isCompleted,
                                active = isConfirmed
                            )
                            TimelineStepRow(
                                title = "Selesai",
                                subtitle = if (isCompleted) {
                                    "Makanan telah berhasil diambil dan diserahkan."
                                } else {
                                    "Konfirmasi serah terima saat makanan diserahkan kepada penerima."
                                },
                                timeText = formatRequestDate(item.completedAt),
                                completed = isCompleted,
                                active = false,
                                isLast = true
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Lokasi & Jadwal Pengambilan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = BrandPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.foodLocation ?: "Lokasi belum dicantumkan",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = BrandPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Batas Waktu Ambil: ${formatRequestDate(item.expiredAt)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (item.isOwner && isPending) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onClickApprove,
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text("Setujui Permintaan", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = onClickReject,
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusCancelledFg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Tolak Permintaan",
                                color = StatusCancelledFg,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else if (item.isOwner && isConfirmed) {
                item {
                    Button(
                        onClick = onClickComplete,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Selesaikan Pengambilan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineStepRow(
    title: String,
    subtitle: String,
    timeText: String,
    completed: Boolean,
    active: Boolean,
    isError: Boolean = false,
    isLast: Boolean = false
) {
    val dotColor = when {
        isError -> StatusCancelledFg
        completed -> BrandPurple
        active -> BrandPurple
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isError -> StatusCancelledBg
                            completed -> BrandPurple
                            active -> BrandPurpleSoft
                            else -> Color.Transparent
                        }
                    )
                    .border(1.5.dp, dotColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isError -> Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = StatusCancelledFg,
                        modifier = Modifier.size(14.dp)
                    )
                    completed -> Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    active -> Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(BrandPurple)
                    )
                }
            }

            if (!isLast) {
                HorizontalDivider(
                    modifier = Modifier
                        .width(2.dp)
                        .height(44.dp),
                    color = if (completed) BrandPurple else MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (completed || active || isError) FontWeight.Bold else FontWeight.Medium,
                    color = if (isError) StatusCancelledFg else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusPillBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status.lowercase()) {
        PickupStatus.CONFIRMED -> StatusConfirmedBg to StatusConfirmedFg
        PickupStatus.COMPLETED -> StatusConfirmedBg to StatusConfirmedFg
        PickupStatus.REJECTED,
        PickupStatus.CANCELLED -> StatusCancelledBg to StatusCancelledFg
        else -> StatusPendingBg to StatusPendingFg
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = PickupStatus.label(status),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}