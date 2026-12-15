package com.app.sharebite.ui.screens.activity

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.sharebite.R
import com.app.sharebite.data.remote.SupabaseProvider
import coil3.compose.SubcomposeAsyncImage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.app.sharebite.ui.theme.Epilogue
import com.app.sharebite.ui.theme.Manrope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Bg = Color(0xFFFEF7FF)
private val Purple = Color(0xFF59317E)
private val Ink = Color(0xFF1E1A23)
private val Muted = Color(0xFF4B444F)
private val Pale = Color(0xFFF4EBF9)
private val Lavender = Color(0xFFE9DFF1)
private val Gold = Color(0xFFFFDF93)
private val GoldInk = Color(0xFF765900)
private val Green = Color(0xFF46632A)
private val GreenBg = Color(0xFFE5EFD4)
private val Red = Color(0xFFBA1A1A)
// Server DTO. No Room data or demo fallback is used in the live Activity screen.
@Serializable
private data class ActivityRemoteRow(
    @SerialName("pickup_id") val pickupId: Long,
    @SerialName("food_id") val foodId: Long,
    val direction: String,
    @SerialName("pickup_status") val pickupStatus: String,
    @SerialName("requested_quantity") val quantity: Int,
    @SerialName("requested_at") val requestedAt: String? = null,
    @SerialName("food_name") val foodName: String? = null,
    @SerialName("provider_name") val providerName: String? = null,
    val location: String? = null,
    @SerialName("expired_at") val expiredAt: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("image_url_2") val imageUrl2: String? = null,
    @SerialName("image_url_3") val imageUrl3: String? = null
)

private data class ActivityRequest(
    val id: String,
    val quantity: Int,
    val status: String,
    val requestedAt: Long?
)

private data class ActivityFood(
    val id: String,
    val name: String,
    val location: String,
    val pickupDeadline: Long?,
    val photoUrl: String?
)

private data class ActivityItem(val request: ActivityRequest, val food: ActivityFood?, val provider: String)
private data class ActivityData(
    val items: List<ActivityItem> = emptyList(),
    val incoming: Int = 0,
    val loading: Boolean = true,
    val error: String? = null,
    val userId: String? = null
)
private class CancelValidation(message: String) : Exception(message)

private fun activityEpoch(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(raw.replace(' ', 'T')).toInstant().toEpochMilli() }.getOrNull()
}

