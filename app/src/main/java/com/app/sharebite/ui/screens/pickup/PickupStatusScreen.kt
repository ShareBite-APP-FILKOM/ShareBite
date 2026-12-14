package com.app.sharebite.ui.screens.pickup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import com.app.sharebite.R
import com.app.sharebite.data.local.AppDatabase
import com.app.sharebite.data.local.entity.FoodEntity
import com.app.sharebite.data.local.entity.RequestEntity
import com.app.sharebite.ui.theme.Epilogue
import com.app.sharebite.ui.theme.Manrope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SBg = Color(0xFFFEF7FF)
private val SPurple = Color(0xFF59317E)
private val SInk = Color(0xFF1E1A23)
private val SMuted = Color(0xFF4B444F)
private val SPale = Color(0xFFF4EBF9)
private val SLavender = Color(0xFFE9DFF1)
private val SGold = Color(0xFFFFDF93)
private val SGoldInk = Color(0xFF765900)
private val SGreen = Color(0xFF46632A)
private val SGreenBg = Color(0xFFE5EFD4)
private val SRed = Color(0xFFBA1A1A)
private val SRedBg = Color(0xFFFFDAD6)

private sealed interface StatusState {
    data object Loading : StatusState
    data class Failure(val message: String, val retryable: Boolean = false) : StatusState
    data class Ready(val request: RequestEntity, val food: FoodEntity?, val provider: String) : StatusState
}
private class StatusValidation(message: String) : Exception(message)

