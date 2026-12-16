package com.app.sharebite.ui.screens.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.sharebite.data.model.PickupStatus
import com.app.sharebite.ui.screens.kelola_permintaan.ManageRequestsViewModel
import com.app.sharebite.ui.screens.kelola_permintaan.RequestFoodPhoto
import com.app.sharebite.ui.screens.kelola_permintaan.formatRequestDate
import com.app.sharebite.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(
    pickupId: Long,
    onViewHistory: () -> Unit,
    onGoHome: () -> Unit,
    onBack: () -> Unit
) {
    val viewModel: ManageRequestsViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    val item = uiState.items.firstOrNull {
        it.pickupId == pickupId
    }

    Scaffold(
        containerColor = ShareBiteBackground,
        topBar = {
            TopAppBar(
                title = { Text("Detail Riwayat") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ShareBiteBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = ShareBiteDarkPurple
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    Text(
                        uiState.errorMessage ?: "Gagal memuat riwayat."
                    )

                    Button(onClick = { viewModel.loadRequests() }) {
                        Text("Muat Ulang")
                    }
                }

                item == null -> {
                    Text(
                        "Riwayat tidak ditemukan atau telah dihapus."
                    )

                    Button(onClick = onViewHistory) {
                        Text("Kembali ke Riwayat")
                    }
                }

                else -> {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = ShareBiteWhite
                        ),
                        border = BorderStroke(1.dp, ShareBiteLavender)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RequestFoodPhoto(
                                item = item,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                            )

                            Text(
                                item.foodName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                PickupStatus.label(item.status),
                                color = ShareBiteDarkPurple,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text("${item.requestedQuantity} Porsi")

                            Text("Pemberi: ${item.ownerName}")
                            Text("Penerima: ${item.requesterName}")

                            HorizontalDivider()

                            Text(
                                "Lokasi: " +
                                    (item.foodLocation
                                        ?.takeIf { it.isNotBlank() }
                                        ?: "Belum tersedia")
                            )

                            Text(
                                "Tanggal permintaan: " +
                                    formatRequestDate(item.requestDate)
                            )

                            item.foodDescription
                                ?.takeIf { it.isNotBlank() }
                                ?.let { Text(it) }

                            item.rejectionReason
                                ?.takeIf { it.isNotBlank() }
                                ?.let {
                                    Text(
                                        "Alasan penolakan: $it",
                                        color = ShareBiteError
                                    )
                                }
                        }
                    }

                    Button(
                        onClick = onViewHistory,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShareBiteDarkPurple
                        )
                    ) {
                        Text("Lihat Riwayat", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onGoHome,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Kembali ke Beranda")
                    }
                }
            }
        }
    }
}