private fun ActivityRemoteRow.toActivityItem(): ActivityItem? {
    val status = when (pickupStatus.lowercase(Locale.ROOT)) {
        "pending" -> "PENDING"
        "confirmed" -> "APPROVED"
        else -> return null
    }
    return ActivityItem(
        request = ActivityRequest(pickupId.toString(), quantity, status, activityEpoch(requestedAt)),
        food = ActivityFood(
            id = foodId.toString(),
            name = foodName?.takeIf { it.isNotBlank() } ?: "Makanan tidak ditemukan",
            location = location?.takeIf { it.isNotBlank() } ?: "Lokasi belum tersedia",
            pickupDeadline = activityEpoch(expiredAt),
            photoUrl = listOfNotNull(imageUrl, imageUrl2, imageUrl3)
                .firstOrNull { it.isNotBlank() }
        ),
        provider = providerName?.takeIf { it.isNotBlank() } ?: "Pemberi makanan"
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun ActivityScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    onRequestClick: ((String) -> Unit)? = null,
    onIncomingClick: (() -> Unit)? = null,
    onNotificationClick: (() -> Unit)? = null,
    onProfileClick: (() -> Unit)? = null
) {
    val client = remember { SupabaseProvider.client }
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf("Semua") }
    var retry by remember { mutableIntStateOf(0) }
    var cancelId by remember { mutableStateOf<String?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(30_000L) } }

    val data by produceState(ActivityData(), client, retry) {
        value = ActivityData()
        try {
            client.auth.awaitInitialization()
            val userId = client.auth.currentSessionOrNull()?.user?.id
                ?: client.auth.currentUserOrNull()?.id
            if (userId.isNullOrBlank()) {
                value = ActivityData(loading = false, error = "Silakan masuk kembali untuk melihat aktivitas.")
                return@produceState
            }

            val rows = client.postgrest.rpc("get_my_pickup_activity")
                .decodeList<ActivityRemoteRow>()
            val mine = rows.filter { it.direction == "outgoing" }
                .mapNotNull { it.toActivityItem() }
                .sortedWith(compareBy<ActivityItem> { if (it.request.status == "APPROVED") 0 else 1 }
                    .thenByDescending { it.request.requestedAt ?: Long.MIN_VALUE })

            value = ActivityData(
                items = mine,
                incoming = rows.count { it.direction == "incoming" && it.pickupStatus.equals("pending", true) },
                loading = false,
                userId = userId
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("ShareBiteActivity", "Unable to load requests", e)
            value = ActivityData(loading = false, error = "Gagal memuat aktivitas dari Supabase.")
        }
    }
    val incoming = onIncomingClick ?: actions.firstOrNull { it.first.contains("Permintaan Masuk", true) }?.second
    val notification = onNotificationClick ?: actions.firstOrNull { it.first.contains("Notifikasi", true) }?.second
    val open: (String) -> Unit = { id ->
        if (onRequestClick != null) onRequestClick(id) else message = "Navigasi status belum terhubung. Perbarui AppNavHost."
    }
    val visible = data.items.filter { filter == "Semua" || (filter == "Menunggu" && it.request.status == "PENDING") || (filter == "Disetujui" && it.request.status == "APPROVED") }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            ActivityIcon(R.drawable.sb_welcome_logo, 32, null, "Logo ShareBite")
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                AText("ShareBite", 18, Purple, FontWeight.Bold, true)
                AText("Aktivitas", 11, Muted, FontWeight.SemiBold)
            }
            IconButton(onClick = { notification?.invoke() }, enabled = notification != null) { ActivityIcon(R.drawable.sb_home_notification, 24, Muted, "Notifikasi") }
            if (onProfileClick != null) IconButton(onClick = onProfileClick) { Box(Modifier.size(34.dp).background(Purple, CircleShape), contentAlignment = Alignment.Center) { ActivityIcon(R.drawable.sb_nav_profile, 21, Color.White, "Profil") } }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AText("Aktivitas Makanan", 20, Ink, FontWeight.Bold, true)
                        AText("Pantau permintaan dan donasi makananmu di sini.", 12, Muted)
                    }
                    Box(Modifier.size(42.dp).background(Lavender, CircleShape), contentAlignment = Alignment.Center) { ActivityIcon(R.drawable.sb_welcome_leaf, 22, Purple) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(Pale).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clip(CircleShape).background(Purple).padding(horizontal = 8.dp, vertical = 15.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        AText("Pengambilan Saya", 12, Color.White, FontWeight.Bold, modifier = Modifier.weight(1f), align = TextAlign.Center)
                        CountBadge(data.items.size.toString(), Color(0xFF482060), Color.White)
                    }
                    Row(Modifier.weight(1f).clip(CircleShape).clickable(enabled = incoming != null) { incoming?.invoke() }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AText("Permintaan\nMasuk", 13, Muted, FontWeight.SemiBold, modifier = Modifier.weight(1f), align = TextAlign.Center)
                        CountBadge("${data.incoming}\nbaru", Gold, Ink)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Semua", "Menunggu", "Disetujui").forEach { choice ->
                        val selected = filter == choice
                        Row(Modifier.clip(CircleShape).background(if (selected) Purple else Pale).clickable { filter = choice }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (choice != "Semua") Box(Modifier.size(7.dp).background(if (choice == "Disetujui") Color(0xFF819A48) else Color(0xFFCFA62B), CircleShape))
                            AText(choice, 12, if (selected) Color.White else Muted, FontWeight.SemiBold)
                            if (choice == "Semua") Box(Modifier.size(6.dp).background(Gold, CircleShape))
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { retry++ }, enabled = !data.loading && !cancelling) {
                        AText("Muat ulang", 12, Purple, FontWeight.SemiBold)
                    }
                }
            }
            if (data.loading) item { Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Purple) } }
            else if (data.error != null) item { Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { AText(data.error.orEmpty(), 14, Red, align = TextAlign.Center); TextButton(onClick = { retry++ }) { Text("Coba lagi", color = Purple) } } }
            else if (visible.isEmpty()) item { Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) { Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) { ActivityIcon(R.drawable.sb_nav_activity, 36, Purple); Spacer(Modifier.height(12.dp)); AText("Belum ada permintaan ${if (filter == "Semua") "aktif" else filter.lowercase()}", 15, Ink, FontWeight.Bold, true, align = TextAlign.Center); AText("Permintaan pengambilanmu akan muncul di sini.", 12, Muted, align = TextAlign.Center) } } }
            items(visible, key = { it.request.id }) { item -> ActivityCard(item, now, { open(item.request.id) }, { cancelId = item.request.id }) }
        }
    }

    val target = cancelId
    if (target != null) AlertDialog(
        onDismissRequest = { if (!cancelling) cancelId = null },
        title = { AText("Batalkan Permintaan?", 18, Ink, FontWeight.Bold, true) },
        text = { AText("Permintaan ini akan dibatalkan. Kamu dapat mengajukan kembali jika makanan masih tersedia.", 14, Muted) },
        dismissButton = { TextButton(onClick = { cancelId = null }, enabled = !cancelling) { Text("Kembali", color = Purple) } },
        confirmButton = { TextButton(enabled = !cancelling, onClick = {
            cancelling = true
            scope.launch {
                try {
                    client.auth.awaitInitialization()
                    val active = client.auth.currentSessionOrNull()?.user?.id
                        ?: client.auth.currentUserOrNull()?.id
                    if (active.isNullOrBlank() || active != data.userId) {
                        throw CancelValidation("Sesi berubah. Silakan masuk kembali.")
                    }
                    val pickupId = target.toLongOrNull()
                        ?: throw CancelValidation("ID permintaan tidak valid.")
                    // RPC checks ownership and pending status atomically on the server.
                    client.postgrest.rpc(
                        "change_pickup_status",
                        buildJsonObject {
                            put("p_pickup_id", pickupId)
                            put("p_new_status", "cancelled")
                        }
                    )
                    cancelId = null
                    message = "Permintaan berhasil dibatalkan."
                    retry++
                } catch (e: CancellationException) { throw e }
                catch (e: CancelValidation) { cancelId = null; message = e.message }
                catch (e: Exception) {
                    android.util.Log.e("ShareBiteActivity", "Unable to cancel request", e)
                    cancelId = null
                    message = "Pembatalan belum dapat dikonfirmasi. Periksa status terbaru sebelum mencoba lagi."
                    retry++
                }
                finally { cancelling = false }
            }
        }) { Text(if (cancelling) "Memproses..." else "Ya, Batalkan", color = Red) } },
        containerColor = Color.White
    )
    message?.let { text -> AlertDialog(onDismissRequest = { message = null }, title = { AText("Informasi", 18, Ink, FontWeight.Bold, true) }, text = { AText(text, 14, Muted) }, confirmButton = { TextButton(onClick = { message = null }) { Text("OK", color = Purple) } }) }
}