// Room-only UC02 prototype. Provider approval and handover belong to UC03.
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun PickupStatusScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    requestId: String = subtitle.removePrefix("Request ID:").trim()
) {
    val context = LocalContext.current
    val db = remember(context) { AppDatabase.getDatabase(context) }
    val prefs = remember(context) { context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE) }
    val userId = prefs.getString("active_user_id", null).orEmpty()
    val back = actions.firstOrNull { it.first.equals("Kembali", true) }?.second
    val scope = rememberCoroutineScope()
    var retry by remember { mutableIntStateOf(0) }
    var askCancel by remember(requestId) { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(30_000L) } }
    val state by produceState<StatusState>(StatusState.Loading, requestId, userId, retry, db) {
        value = StatusState.Loading
        if (userId.isBlank() || dbUserMissing(db, userId)) {
            value = StatusState.Failure("Silakan masuk kembali untuk melihat status pengambilan.")
            return@produceState
        }
        if (requestId.isBlank()) {
            value = StatusState.Failure("ID permintaan tidak tersedia.")
            return@produceState
        }
        try {
            db.requestDao().observeRequestById(requestId).flatMapLatest { request ->
                if (request == null || request.recipientId != userId) {
                    flowOf<StatusState>(StatusState.Failure("Permintaan tidak ditemukan atau bukan milik akun ini."))
                } else {
                    combine(db.foodDao().observeFoodById(request.foodId), db.userDao().observeUserById(request.providerId)) { food, provider ->
                        val ready: StatusState = StatusState.Ready(request, food, provider?.name ?: "Pemberi makanan")
                        ready
                    }
                }
            }.collect { value = it }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            android.util.Log.e("ShareBiteStatus", "Failed to read request", e)
            value = StatusState.Failure("Gagal memuat status pengambilan.", true)
        }
    }
    Column(Modifier.fillMaxSize().background(SBg)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { back?.invoke() }, enabled = back != null && !cancelling) {
                SIcon(R.drawable.sb_detail_back, 24, SInk, "Kembali")
            }
            SIcon(R.drawable.sb_welcome_logo, 30, null, "Logo ShareBite")
            Spacer(Modifier.width(8.dp))
            SText("Status Pengambilan", 18, SInk, FontWeight.Bold, true)
        }
        when (val current = state) {
            StatusState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = SPurple) }
            is StatusState.Failure -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SText(current.message, 14, SMuted, align = TextAlign.Center)
                if (current.retryable) TextButton(onClick = { retry++ }) { Text("Coba lagi", color = SPurple) }
                if (back != null) TextButton(onClick = back) { Text("Kembali", color = SPurple) }
            }
            is StatusState.Ready -> {
                val request = current.request
                val food = current.food
                val status = request.status.uppercase(Locale.ROOT)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    StatusSummary(current)
                    StatusTimeline(request)
                    when (status) {
                        "PENDING" -> StatusNotice("Menunggu persetujuan", "Permintaan belum menjamin stok. Tunggu pemberi menyetujui sebelum datang ke lokasi.", SGold, SGoldInk, R.drawable.sb_home_clock)
                        "APPROVED" -> StatusNotice("Permintaan disetujui", if (food != null && food.pickupDeadline <= now) "Batas pengambilan sudah lewat. Konfirmasi kepada pemberi." else "Ambil sesuai jumlah yang disetujui dan batas waktu pengambilan.", SGreenBg, SGreen, R.drawable.sb_activity_approved)
                        "REJECTED" -> StatusNotice("Permintaan ditolak", request.rejectionReason?.takeIf { it.isNotBlank() } ?: "Pemberi belum memberikan alasan penolakan.", SRedBg, SRed, R.drawable.sb_confirm_info)
                        "COMPLETED" -> StatusNotice("Pengambilan selesai", "Terima kasih sudah berpartisipasi dalam berbagi makanan.", SGreenBg, SGreen, R.drawable.sb_activity_approved)
                        "CANCELLED" -> StatusNotice("Permintaan dibatalkan", "Permintaan ini tidak lagi aktif.", SPale, SMuted, R.drawable.sb_confirm_close)
                        else -> StatusNotice("Status belum dikenali", "Status tersimpan: ${request.status}", SPale, SMuted, R.drawable.sb_confirm_info)
                    }
                    if (food != null) {
                        LocationSchedule(food, status in setOf("PENDING", "APPROVED")) {
                            val target = if (food.latitude != null && food.longitude != null) "${food.latitude},${food.longitude}" else food.location
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(target)}")))
                            } catch (_: Exception) { Toast.makeText(context, "Aplikasi peta tidak tersedia.", Toast.LENGTH_SHORT).show() }
                        }
                    }
                    if (status == "PENDING") {
                        OutlinedButton(onClick = { askCancel = true }, enabled = !cancelling, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, SRed)) {
                            SIcon(R.drawable.sb_confirm_close, 18, SRed); Spacer(Modifier.width(8.dp)); SText("Batalkan Permintaan", 14, SRed, FontWeight.SemiBold)
                        }
                    } else if (back != null) {
                        Button(onClick = back, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = SPurple)) { SText("Kembali ke Aktivitas", 14, Color.White, FontWeight.SemiBold) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
    if (askCancel) AlertDialog(
        onDismissRequest = { if (!cancelling) askCancel = false },
        containerColor = Color.White,
        title = { SText("Batalkan Permintaan?", 19, SInk, FontWeight.Bold, true) },
        text = { SText("Permintaan akan dibatalkan. Kamu dapat mengajukan kembali apabila makanan masih tersedia.", 14, SMuted) },
        dismissButton = { TextButton(onClick = { askCancel = false }, enabled = !cancelling) { Text("Kembali", color = SPurple) } },
        confirmButton = { TextButton(enabled = !cancelling, onClick = {
            cancelling = true
            scope.launch {
                try {
                    db.withTransaction {
                        val active = prefs.getString("active_user_id", null).orEmpty()
                        val request = db.requestDao().getRequestById(requestId)
                        if (active.isBlank() || active != userId || request == null || request.recipientId != active) throw StatusValidation("Permintaan bukan milik akun aktif.")
                        if (request.status != "PENDING") throw StatusValidation("Hanya permintaan yang masih menunggu dapat dibatalkan.")
                        // Pending requests have not reserved stock; do not change food quantity.
                        db.requestDao().upsertRequest(request.copy(status = "CANCELLED", cancelledAt = System.currentTimeMillis()))
                    }
                    feedback = "Permintaan berhasil dibatalkan."
                } catch (e: CancellationException) { throw e }
                catch (e: StatusValidation) { feedback = e.message }
                catch (e: Exception) { feedback = "Gagal membatalkan permintaan. Coba lagi." }
                finally { cancelling = false; askCancel = false }
            }
        }) { Text(if (cancelling) "Memproses..." else "Ya, Batalkan", color = SRed) } }
    )
    feedback?.let { message -> AlertDialog(onDismissRequest = { feedback = null }, title = { SText("Informasi", 18, SInk, FontWeight.Bold, true) }, text = { SText(message, 14, SMuted) }, confirmButton = { TextButton(onClick = { feedback = null }) { Text("OK", color = SPurple) } }) }
}

