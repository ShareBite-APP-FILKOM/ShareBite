package com.app.sharebite.ui.screens.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.PickupStatus
import com.app.sharebite.data.model.RequestDirection
import com.app.sharebite.ui.screens.kelola_permintaan.ManageRequestsViewModel
import com.app.sharebite.ui.theme.*

private enum class HistoryCategory {
    GIVEN,   // Makanan Diberikan
    TAKEN    // Makanan Diambil
}

private enum class HistoryFilter {
    ALL,
    FAVORITE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    viewModel: ManageRequestsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()

    var selectedCategory by remember { mutableStateOf(HistoryCategory.GIVEN) }
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }

    // Dialog states
    var itemToDelete by remember { mutableStateOf<ManageRequestItem?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    // Local items list so we can remove deleted items instantly
    var localItems by remember(uiState.items) { mutableStateOf(uiState.items) }

    val filteredItems = remember(localItems, selectedCategory, selectedFilter, favoriteIds) {
        val categoryFiltered = localItems.filter { item ->
            val isFinished = item.status.equals(PickupStatus.COMPLETED, ignoreCase = true) ||
                    item.status.equals(PickupStatus.REJECTED, ignoreCase = true) ||
                    item.status.equals(PickupStatus.CANCELLED, ignoreCase = true) ||
                    item.status.equals("completed", ignoreCase = true) ||
                    item.status.equals("rejected", ignoreCase = true) ||
                    item.status.equals("cancelled", ignoreCase = true) ||
                    item.status.equals("dibatalkan", ignoreCase = true)

            val matchesCategory = when (selectedCategory) {
                HistoryCategory.GIVEN -> item.isOwner || item.direction == RequestDirection.INCOMING
                HistoryCategory.TAKEN -> !item.isOwner || item.direction == RequestDirection.OUTGOING
            }
            isFinished && matchesCategory
        }

        when (selectedFilter) {
            HistoryFilter.ALL -> categoryFiltered
            HistoryFilter.FAVORITE -> categoryFiltered.filter { favoriteIds.contains(it.pickupId) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Riwayat",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteTextPrimary
                        )
                        Text(
                            text = if (subtitle.isNotBlank()) subtitle else "Riwayat Berbagi Makanan",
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

            // Tab Makanan Diberikan vs Makanan Diambil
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
                        text = "Makanan Diberikan",
                        selected = selectedCategory == HistoryCategory.GIVEN,
                        onClick = { selectedCategory = HistoryCategory.GIVEN },
                        modifier = Modifier.weight(1f)
                    )
                    TabButton(
                        text = "Makanan Diambil",
                        selected = selectedCategory == HistoryCategory.TAKEN,
                        onClick = { selectedCategory = HistoryCategory.TAKEN },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Filter Chips: Semua & Favorit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedFilter == HistoryFilter.ALL,
                    onClick = { selectedFilter = HistoryFilter.ALL },
                    label = { Text("Semua") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ShareBiteDarkPurple,
                        selectedLabelColor = Color.White,
                        containerColor = ShareBiteSurface,
                        labelColor = ShareBiteTextPrimary
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                FilterChip(
                    selected = selectedFilter == HistoryFilter.FAVORITE,
                    onClick = { selectedFilter = HistoryFilter.FAVORITE },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (selectedFilter == HistoryFilter.FAVORITE) Color.White else ShareBiteError
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Favorit")
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ShareBiteDarkPurple,
                        selectedLabelColor = Color.White,
                        containerColor = ShareBiteSurface,
                        labelColor = ShareBiteTextPrimary
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ShareBiteDarkPurple)
                    }
                }

                filteredItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Belum ada riwayat dalam kategori ini.",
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
                        items(filteredItems, key = { it.pickupId }) { item ->
                            val isFav = favoriteIds.contains(item.pickupId)
                            HistoryCardItem(
                                item = item,
                                isFavorite = isFav,
                                onToggleFavorite = {
                                    viewModel.toggleFavorite(item.pickupId)
                                },
                                onDelete = {
                                    itemToDelete = item
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteDialog && itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { if (!showSuccessDialog) showDeleteDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = ShareBiteWhite,
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(ShareBiteError.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = ShareBiteError,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Hapus Riwayat?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ShareBiteTextPrimary
                    )
                }
            },
            text = {
                Text(
                    text = "Riwayat ini akan dihapus dari daftar riwayatmu. Data pengguna lain tidak akan terpengaruh.",
                    fontSize = 13.5.sp,
                    color = ShareBiteTextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showDeleteDialog = false
                            itemToDelete = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, ShareBiteLavender)
                    ) {
                        Text("Batal", color = ShareBiteTextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            itemToDelete?.let { target ->
                                viewModel.deleteRequest(target.pickupId)
                                localItems = localItems.filter { it.pickupId != target.pickupId }
                            }
                            showDeleteDialog = false
                            showSuccessDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ShareBiteError)
                    ) {
                        Text("Hapus", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )
    }

    // Success Dialog ("Riwayat Berhasil Dihapus!")
    if (showSuccessDialog) {
        Dialog(onDismissRequest = { showSuccessDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = ShareBiteWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color(0xFFE6F6EC), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF1E7E43),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Riwayat Berhasil Dihapus!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ShareBiteTextPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Terima kasih telah berbagi!",
                        fontSize = 13.5.sp,
                        color = ShareBiteTextSecondary
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            showSuccessDialog = false
                            itemToDelete = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ShareBiteDarkPurple)
                    ) {
                        Text(
                            text = "Lihat Riwayat",
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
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
private fun HistoryCardItem(
    item: ManageRequestItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val isCompleted = item.status.equals(PickupStatus.COMPLETED, ignoreCase = true)
    val statusLabel = PickupStatus.label(item.status)
    val statusBg = if (isCompleted) Color(0xFFE6F6EC) else Color(0xFFFDECEC)
    val statusFg = if (isCompleted) Color(0xFF1E7E43) else Color(0xFFB42318)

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
                // Thumbnail Box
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
                        text = "Penerima: ${item.requesterName}",
                        fontSize = 12.5.sp,
                        color = ShareBiteTextSecondary
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = item.requestDate,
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
                // Portion Badge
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Favorite icon button
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorit",
                            tint = if (isFavorite) ShareBiteError else ShareBiteTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Delete icon button
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Hapus",
                            tint = ShareBiteTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
