package com.app.sharebite.ui.screens.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharebite.data.model.ManageRequestItem
import com.example.sharebite.data.model.PickupStatus
import com.example.sharebite.data.model.RequestDirection
import com.example.sharebite.ui.screens.kelola_permintaan.ManageRequestsViewModel
import com.app.sharebite.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    viewModel: ManageRequestsViewModel = viewModel(),
    onOpenDetail: (ManageRequestItem) -> Unit = {},
    onOpenComplete: (ManageRequestItem) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedDirection by remember { mutableStateOf(RequestDirection.INCOMING) }

    val activeItems = remember(uiState.items, selectedDirection) {
        uiState.items.filter { item ->
            val isFinished = item.status.equals(PickupStatus.COMPLETED, ignoreCase = true) ||
                    item.status.equals(PickupStatus.CANCELLED, ignoreCase = true)
            !isFinished && item.direction == selectedDirection
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Aktivitas",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteTextPrimary
                        )
                        Text(
                            text = if (subtitle.isNotBlank()) subtitle else "Kelola permintaan dan status donasi aktif",
                            style = MaterialTheme.typography.labelMedium,
                            color = ShareBiteTextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadRequests() }) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifikasi",
                            tint = ShareBiteTextPrimary
                        )
                    }
                    IconButton(onClick = { viewModel.loadRequests() }) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(ShareBiteDarkPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Profil",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ShareBiteBackground
                )
            )
        },
        containerColor = ShareBiteBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ShareBiteLavender.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TabButton(
                        text = "Permintaan Masuk",
                        selected = selectedDirection == RequestDirection.INCOMING,
                        onClick = { selectedDirection = RequestDirection.INCOMING },
                        modifier = Modifier.weight(1f)
                    )
                    TabButton(
                        text = "Pengambilan Saya",
                        selected = selectedDirection == RequestDirection.OUTGOING,
                        onClick = { selectedDirection = RequestDirection.OUTGOING },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ShareBiteDarkPurple)
                    }
                }

                activeItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Tidak ada aktivitas aktif saat ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ShareBiteTextSecondary
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(activeItems, key = { it.pickupId }) { item ->
                            val isPending = item.status.equals(PickupStatus.PENDING, ignoreCase = true)
                            val isConfirmed = item.status.equals(PickupStatus.CONFIRMED, ignoreCase = true)
                            
                            ActivityCardItem(
                                item = item,
                                primaryActionLabel = when {
                                    isPending && item.isOwner -> "Tinjau Permintaan"
                                    isConfirmed && item.isOwner -> "Konfirmasi Serah Terima"
                                    else -> "Lihat Status Pengambilan"
                                },
                                onPrimaryAction = {
                                    if (isConfirmed && item.isOwner) {
                                        onOpenComplete(item)
                                    } else {
                                        onOpenDetail(item)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) ShareBiteDarkPurple else Color.Transparent,
        modifier = modifier.height(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else ShareBiteTextSecondary
            )
        }
    }
}

@Composable
private fun ActivityCardItem(
    item: ManageRequestItem,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit
) {
    val isPending = item.status.equals(PickupStatus.PENDING, ignoreCase = true)
    val statusLabel = PickupStatus.label(item.status)
    val statusBg = if (isPending) Color(0xFFFFF6DF) else Color(0xFFE6F6EC)
    val statusFg = if (isPending) Color(0xFF9A6700) else Color(0xFF1E7E43)

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ShareBiteLavender.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = ShareBiteWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShareBiteLavender),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.foodName.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = ShareBiteDarkPurple,
                        fontSize = 16.sp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.foodName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteTextPrimary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusBg
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Pemohon: ${item.requesterName}",
                        fontSize = 12.5.sp,
                        color = ShareBiteTextSecondary
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Jadwal: ${item.requestDate}",
                        fontSize = 11.5.sp,
                        color = ShareBiteTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(color = ShareBiteLavender.copy(alpha = 0.5f), thickness = 1.dp)

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ShareBiteLavender.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "${item.requestedQuantity} Porsi",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ShareBiteDarkPurple,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Button(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ShareBiteDarkPurple),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = primaryActionLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