private suspend fun dbUserMissing(db: AppDatabase, id: String): Boolean = try {
    db.userDao().getUserById(id) == null
} catch (e: CancellationException) { throw e } catch (_: Exception) { true }

@Composable
private fun StatusSummary(state: StatusState.Ready) {
    val request = state.request
    val food = state.food
    val status = request.status.uppercase(Locale.ROOT)
    val label = when (status) { "PENDING" -> "Menunggu Persetujuan"; "APPROVED" -> "Disetujui"; "REJECTED" -> "Ditolak"; "COMPLETED" -> "Selesai"; "CANCELLED" -> "Dibatalkan"; else -> request.status }
    val tint = when (status) { "PENDING" -> SGoldInk; "APPROVED", "COMPLETED" -> SGreen; "REJECTED" -> SRed; else -> SMuted }
    val bg = when (status) { "PENDING" -> SGold; "APPROVED", "COMPLETED" -> SGreenBg; "REJECTED" -> SRedBg; else -> SPale }
    StatusCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(100.dp).clip(RoundedCornerShape(12.dp))) {
                StatusFoodPhoto(food, Modifier.fillMaxSize())
                Row(Modifier.align(Alignment.BottomStart).padding(5.dp).background(Color.White, RoundedCornerShape(6.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    SIcon(R.drawable.sb_home_portion, 13, SGoldInk); Spacer(Modifier.width(3.dp)); SText("${request.quantity} Porsi", 11, SInk, FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.background(bg, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SIcon(if (status == "APPROVED" || status == "COMPLETED") R.drawable.sb_activity_approved else R.drawable.sb_home_clock, 14, tint)
                    Spacer(Modifier.width(4.dp)); SText(label, 11, tint, FontWeight.SemiBold)
                }
                SText(food?.name ?: "Makanan tidak ditemukan", 18, SInk, FontWeight.Bold, true)
                SText(statusTime(request.requestedAt), 12, SMuted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { SIcon(R.drawable.sb_activity_store, 16, SPurple); SText(state.provider, 13, SInk, FontWeight.SemiBold) }
            }
        }
        if (food != null) {
            HorizontalDivider(color = SLavender)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SIcon(R.drawable.sb_home_location, 18, SPurple); SText(food.location, 13, SMuted, modifier = Modifier.weight(1f)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SIcon(R.drawable.sb_home_clock, 18, SPurple); SText("Batas ambil: ${statusTime(food.pickupDeadline)}", 13, SInk, FontWeight.SemiBold, modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun StatusTimeline(request: RequestEntity) {
    val status = request.status.uppercase(Locale.ROOT)
    val approved = status in setOf("APPROVED", "COMPLETED")
    val terminal = status in setOf("REJECTED", "CANCELLED")
    StatusCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SText("Status Alur Pengambilan", 18, SInk, FontWeight.Bold, true, Modifier.weight(1f))
            SText(when (status) { "PENDING" -> "Langkah 2 dari 4"; "APPROVED" -> "Langkah 3 dari 4"; "COMPLETED" -> "Langkah 4 dari 4"; else -> "Tidak aktif" }, 10, SPurple, FontWeight.SemiBold, modifier = Modifier.background(SLavender, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp))
        }
        Step("Permintaan Dikirim", "Permintaan ${request.quantity} porsi telah tersimpan.", request.requestedAt, true, false, false)
        if (terminal) {
            Step(if (status == "REJECTED") "Permintaan Ditolak" else "Permintaan Dibatalkan", if (status == "REJECTED") "Permintaan tidak disetujui pemberi." else "Permintaan dibatalkan oleh penerima.", request.cancelledAt, false, true, true)
        } else {
            Step("Menunggu Persetujuan", "Pemberi meninjau permintaanmu.", null, approved, status == "PENDING", false)
            Step("Permintaan Disetujui", "Ambil makanan setelah persetujuan.", request.approvedAt, approved, status == "APPROVED", false)
            Step("Pengambilan Selesai", "Serah terima telah dikonfirmasi.", request.completedAt, status == "COMPLETED", false, true)
        }
    }
}

@Composable
private fun Step(title: String, description: String, time: Long?, done: Boolean, active: Boolean, last: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(32.dp).background(if (done) SPurple else if (active) SGold else SLavender, CircleShape), contentAlignment = Alignment.Center) {
                SIcon(if (done) R.drawable.sb_activity_approved else R.drawable.sb_home_clock, 18, if (done) Color.White else if (active) SGoldInk else SMuted)
            }
            if (!last) Box(Modifier.width(2.dp).height(35.dp).background(SLavender))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SText(title, 14, if (done || active) SInk else SMuted, FontWeight.SemiBold)
            SText(description, 12, SMuted)
            if (time != null) SText(statusTime(time), 11, SPurple)
        }
    }
}

@Composable
private fun LocationSchedule(food: FoodEntity, showDirections: Boolean, onDirections: () -> Unit) {
    StatusCard {
        SText("Lokasi & Jadwal Pengambilan", 18, SInk, FontWeight.Bold, true)
        Column(Modifier.fillMaxWidth().background(SPale, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SIcon(R.drawable.sb_home_location, 24, SPurple)
                Column(Modifier.weight(1f)) { SText("Lokasi titik temu", 11, SMuted, FontWeight.SemiBold); SText(food.location, 15, SInk, FontWeight.Bold) }
            }
            HorizontalDivider(color = SLavender)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SIcon(R.drawable.sb_home_clock, 22, SPurple); SText("Batas Pengambilan: ${statusTime(food.pickupDeadline)}", 13, SInk, FontWeight.SemiBold, modifier = Modifier.weight(1f)) }
        }
        if (showDirections) Button(onClick = onDirections, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = SLavender, contentColor = SPurple)) { SIcon(R.drawable.sb_home_radius, 18, SPurple); Spacer(Modifier.width(6.dp)); SText("Buka Google Maps", 14, SPurple, FontWeight.SemiBold) }
    }
}