@Composable
private fun ActivityCard(item: ActivityItem, now: Long, onOpen: () -> Unit, onCancel: () -> Unit) {
    val request = item.request
    val food = item.food
    val approved = request.status == "APPROVED"
    val expired = food?.pickupDeadline?.let { it <= now } == true
    val name = food?.name ?: "Makanan tidak ditemukan"
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = if (approved) 2.dp else 0.dp) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(2.15f).clickable(onClick = onOpen)) {
                ActivityPhoto(food, Modifier.fillMaxSize())
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        if (!food?.location.isNullOrBlank()) Row(Modifier.clip(CircleShape).background(Color.White).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActivityIcon(R.drawable.sb_home_location, 14, Purple)
                            AText(food?.location.orEmpty(), 10, Ink, FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    Row(Modifier.clip(CircleShape).background(if (approved) GreenBg else Color(0xFFFFF1CF)).padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ActivityIcon(if (approved) R.drawable.sb_activity_approved else R.drawable.sb_home_clock, 14, if (approved) Green else GoldInk)
                        AText(if (approved) "Disetujui" else "Menunggu", 10, if (approved) Green else GoldInk, FontWeight.Bold)
                    }
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AText(name, 18, Ink, FontWeight.Bold, true, Modifier.weight(1f), maxLines = 2)
                    CountBadge("${request.quantity} Porsi", Lavender, Purple)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityIcon(R.drawable.sb_activity_store, 16, GoldInk)
                    AText(item.provider, 13, Muted)
                }
                Column(Modifier.fillMaxWidth().background(Pale, RoundedCornerShape(10.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityIcon(if (approved && !expired) R.drawable.sb_activity_ready else R.drawable.sb_activity_timer, 20, if (expired) Red else if (approved) Green else GoldInk)
                        AText(when {
                            food == null || food.pickupDeadline == null -> "Informasi batas pengambilan belum tersedia."
                            expired -> "Batas pengambilan sudah lewat."
                            approved -> "Siap diambil! Pemberi menyetujui. Silakan ambil sebelum ${activityTime(food.pickupDeadline)}."
                            else -> "Batas Pengambilan: Sebelum ${activityTime(food.pickupDeadline)}"
                        }, 12, if (expired) Red else Ink, modifier = Modifier.weight(1f))
                    }
                    if (!approved) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityIcon(R.drawable.sb_activity_sent, 15, Muted)
                        AText("Permintaan dikirim: ${activityTime(request.requestedAt)}", 11, Muted, FontWeight.SemiBold)
                    }
                }
                if (approved) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityIcon(R.drawable.sb_nav_history, 15, Muted)
                    AText("Diajukan: ${activityTime(request.requestedAt)}", 11, Muted, FontWeight.SemiBold)
                }
                if (approved) Button(onClick = onOpen, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                    ActivityIcon(R.drawable.sb_home_radius, 19, Color.White); Spacer(Modifier.width(6.dp)); AText("Lihat Detail Pengambilan", 13, Color.White, FontWeight.SemiBold)
                } else {
                    Button(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Pale, contentColor = Ink)) { AText("Batalkan", 13, Ink, FontWeight.SemiBold) }
                    TextButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { AText("Lihat Status Pengambilan", 12, Purple, FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun ActivityPhoto(food: ActivityFood?, modifier: Modifier) {
    val url = food?.photoUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
    if (url != null) {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = food?.name,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            loading = {
                Box(Modifier.fillMaxSize().background(Pale), contentAlignment = Alignment.Center) {
                    AText("Memuat foto...", 12, Muted)
                }
            },
            error = {
                Box(Modifier.fillMaxSize().background(Pale), contentAlignment = Alignment.Center) {
                    AText("Foto belum tersedia", 12, Muted)
                }
            }
        )
    } else {
        Box(modifier.background(Pale), contentAlignment = Alignment.Center) {
            AText("Foto belum tersedia", 12, Muted)
        }
    }
}

@Composable
private fun CountBadge(label: String, bg: Color, fg: Color) {
    Box(Modifier.clip(CircleShape).background(bg).padding(horizontal = 9.dp, vertical = 5.dp), contentAlignment = Alignment.Center) { AText(label, 11, fg, FontWeight.Bold, align = TextAlign.Center) }
}

@Composable
private fun ActivityIcon(res: Int, size: Int, tint: Color? = null, description: String? = null) {
    Image(painterResource(res), description, Modifier.size(size.dp), colorFilter = tint?.let { ColorFilter.tint(it) }, contentScale = ContentScale.Fit)
}

@Composable
private fun AText(text: String, size: Int, color: Color = Ink, weight: FontWeight = FontWeight.Normal, heading: Boolean = false, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, align: TextAlign = TextAlign.Start) {
    Text(text, modifier = modifier, color = color, fontSize = size.sp, fontWeight = weight, fontFamily = if (heading) Epilogue else Manrope, lineHeight = (size + 5).sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align)
}

private fun activityTime(epoch: Long?): String {
    if (epoch == null) return "Belum tersedia"
    val zone = ZoneId.of("Asia/Jakarta")
    val time = Instant.ofEpochMilli(epoch).atZone(zone)
    val day = if (time.toLocalDate() == LocalDate.now(zone)) "Hari ini" else time.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID")))
    return "$day, ${time.format(DateTimeFormatter.ofPattern("HH:mm"))} WIB"
}
