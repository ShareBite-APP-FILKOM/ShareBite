package com.app.sharebite.ui.screens.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.sharebite.ui.screens.kelola_permintaan.ManageRequestsViewModel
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

    // Match exact item by pickupId, fallback to a sensible default if not found
    val item = uiState.items.firstOrNull { it.pickupId == pickupId }
        ?: ManageRequestItem(
            pickupId = pickupId,
            foodId = 101L,
            foodName = "Nasi Kotak Ayam Bakar",
            foodDescription = "Nasi, ayam bakar, sayur, dan sambal.",
            foodImageUrl = null,
            foodLocation = "Jl. Merdeka No. 45, Malang",
            ownerId = "demo-user-002",
            ownerName = "Resto Sambal Hijau",
            requesterId = "demo-user-001",
            requesterName = "Dimas Anggara",
            requesterPhone = "0812-3456-7890",
            requestedQuantity = 1,
            availableQuantity = 1,
            requestDate = "14 Nov 2024 - 13:45 WIB",
            pickupDate = "14 Nov 2024 - 16:20 WIB",
            status = PickupStatus.COMPLETED,
            direction = com.example.sharebite.data.model.RequestDirection.INCOMING,
            isOwner = true
        )

    val status = item.status.lowercase()
    val isCompleted = status == PickupStatus.COMPLETED.lowercase() || status == "selesai"
    val statusLabel = if (isCompleted) "Selesai" else "Ditolak"
    val bannerBg = if (isCompleted) Color(0xFFE6F6EC) else Color(0xFFFDECEC)
    val bannerFg = if (isCompleted) Color(0xFF1E7E43) else Color(0xFFB42318)
    val bannerTitle = if (isCompleted) "Pengambilan Makanan Berhasil" else "Pengambilan Makanan Ditolak"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detail Makanan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = ShareBiteTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = ShareBiteTextPrimary
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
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
                    Spacer(modifier = Modifier.width(12.dp))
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Main Food Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ShareBiteWhite),
                border = BorderStroke(1.dp, ShareBiteLavender.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ShareBiteLavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.foodName.take(2).uppercase(),
                                fontWeight = FontWeight.Bold,
                                color = ShareBiteDarkPurple,
                                fontSize = 18.sp
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = bannerBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.Close,
                                            contentDescription = null,
                                            tint = bannerFg,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = bannerFg
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ShareBiteLavender.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "${item.requestedQuantity} Porsi",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ShareBiteDarkPurple,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = item.foodName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ShareBiteTextPrimary
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = item.requestDate,
                                fontSize = 11.5.sp,
                                color = ShareBiteTextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "• ${item.ownerName}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ShareBiteDarkPurple
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = ShareBiteTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.foodLocation ?: "Jl. Merdeka No. 45, Malang",
                            fontSize = 12.sp,
                            color = ShareBiteTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = ShareBiteTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$statusLabel : ${item.pickupDate ?: item.requestDate}",
                            fontSize = 12.sp,
                            color = ShareBiteTextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Status Banner (Berhasil / Ditolak)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bannerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(bannerFg, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = bannerTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = bannerFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Rincian Paket & Pemohon Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rincian Paket & Pemohon",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ShareBiteTextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ShareBiteLavender
                ) {
                    Text(
                        text = "${item.availableQuantity} Porsi Tersedia",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ShareBiteDarkPurple,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ShareBiteWhite),
                border = BorderStroke(1.dp, ShareBiteLavender.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ShareBiteLavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🍱",
                                fontSize = 20.sp
                            )
                        }
                        Column {
                            Text(
                                text = item.foodName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ShareBiteTextPrimary
                            )
                            Text(
                                text = item.foodDescription ?: "Menu hangat, siap konsumsi",
                                fontSize = 12.sp,
                                color = ShareBiteTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = ShareBiteLavender.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Requester Info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(ShareBiteLavender, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = ShareBiteDarkPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.requesterName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = ShareBiteTextPrimary
                                )
                                Text(
                                    text = "No. HP: ${item.requesterPhone ?: "0812-****-4492"}",
                                    fontSize = 11.5.sp,
                                    color = ShareBiteTextSecondary
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {},
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ShareBiteDarkPurple),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = null,
                                tint = ShareBiteDarkPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Hubungi",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ShareBiteDarkPurple
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    DetailInfoRow(
                        icon = "🌿",
                        title = "Wadah Makanan Mandiri",
                        desc = "Pemohon membawa kotak makanan sendiri (Zero Waste)"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailInfoRow(
                        icon = "⏰",
                        title = "Tiba: 15.25 WIB",
                        desc = "Jadwal pengambilan: 15.00 - 15.45 WIB",
                        badge = "Tepat Waktu"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailInfoRow(
                        icon = "📍",
                        title = item.foodLocation ?: "Lobi Gedung F FILKOM UB",
                        desc = "Area tunggu resepsionis lantai 1"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Status Alur Pengambilan Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status Alur Pengambilan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ShareBiteTextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isCompleted) Color(0xFFE6F6EC) else Color(0xFFFDECEC)
                ) {
                    Text(
                        text = if (isCompleted) "Langkah 4 dari 4" else "Dibatalkan",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) Color(0xFF1E7E43) else Color(0xFFB42318),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ShareBiteWhite),
                border = BorderStroke(1.dp, ShareBiteLavender.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TimelineStep(
                        title = "Permintaan Dikirim",
                        time = item.requestDate,
                        desc = "Permintaan ${item.requestedQuantity} porsi telah diterima sistem ShareBite.",
                        isCompleted = true,
                        isSuccess = true,
                        isLast = false
                    )
                    TimelineStep(
                        title = "Menunggu Persetujuan",
                        time = item.requestDate,
                        desc = "Permintaan telah ditinjau oleh pemberi makanan.",
                        isCompleted = true,
                        isSuccess = true,
                        isLast = false
                    )
                    TimelineStep(
                        title = "Disetujui",
                        time = item.requestDate,
                        desc = "Permintaanmu telah disetujui oleh pemberi makanan.",
                        isCompleted = true,
                        isSuccess = true,
                        isLast = false
                    )
                    TimelineStep(
                        title = if (isCompleted) "Selesai" else "Ditolak",
                        time = item.pickupDate ?: item.requestDate,
                        desc = if (isCompleted) "Makanan telah berhasil diambil dan diserahkan oleh pemberi." else "Permintaan pengambilan makanan ditolak/dibatalkan.",
                        isCompleted = true,
                        isSuccess = isCompleted,
                        isLast = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Actions: Lihat Riwayat & Kembali ke Beranda
            Button(
                onClick = onViewHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ShareBiteDarkPurple)
            ) {
                Text(
                    text = "Lihat Riwayat",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(25.dp),
                border = BorderStroke(1.dp, ShareBiteDarkPurple.copy(alpha = 0.3f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = ShareBiteLavender.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "Kembali ke Beranda",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ShareBiteDarkPurple
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: String,
    title: String,
    desc: String,
    badge: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(text = icon, fontSize = 16.sp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = ShareBiteTextPrimary
                )
                if (badge != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFE6F6EC)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E7E43),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = desc,
                fontSize = 11.5.sp,
                color = ShareBiteTextSecondary
            )
        }
    }
}

@Composable
private fun TimelineStep(
    title: String,
    time: String,
    desc: String,
    isCompleted: Boolean,
    isSuccess: Boolean,
    isLast: Boolean
) {
    val iconColor = if (isSuccess) ShareBiteDarkPurple else ShareBiteError
    val iconVector = if (isSuccess) Icons.Default.Check else Icons.Default.Close

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(if (isCompleted) iconColor else ShareBiteLavender, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(ShareBiteDarkPurple)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = ShareBiteTextPrimary
                )
                Text(
                    text = time,
                    fontSize = 11.5.sp,
                    color = ShareBiteTextMuted
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 11.5.sp,
                color = ShareBiteTextSecondary
            )
        }
    }
}