@Composable
private fun StatusNotice(title: String, description: String, bg: Color, tint: Color, res: Int) {
    Row(Modifier.fillMaxWidth().background(bg, RoundedCornerShape(14.dp)).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SIcon(res, 24, tint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) { SText(title, 15, tint, FontWeight.Bold); SText(description, 13, SInk) }
    }
}

@Composable
private fun StatusCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 1.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun StatusFoodPhoto(food: FoodEntity?, modifier: Modifier) {
    val image = rememberFoodPhoto(listOfNotNull(food?.photoUrl1, food?.photoUrl2, food?.photoUrl3).firstOrNull { it.isNotBlank() })
    val fallback = when (food?.id) { "demo-food-001" -> R.drawable.sb_food_nasi_ayam; "demo-food-002" -> R.drawable.sb_food_pastry; "demo-food-003" -> R.drawable.sb_food_pisang; "demo-food-004" -> R.drawable.sb_food_snack_box; else -> 0 }
    when { image != null -> Image(image, "Foto makanan", modifier, contentScale = ContentScale.Crop); fallback != 0 -> Image(painterResource(fallback), "Foto makanan demo", modifier, contentScale = ContentScale.Crop); else -> Box(modifier.background(SPale), contentAlignment = Alignment.Center) { SText("Foto belum tersedia", 10, SMuted, align = TextAlign.Center) } }
}

@Composable
private fun SIcon(res: Int, size: Int, tint: Color? = null, description: String? = null) {
    Image(painterResource(res), description, Modifier.size(size.dp), contentScale = ContentScale.Fit, colorFilter = tint?.let { ColorFilter.tint(it) })
}

@Composable
private fun SText(text: String, size: Int, color: Color = SInk, weight: FontWeight = FontWeight.Normal, heading: Boolean = false, modifier: Modifier = Modifier, align: TextAlign? = null) {
    Text(text, modifier, color = color, fontSize = size.sp, fontWeight = weight, fontFamily = if (heading) Epilogue else Manrope, lineHeight = (size + 5).sp, textAlign = align)
}

private fun statusTime(epoch: Long): String = Instant.ofEpochMilli(epoch).atZone(ZoneId.of("Asia/Jakarta")).format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH.mm 'WIB'", Locale.forLanguageTag("id-ID")))
