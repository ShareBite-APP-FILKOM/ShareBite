package com.app.sharebite.ui.screens.pickup

import android.content.Context
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val PickupBg = Color(0xFFFEF7FF)
private val PickupPurple = Color(0xFF59317E)
private val PickupPale = Color(0xFFF4EBF9)
private val PickupInk = Color(0xFF1E1A23)
private val PickupMuted = Color(0xFF4B444F)
private val PickupRed = Color(0xFFBA1A1A)
private val PickupGold = Color(0xFFFFDF93)
private val PickupGreen = Color(0xFF21894D)
private val PickupGoldInk = Color(0xFF765900)

private sealed interface PickupState {
    data object Loading : PickupState
    data object Missing : PickupState
    data object Error : PickupState
    data class Ready(val food: FoodEntity, val provider: String) : PickupState
}

private class PickupValidation(message: String) : Exception(message)

// Local prototype. Server-side validation must be implemented when moving to Supabase.
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun PickupConfirmationScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    foodId: String = subtitle.removePrefix("Food ID:").trim()
) {
    val context = LocalContext.current.applicationContext
    val db = remember(context) { AppDatabase.getDatabase(context) }
    val prefs = remember(context) { context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE) }
    val recipientId = prefs.getString("active_user_id", null).orEmpty()
    val scope = rememberCoroutineScope()
    val back = actions.firstOrNull { it.first.equals("Kembali", true) }?.second
    val continueToActivity = actions.firstOrNull { it.first.contains("Konfirmasi", true) }?.second
    var quantity by rememberSaveable(foodId) { mutableIntStateOf(1) }
    var confirmed by rememberSaveable(foodId) { mutableStateOf(false) }
    var savedRequestId by rememberSaveable(foodId) { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var error by rememberSaveable(foodId) { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val state by produceState<PickupState>(PickupState.Loading, db, foodId, retry) {
        value = PickupState.Loading
        if (foodId.isBlank()) {
            value = PickupState.Missing
            return@produceState
        }
        try {
            db.foodDao().observeFoodById(foodId).flatMapLatest { food ->
                if (food == null) flowOf<PickupState>(PickupState.Missing)
                else db.userDao().observeUserById(food.providerId).map { user ->
                    val ready: PickupState = PickupState.Ready(food, user?.name ?: "Pemberi makanan")
                    ready
                }
            }.collect { value = it }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            Log.e("ShareBitePickup", "Unable to observe food", e)
            value = PickupState.Error
        }
    }
    Column(Modifier.fillMaxSize().background(PickupBg)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { back?.invoke() }, enabled = back != null && !submitting) {
                Image(painterResource(R.drawable.sb_detail_back), "Kembali", Modifier.size(24.dp))
            }
            Text("Detail Makanan", fontFamily = Epilogue, fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold, color = PickupInk)
        }
        when (val current = state) {
            PickupState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PickupPurple)
            }
            PickupState.Missing -> Column(Modifier.padding(20.dp)) {
                PickupText("Makanan tidak ditemukan.", 16, PickupInk, FontWeight.Bold)
                TextButton(onClick = { back?.invoke() }, enabled = back != null) { Text("Kembali") }
            }
            PickupState.Error -> Column(Modifier.padding(20.dp)) {
                PickupText("Gagal memuat data makanan.", 16, PickupRed)
                TextButton(onClick = { retry++ }) { Text("Coba lagi") }
            }
            is PickupState.Ready -> {
                val food = current.food
                val available = food.status == "AVAILABLE" && food.availablePortions > 0 && food.pickupDeadline > now
                val ownFood = recipientId.isNotBlank() && food.providerId == recipientId
                val validQuantity = quantity in 1..food.availablePortions
                val canSubmit = available && validQuantity && confirmed && !ownFood && recipientId.isNotBlank() && !submitting && savedRequestId == null
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.background(PickupPale, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(6.dp).background(PickupPurple, CircleShape))
                                PickupText("Langkah Terakhir", 11, PickupMuted, FontWeight.SemiBold)
                            }
                            Text("Konfirmasi Pengambilan", fontFamily = Epilogue, fontSize = 19.sp,
                                fontWeight = FontWeight.Bold, color = PickupInk)
                        }
                        IconButton(onClick = { back?.invoke() }, enabled = back != null && !submitting,
                            modifier = Modifier.background(PickupPale, CircleShape).size(40.dp)) {
                            PickupAsset("sb_confirm_close", PickupMuted, 20, fallback = Icons.Filled.Close, description = "Tutup")
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PickupThumbnail(food)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                PickupText(current.provider, 12, PickupPurple, FontWeight.Bold)
                                PickupText(food.name, 16, PickupInk, FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    PickupAsset("sb_home_portion", PickupMuted, 14)
                                    PickupText("Tersedia ${food.availablePortions.coerceAtLeast(0)} porsi", 12, PickupMuted)
                                }
                                if (food.safetyConfirmed) PickupText("Dikonfirmasi pemberi", 11, PickupGoldInk, FontWeight.SemiBold)
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(42.dp).background(PickupPale, CircleShape), contentAlignment = Alignment.Center) {
                                PickupAsset("sb_home_meal", PickupPurple, 22)
                            }
                            Text("Berapa porsi yang kamu butuhkan?", fontFamily = Epilogue, fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold, color = PickupInk, textAlign = TextAlign.Center)
                            Text("Pilih sesuai kebutuhan makanmu hari ini", fontFamily = Manrope, fontSize = 12.sp,
                                color = PickupMuted, textAlign = TextAlign.Center)
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly) {
                                FilledTonalButton(onClick = { quantity--; error = null }, enabled = quantity > 1 && !submitting && savedRequestId == null,
                                    shape = CircleShape, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(48.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = PickupPale, contentColor = PickupPurple)) { Text("−", fontSize = 25.sp) }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PickupText("$quantity", 26, PickupPurple, FontWeight.Bold)
                                    PickupText("Porsi", 17, PickupInk, FontWeight.SemiBold)
                                }
                                Button(onClick = { quantity++; error = null }, enabled = available && quantity < food.availablePortions && !submitting && savedRequestId == null,
                                    shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = PickupPurple), contentPadding = PaddingValues(0.dp), modifier = Modifier.size(48.dp)) { Text("+", fontSize = 25.sp) }
                            }
                            Column(Modifier.fillMaxWidth().background(PickupPale.copy(alpha = 0.75f), RoundedCornerShape(12.dp)).padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PickupAsset("sb_confirm_utensils", PickupPurple, 19, fallbackRes = R.drawable.sb_home_meal)
                                    PickupText("Silakan pilih jumlah porsi sesuai kebutuhanmu.", 12, PickupMuted, modifier = Modifier.weight(1f))
                                }
                                Row(Modifier.background(Color(0xFFEAD8F5), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    PickupAsset("sb_home_portion", PickupPurple, 14)
                                    PickupText("Tersedia ${food.availablePortions.coerceAtLeast(0)} porsi", 11, PickupPurple, FontWeight.Bold)
                                }
                            }
                            if (!validQuantity && available) PickupText("Jumlah melebihi stok terbaru. Kurangi jumlah porsi.", 12, PickupRed)
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            PickupInfo(R.drawable.sb_home_location, "LOKASI AMBIL", food.location, PickupPale, PickupPurple)
                            HorizontalDivider(color = PickupPale)
                            PickupInfo(R.drawable.sb_home_clock, "BATAS WAKTU PENGAMBILAN", "Sebelum ${pickupDeadlineText(food.pickupDeadline)}", PickupGold, PickupGoldInk)
                        }
                    }
                    // Keep explicit consent from the tested flow. The optional note is deferred
                    // until the team agrees a shared RequestEntity schema and Room migration.
                    Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF0E8F5), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                Box(Modifier.size(36.dp).background(PickupPurple, CircleShape), contentAlignment = Alignment.Center) {
                                    PickupAsset("sb_welcome_heart", Color.White, 19, fallback = Icons.Filled.CheckCircle)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    PickupText("Etika & Komitmen Berbagi", 15, PickupInk, FontWeight.Bold)
                                    PickupText("Hadir tepat waktu sebelum batas berakhir. Sangat disarankan membawa kantong atau wadah sendiri untuk menjaga bumi tetap hijau dan bebas sampah plastik.", 12, PickupMuted)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = confirmed, onCheckedChange = { confirmed = it; error = null },
                                    enabled = !submitting && savedRequestId == null, colors = CheckboxDefaults.colors(checkedColor = PickupPurple))
                                PickupText("Saya bersedia mengambil makanan sesuai jumlah dan batas waktu yang ditentukan.", 12, PickupInk, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = PickupPale, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(36.dp).background(PickupGold, CircleShape), contentAlignment = Alignment.Center) {
                                PickupAsset("sb_confirm_info", PickupGoldInk, 20, fallback = Icons.Filled.Info)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                PickupText("Informasi Persetujuan", 15, PickupInk, FontWeight.Bold)
                                PickupText("Mengajukan permintaan belum berarti makanan telah dipesan atau disetujui. Permintaan akan ditinjau terlebih dahulu oleh pemberi.", 12, PickupMuted)
                            }
                        }
                    }
                    if (!available) PickupText("Makanan sudah tidak tersedia atau melewati batas pengambilan.", 13, PickupRed)
                    if (ownFood) PickupText("Kamu tidak bisa mengajukan pengambilan makanan milikmu sendiri.", 13, PickupRed)
                    if (recipientId.isBlank()) PickupText("Sesi login tidak ditemukan. Masuk kembali dengan akun penerima.", 13, PickupRed)
                    error?.let { PickupText(it, 13, PickupRed) }
                }
                Surface(color = PickupBg, shadowElevation = 5.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            if (submitting || savedRequestId != null) return@Button
                            submitting = true
                            error = null
                            val requestedQuantity = quantity
                            scope.launch {
                                try {
                                    val newId = db.withTransaction {
                                        val activeId = prefs.getString("active_user_id", null).orEmpty()
                                        if (activeId.isBlank() || activeId != recipientId || db.userDao().getUserById(activeId) == null)
                                            throw PickupValidation("Sesi login tidak valid. Masuk kembali.")
                                        val latest = db.foodDao().getFoodById(foodId)
                                            ?: throw PickupValidation("Makanan tidak ditemukan.")
                                        if (latest.providerId == activeId) throw PickupValidation("Kamu tidak bisa mengambil makanan milik sendiri.")
                                        if (latest.status != "AVAILABLE" || latest.pickupDeadline <= System.currentTimeMillis() || latest.availablePortions <= 0)
                                            throw PickupValidation("Makanan sudah tidak tersedia.")
                                        if (requestedQuantity !in 1..latest.availablePortions)
                                            throw PickupValidation("Stok berubah. Sesuaikan jumlah porsi.")
                                        val existing = db.requestDao().observeMyRequests(activeId).first()
                                        if (existing.any { it.foodId == foodId && it.status in setOf("PENDING", "APPROVED") })
                                            throw PickupValidation("Kamu masih memiliki permintaan aktif untuk makanan ini.")
                                        val requestId = "request-${UUID.randomUUID()}"
                                        db.requestDao().upsertRequest(RequestEntity(
                                            id = requestId, foodId = latest.id, recipientId = activeId,
                                            providerId = latest.providerId, quantity = requestedQuantity, status = "PENDING"
                                        ))
                                        // Stock is decremented on approval, not on request creation.
                                        requestId
                                    }
                                    savedRequestId = newId
                                } catch (e: CancellationException) { throw e }
                                catch (e: PickupValidation) { error = e.message }
                                catch (e: Exception) {
                                    Log.e("ShareBitePickup", "Unable to save request", e)
                                    error = "Gagal menyimpan permintaan. Silakan coba lagi."
                                } finally { submitting = false }
                            }
                        }, enabled = canSubmit, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = PickupPurple)) {
                            if (submitting) {
                                Text("Mengirim permintaan...", fontFamily = Manrope, fontWeight = FontWeight.SemiBold)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text("Konfirmasi Permintaan", fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Box(Modifier.background(Color.White.copy(alpha = 0.16f), CircleShape).padding(horizontal = 7.dp, vertical = 3.dp)) {
                                        Text("$quantity Porsi", fontFamily = Manrope, fontSize = 11.sp)
                                    }
                                    Icon(Icons.Filled.ArrowForward, null, Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            PickupAsset("sb_confirm_free", PickupGoldInk, 14, fallback = Icons.Filled.CheckCircle)
                            Spacer(Modifier.width(5.dp))
                            PickupText("100% Gratis • Tanpa Biaya Apapun", 11, PickupMuted, FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
    if (savedRequestId != null) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Surface(shape = RoundedCornerShape(26.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(54.dp).background(Color(0xFFE7F5EB), CircleShape), contentAlignment = Alignment.Center) {
                        PickupAsset("sb_request_success", PickupGreen, 28, fallback = Icons.Filled.CheckCircle)
                    }
                    Text("Permintaan Berhasil Dikirim", fontFamily = Epilogue, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = PickupInk, textAlign = TextAlign.Center)
                    Text("Permintaan pengambilan makananmu telah tersimpan. Pantau statusnya di halaman Aktivitas.",
                        fontFamily = Manrope, fontSize = 14.sp, lineHeight = 21.sp, color = PickupMuted, textAlign = TextAlign.Center)
                    Button(onClick = { (continueToActivity ?: back)?.invoke() }, enabled = continueToActivity != null || back != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PickupPurple)) {
                        Text("Lihat Aktivitas", fontFamily = Manrope, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PickupThumbnail(food: FoodEntity) {
    val path = listOfNotNull(food.photoUrl1, food.photoUrl2, food.photoUrl3).firstOrNull { it.isNotBlank() }
    val photo = rememberFoodPhoto(path)
    val fallback = when (food.id) {
        "demo-food-001" -> R.drawable.sb_food_nasi_ayam
        "demo-food-002" -> R.drawable.sb_food_pastry
        "demo-food-003" -> R.drawable.sb_food_pisang
        "demo-food-004" -> R.drawable.sb_food_snack_box
        else -> 0
    }
    Box(Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)).background(PickupPale), contentAlignment = Alignment.Center) {
        when {
            photo != null -> Image(photo, food.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            fallback != 0 -> Image(painterResource(fallback), food.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else -> PickupText("Foto belum tersedia", 10, PickupMuted, modifier = Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun PickupInfo(icon: Int, label: String, value: String, background: Color, tint: Color) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(36.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
            Image(painterResource(icon), null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(tint))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PickupText(label, 11, PickupMuted, FontWeight.Bold)
            PickupText(value, 15, PickupInk, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PickupAsset(name: String, tint: Color, size: Int, fallbackRes: Int = 0,
                        fallback: ImageVector? = null, description: String? = null) {
    val context = LocalContext.current
    val res = remember(context, name, fallbackRes) {
        context.resources.getIdentifier(name, "drawable", context.packageName).takeIf { it != 0 } ?: fallbackRes
    }
    when {
        res != 0 -> Image(painterResource(res), description, Modifier.size(size.dp), contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(tint))
        fallback != null -> Icon(fallback, description, Modifier.size(size.dp), tint = tint)
        else -> Spacer(Modifier.size(size.dp))
    }
}

@Composable
private fun PickupText(text: String, size: Int, color: Color, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontFamily = Manrope, fontSize = size.sp, lineHeight = (size + 5).sp, fontWeight = weight, color = color)
}

private fun pickupDeadlineText(epoch: Long): String = Instant.ofEpochMilli(epoch)
    .atZone(ZoneId.of("Asia/Jakarta"))
    .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH.mm 'WIB'", Locale.forLanguageTag("id-ID")))
