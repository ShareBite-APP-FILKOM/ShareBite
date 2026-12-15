package com.app.sharebite.ui.screens.pickup

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.sharebite.R
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import coil3.compose.SubcomposeAsyncImage
import com.app.sharebite.ui.theme.Epilogue
import com.app.sharebite.ui.theme.Manrope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.time.Instant
import java.time.OffsetDateTime
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DetailBg = Color(0xFFFEF7FF)
private val DetailPurple = Color(0xFF59317E)
private val DetailInk = Color(0xFF1E1A23)
private val DetailMuted = Color(0xFF4B444F)
private val DetailPale = Color(0xFFF4EBF9)
private val DetailLavender = Color(0xFFE9DFF1)
private val DetailGold = Color(0xFFFFDF93)
private val DetailRed = Color(0xFFBA1A1A)

// Online DTO uses the real bigint food ID and preserves missing fields.
@Serializable
private data class DetailRemoteCategory(
    @SerialName("category_name") val name: String
)

@Serializable
private data class DetailRemoteProvider(
    @SerialName("food_id") val foodId: Long,
    @SerialName("provider_name") val providerName: String? = null
)

@Serializable
private data class DetailRemoteFood(
    @SerialName("id") val remoteId: Long,
    @SerialName("user_id") val providerId: String? = null,
    @SerialName("food_name") val name: String,
    @SerialName("description") val remoteDescription: String? = null,
    @SerialName("quantity") val availablePortions: Int,
    @SerialName("image_url") val photoUrl1: String? = null,
    @SerialName("image_url_2") val photoUrl2: String? = null,
    @SerialName("image_url_3") val photoUrl3: String? = null,
    @SerialName("location") val remoteLocation: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("prepared_at") val preparedAtRaw: String? = null,
    @SerialName("expired_at") val deadlineRaw: String? = null,
    @SerialName("food_condition") val conditionRaw: String? = null,
    @SerialName("allergens") val allergensRaw: String? = null,
    @SerialName("safety_confirmed") val safetyConfirmed: Boolean = false,
    val status: String? = null,
    val categories: DetailRemoteCategory? = null
) {
    val id: String get() = remoteId.toString()
    val description: String get() = remoteDescription.orEmpty()
    val location: String get() = remoteLocation?.takeIf { it.isNotBlank() } ?: "Lokasi belum tersedia"
    val preparedAt: Long? get() = parseDetailTimestamp(preparedAtRaw)
    val pickupDeadline: Long? get() = parseDetailTimestamp(deadlineRaw)
    val foodCondition: String get() = conditionRaw.orEmpty()
    val allergens: String get() = allergensRaw.orEmpty()
    val category: String get() = when (categories?.name.orEmpty().trim().lowercase(Locale.ROOT)) {
        "makanan berat" -> "Makanan Berat"
        "roti dan bakery", "roti & pastry", "roti dan pastry" -> "Roti & Pastry"
        "buah-buahan", "sayuran", "sayuran & mentah", "buah & sayur" -> "Buah & Sayur"
        "snack", "minuman", "minuman & camilan" -> "Minuman & Camilan"
        else -> categories?.name?.takeIf { it.isNotBlank() } ?: "Lainnya"
    }
}

private fun parseDetailTimestamp(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(value.replace(' ', 'T')).toInstant().toEpochMilli() }.getOrNull()
}

private sealed interface DetailState {
    data object Loading : DetailState
    data object Missing : DetailState
    data object Error : DetailState
    data object LoginRequired : DetailState
    data class Ready(val food: DetailRemoteFood, val provider: String, val viewerId: String) : DetailState
}

