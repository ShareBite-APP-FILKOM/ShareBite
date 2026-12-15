package com.app.sharebite.ui.screens.kelola_permintaan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.PickupStatus

private val HistoryBrandPurple = Color(0xFF5D2E7F)
private val HistoryCompletedBg = Color(0xFFE6F6EC)
private val HistoryCompletedFg = Color(0xFF1E7E43)
private val HistoryCancelledBg = Color(0xFFFDECEC)
private val HistoryCancelledFg = Color(0xFFB42318)

private enum class HistoryFilter {
    ALL,
    COMPLETED,
    REJECTED,
    CANCELLED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickupHistoryScreen(
    viewModel: ManageRequestsViewModel = viewModel(),
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }

    val historyItems = remember(uiState.items, selectedFilter) {
        val finished = uiState.items.filter {
            it.status.equals(PickupStatus.COMPLETED, ignoreCase = true) ||
                    it.status.equals(PickupStatus.CANCELLED, ignoreCase = true) ||
                    it.status.equals(PickupStatus.REJECTED, ignoreCase = true)
        }
        when (selectedFilter) {
            HistoryFilter.ALL -> finished
            HistoryFilter.COMPLETED -> finished.filter {
                it.status.equals(PickupStatus.COMPLETED, ignoreCase = true)
            }
            HistoryFilter.REJECTED -> finished.filter {
                it.status.equals(PickupStatus.REJECTED, ignoreCase = true)
            }
            HistoryFilter.CANCELLED -> finished.filter {
                it.status.equals(PickupStatus.CANCELLED, ignoreCase = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Riwayat Pengambilan",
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
                },
                actions = {
                    IconButton(onClick = { viewModel.loadRequests() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Muat ulang"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == HistoryFilter.ALL,
                    onClick = { selectedFilter = HistoryFilter.ALL },
                    label = { Text("Semua") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HistoryBrandPurple,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = selectedFilter == HistoryFilter.COMPLETED,
                    onClick = { selectedFilter = HistoryFilter.COMPLETED },
                    label = { Text("Selesai") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HistoryCompletedBg,
                        selectedLabelColor = HistoryCompletedFg
                    )
                )
                FilterChip(
                    selected = selectedFilter == HistoryFilter.REJECTED,
                    onClick = { selectedFilter = HistoryFilter.REJECTED },
                    label = { Text("Ditolak") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HistoryCancelledBg,
                        selectedLabelColor = HistoryCancelledFg
                    )
                )
                FilterChip(
                    selected = selectedFilter == HistoryFilter.CANCELLED,
                    onClick = { selectedFilter = HistoryFilter.CANCELLED },
                    label = { Text("Dibatalkan") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HistoryCancelledBg,
                        selectedLabelColor = HistoryCancelledFg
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
                        CircularProgressIndicator(color = HistoryBrandPurple)
                    }
                }

                historyItems.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada riwayat pengambilan pada filter ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(historyItems, key = { it.pickupId }) { item ->
                            HistoryItemCard(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(item: ManageRequestItem) {
    val isCompleted = item.status.equals(PickupStatus.COMPLETED, ignoreCase = true)
    val (badgeBg, badgeFg) = if (isCompleted) {
        HistoryCompletedBg to HistoryCompletedFg
    } else {
        HistoryCancelledBg to HistoryCancelledFg
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            RequestFoodPhoto(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            )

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
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = PickupStatus.label(item.status),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (item.isOwner) "Penerima: ${item.requesterName} • ${item.requestedQuantity} Porsi" else "Pemberi: ${item.ownerName} • ${item.requestedQuantity} Porsi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Lokasi: ${item.foodLocation ?: "-"} • ${formatRequestDate(item.requestDate)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}