@Composable
fun FoodDetailScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    foodId: String = subtitle.removePrefix("Food ID:").trim()
) {
    val context = LocalContext.current
    val client = remember { SupabaseProvider.client }
    var retry by remember(foodId) { mutableIntStateOf(0) }
    val state by produceState<DetailState>(DetailState.Loading, foodId, retry, client) {
        value = DetailState.Loading
        val remoteId = foodId.toLongOrNull()
        if (remoteId == null || remoteId <= 0) {
            value = DetailState.Missing
            return@produceState
        }
        try {
            client.auth.awaitInitialization()
            val viewerId = client.auth.currentSessionOrNull()?.user?.id
                ?: client.auth.currentUserOrNull()?.id
            if (viewerId == null) {
                value = DetailState.LoginRequired
                return@produceState
            }
            val food = client.from("food_listings")
                .select(columns = Columns.raw(
                    "id,user_id,food_name,description,quantity,image_url,image_url_2,image_url_3," +
                            "location,latitude,longitude,prepared_at,expired_at,food_condition,allergens," +
                            "safety_confirmed,status,categories(category_name)"
                )) {
                    filter { eq("id", remoteId) }
                }.decodeList<DetailRemoteFood>().firstOrNull()
            if (food == null) {
                value = DetailState.Missing
                return@produceState
            }
            val provider = client.postgrest.rpc("get_food_provider_names")
                .decodeList<DetailRemoteProvider>()
                .firstOrNull { it.foodId == remoteId }
                ?.providerName?.takeIf { it.isNotBlank() } ?: "Pemberi makanan"
            value = DetailState.Ready(food, provider, viewerId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("ShareBiteDetail", "Failed to load food detail", e)
            value = DetailState.Error
        }
    }
    val back = actions.firstOrNull { it.first.equals("Kembali", true) }?.second
    val pickup = actions.firstOrNull { it.first.contains("Ajukan Pengambilan", true) }?.second
    Column(Modifier.fillMaxSize().background(DetailBg)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { back?.invoke() }, enabled = back != null) {
                DetailIcon("sb_detail_back", Icons.Filled.ArrowBack, 24, DetailInk, "Kembali")
            }
            Text("Detail Makanan", fontFamily = Epilogue, fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp, color = DetailInk)
        }
        when (val current = state) {
            DetailState.Loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DetailPurple)
            }
            DetailState.Missing -> DetailMessage("Makanan tidak ditemukan", "Data mungkin sudah dihapus atau belum tersinkronisasi.", "Kembali", back)
            DetailState.LoginRequired -> DetailMessage("Sesi login belum tersedia", "Silakan kembali dan login ulang.", "Kembali", back)
            DetailState.Error -> DetailMessage("Gagal memuat makanan", "Coba lagi untuk mengambil informasi makanan.", "Coba lagi", { retry++ })
            is DetailState.Ready -> {
                val food = current.food
                var now by remember(food.id) { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(food.id) {
                    while (true) { now = System.currentTimeMillis(); delay(1000) }
                }
                val available = food.status.equals("AVAILABLE", true) && food.availablePortions > 0 &&
                        (food.pickupDeadline ?: 0L) > now && !food.providerId.isNullOrBlank() &&
                        food.providerId != current.viewerId
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Box(Modifier.fillMaxWidth()) {
                        DetailHero(food, available) {
                            val message = "${food.name}\n${food.availablePortions} porsi tersedia\nLokasi: ${food.location}\nBatas ambil: ${detailTime(food.pickupDeadline)}\nDibagikan melalui ShareBite."
                            try {
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message)
                                }, "Bagikan makanan"))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Tidak dapat membuka menu bagikan.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        Box(Modifier.fillMaxWidth().padding(top = 254.dp, start = 16.dp, end = 16.dp)) {
                            DetailIdentity(food, current.provider)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailTimeCard("Waktu Selesai Masak", detailTime(food.preparedAt), "sb_detail_masak", Icons.Filled.Restaurant, DetailPurple, Modifier.weight(1f))
                            DetailTimeCard("Batas Ambil", detailTime(food.pickupDeadline), "sb_home_clock", Icons.Filled.Info, DetailRed, Modifier.weight(1f))
                        }
                        DetailLocation(food) {
                            val query = if (food.latitude != null && food.longitude != null) "${food.latitude},${food.longitude}" else food.location
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")))
                            } catch (_: Exception) {
                                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}"))) }
                                catch (_: Exception) { Toast.makeText(context, "Aplikasi peta tidak tersedia.", Toast.LENGTH_SHORT).show() }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailSection("Deskripsi Singkat", "sb_detail_description", Icons.Filled.Description)
                            Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                                DetailText(food.description.ifBlank { "Belum ada deskripsi." }, 14, DetailMuted, modifier = Modifier.padding(16.dp))
                            }
                        }
                        Column(Modifier.fillMaxWidth().background(DetailPale, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailSection("Kualitas & Alergen", "sb_detail_quality", Icons.Filled.CheckCircle)
                            DetailInfo("Kondisi Kemasan", food.foodCondition.ifBlank { "Belum diinformasikan." }, "sb_detail_condition", Icons.Filled.CheckCircle, DetailLavender, DetailPurple)
                            DetailInfo("Peringatan Alergen", food.allergens.ifBlank { "Informasi alergen belum tersedia. Konfirmasi kepada pemberi." }, "sb_detail_allergen", Icons.Filled.Warning, DetailGold, Color(0xFF604600))
                        }
                        Row(Modifier.fillMaxWidth().background(Color(0xFFF5EAF9), RoundedCornerShape(14.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DetailIcon("sb_welcome_handshake", Icons.Filled.CheckCircle, 28, DetailPurple)
                            DetailText("Komitmen Bersama: Mohon ambil sesuai estimasi porsi kebutuhan untuk memberi kesempatan kepada warga sekitar yang lain.", 12, DetailPurple, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
                DetailFooter(food, available, pickup)
            }
        }
    }
}

@Composable
private fun DetailMessage(title: String, message: String, label: String, action: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailText(title, 18, DetailInk, FontWeight.Bold)
        DetailText(message, 14, DetailMuted)
        if (action != null) Button(onClick = action, colors = ButtonDefaults.buttonColors(containerColor = DetailPurple)) { Text(label) }
    }
}

@Composable
private fun DetailHero(food: DetailRemoteFood, available: Boolean, share: () -> Unit) {
    val fallback = when (food.id) {
        "demo-food-001" -> detailResource("sb_detail_nasi_ayam").takeIf { it != 0 } ?: R.drawable.sb_food_nasi_ayam
        "demo-food-002" -> R.drawable.sb_food_pastry
        "demo-food-003" -> R.drawable.sb_food_pisang
        "demo-food-004" -> R.drawable.sb_food_snack_box
        else -> 0
    }
    val urls = listOfNotNull(food.photoUrl1, food.photoUrl2, food.photoUrl3).filter { it.isNotBlank() }.distinct()
    var photoIndex by remember(food.id, urls) { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().height(266.dp)) {
        DetailPhoto(urls.getOrNull(photoIndex), fallback, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, DetailPurple.copy(alpha = 0.52f)))))
        Row(Modifier.align(Alignment.TopStart).padding(16.dp).background(DetailBg, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val icon = when(food.category) { "Makanan Berat" -> "sb_home_meal"; "Roti & Pastry" -> "sb_home_pastry"; "Buah & Sayur" -> "sb_home_fruit"; "Minuman & Camilan" -> "sb_home_snack"; else -> "sb_home_all" }
            DetailIcon(icon, Icons.Filled.Restaurant, 16, DetailPurple)
            DetailText(food.category, 12, DetailPurple, FontWeight.SemiBold)
        }
        IconButton(onClick = share, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(DetailBg, CircleShape).size(40.dp)) {
            DetailIcon("sb_detail_share", Icons.Filled.Share, 20, DetailInk, "Bagikan")
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 24.dp).background(DetailGold, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DetailIcon("sb_home_portion", Icons.Filled.Info, 15, DetailInk)
            DetailText(if (available) "${food.availablePortions} Porsi Tersedia" else "Tidak tersedia", 12, DetailInk, FontWeight.Bold)
        }
        if (urls.size > 1) {
            TextButton(onClick = { photoIndex = (photoIndex + 1) % urls.size }, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 18.dp), colors = ButtonDefaults.textButtonColors(containerColor = DetailBg, contentColor = DetailPurple)) {
                Text("${photoIndex + 1}/${urls.size} • Berikutnya", fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DetailIdentity(food: DetailRemoteFood, provider: String) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 1.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailIcon("sb_welcome_leaf", Icons.Filled.Info, 13, DetailPurple)
                DetailText(if (food.safetyConfirmed) "MAKANAN SURPLUS • DIKONFIRMASI PEMBERI" else "MAKANAN SURPLUS", 10, DetailPurple, FontWeight.Bold)
            }
            Text(food.name, fontFamily = Epilogue, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 28.sp, color = DetailInk)
            Row(Modifier.fillMaxWidth().background(DetailPale, RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val avatar = if (food.providerId == "demo-user-002") detailResource("sb_detail_provider") else 0
                if (avatar != 0) Image(painterResource(avatar), null, Modifier.size(48.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                else Icon(Icons.Filled.AccountCircle, null, Modifier.size(48.dp), tint = DetailPurple)
                DetailText(provider, 16, DetailInk, FontWeight.SemiBold, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DetailTimeCard(label: String, value: String, asset: String, icon: ImageVector, tint: Color, modifier: Modifier) {
    Column(modifier.background(DetailPale, RoundedCornerShape(14.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailIcon(asset, icon, 20, tint)
        Spacer(Modifier.height(4.dp))
        DetailText(label, 11, DetailMuted, FontWeight.SemiBold)
        DetailText(value, 14, DetailInk, FontWeight.Bold)
    }
}

@Composable
private fun DetailLocation(food: DetailRemoteFood, direction: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(DetailPale, RoundedCornerShape(14.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            DetailIcon("sb_home_location", Icons.Filled.Info, 23, DetailPurple)
            Column(Modifier.weight(1f)) {
                DetailText("Lokasi Titik Temu", 11, DetailMuted, FontWeight.SemiBold)
                DetailText(food.location, 16, DetailInk, FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().height(110.dp).background(Color(0xFFD8CBDF), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Button(onClick = direction, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = DetailPurple), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                DetailIcon("sb_home_radius", Icons.Filled.Info, 16, DetailPurple)
                Spacer(Modifier.width(6.dp)); DetailText("Buka Petunjuk Arah", 12, DetailPurple, FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DetailSection(title: String, asset: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailIcon(asset, icon, 20, DetailPurple)
        Text(title, color = DetailInk, fontFamily = Epilogue, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
private fun DetailInfo(title: String, description: String, asset: String, icon: ImageVector, bg: Color, tint: Color) {
    Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(9.dp)).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(32.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) { DetailIcon(asset, icon, 17, tint) }
        Column(Modifier.weight(1f)) {
            DetailText(title, 13, DetailInk, FontWeight.SemiBold)
            DetailText(description, 12, DetailMuted)
        }
    }
}

@Composable
private fun DetailFooter(food: DetailRemoteFood, available: Boolean, pickup: (() -> Unit)?) {
    Surface(color = DetailBg, shadowElevation = 5.dp, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(0.85f)) {
                DetailText("Ketersediaan", 10, DetailMuted, FontWeight.SemiBold)
                DetailText(if (available) "${food.availablePortions} Porsi • Gratis" else "Tidak tersedia", 16, DetailPurple, FontWeight.Bold)
            }
            Button(onClick = { pickup?.invoke() }, enabled = available && pickup != null, modifier = Modifier.weight(1.35f).heightIn(min = 48.dp), shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = DetailPurple, contentColor = Color.White), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                DetailIcon("sb_welcome_brand_badge", Icons.Filled.CheckCircle, 20, LocalContentColor.current)
                Spacer(Modifier.width(6.dp))
                DetailText("Ajukan Pengambilan", 13, LocalContentColor.current, FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DetailText(text: String, size: Int, color: Color, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontFamily = Manrope, fontWeight = weight, fontSize = size.sp, lineHeight = (size + 5).sp, color = color)
}

// Dynamic lookup lets the screen build even if the nine optional Figma assets
// have not yet been exported. The existing welcome/home assets are reused.
@Composable
private fun detailResource(name: String): Int {
    val context = LocalContext.current
    return remember(context, name) { context.resources.getIdentifier(name, "drawable", context.packageName) }
}

@Composable
private fun DetailIcon(asset: String, fallback: ImageVector, size: Int, tint: Color, description: String? = null) {
    val res = detailResource(asset)
    if (res != 0) Image(painterResource(res), description, Modifier.size(size.dp), colorFilter = ColorFilter.tint(tint), contentScale = ContentScale.Fit)
    else Icon(fallback, description, Modifier.size(size.dp), tint = tint)
}

@Composable
private fun DetailPhoto(url: String?, fallback: Int, modifier: Modifier) {
    if (url?.startsWith("https://", ignoreCase = true) == true) {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = "Foto makanan",
            modifier = modifier,
            contentScale = ContentScale.Crop,
            loading = {
                Box(Modifier.fillMaxSize().background(DetailLavender), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DetailPurple)
                }
            },
            error = {
                Box(Modifier.fillMaxSize().background(DetailLavender), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Image, "Foto belum tersedia", Modifier.size(48.dp), tint = DetailPurple)
                }
            }
        )
        return
    }
    val image = rememberFoodPhoto(url)
    when {
        image != null -> Image(image, "Foto makanan", modifier, contentScale = ContentScale.Crop)
        fallback != 0 -> Image(painterResource(fallback), "Foto makanan demo", modifier, contentScale = ContentScale.Crop)
        else -> Box(modifier.background(DetailLavender), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Image, "Foto belum tersedia", Modifier.size(48.dp), tint = DetailPurple) }
    }
}

// Shared by Home and Detail: UploadScreen currently saves an absolute path
// in the app-private filesDir. Content URIs and HTTPS images also work.
@Composable
internal fun rememberFoodPhoto(url: String?): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<ImageBitmap?>(null, url, context) {
        value = null
        if (!url.isNullOrBlank()) {
            value = withContext(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(url)
                    val stream = when (uri.scheme) {
                        null, "file" -> {
                            val path = if (uri.scheme == "file") uri.path else url
                            val file = path?.let { File(it).canonicalFile }
                            val root = context.filesDir.canonicalFile
                            // Only app-owned photo files; never arbitrary device paths.
                            if (file != null && file.path.startsWith(root.path + File.separator) && file.isFile) {
                                file.inputStream()
                            } else null
                        }
                        "content" -> context.contentResolver.openInputStream(uri)
                        "https" -> URL(url).openConnection().apply {
                            connectTimeout = 7000
                            readTimeout = 7000
                        }.getInputStream()
                        else -> null
                    }
                    stream?.use { input ->
                        // Bound memory consumption for untrusted images.
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            total += n
                            if (total > 8 * 1024 * 1024) return@use null
                            output.write(buffer, 0, n)
                        }
                        val bytes = output.toByteArray()
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
            }
        }
    }
    return bitmap
}

private fun detailTime(epoch: Long?): String {
    if (epoch == null) return "Belum tersedia"
    val zone = ZoneId.of("Asia/Jakarta")
    val dateTime = Instant.ofEpochMilli(epoch).atZone(zone)
    val locale = Locale.forLanguageTag("id-ID")
    val clock = dateTime.format(DateTimeFormatter.ofPattern("HH.mm", locale))
    val date = if (dateTime.toLocalDate() == LocalDate.now(zone)) "Hari ini" else dateTime.format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale))
    return "$date, $clock WIB"
}
