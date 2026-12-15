package com.app.sharebite.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.app.sharebite.R
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import coil3.compose.SubcomposeAsyncImage
import java.time.Instant
import java.time.OffsetDateTime
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.app.sharebite.ui.screens.pickup.rememberFoodPhoto
import com.app.sharebite.ui.theme.Epilogue
import com.app.sharebite.ui.theme.Manrope
import io.github.jan.supabase.postgrest.postgrest

private val Bg = Color(0xFFFEF7FF)
private val Purple = Color(0xFF59317E)
private val Ink = Color(0xFF1E1A23)
private val Muted = Color(0xFF4B444F)
private val Pale = Color(0xFFF4EBF9)
private val Lavender = Color(0xFFE9DFF1)
private val Gold = Color(0xFFFFDF93)
private val Red = Color(0xFFBA1A1A)

// UI model; HomeRoute maps the live Supabase data to this model.
data class HomeFoodUi(
    val id: String,
    val name: String,
    val provider: String,
    val category: String,
    val availablePortions: Int,
    val location: String,
    val deadline: String,
    val condition: String,
    val imageRes: Int,
    val distanceKm: Double? = null,
    val lowStock: Boolean = false,
    val photoPath: String? = null
)

// Preview data mirrors the seed records, not a live Room query.
// Distances are illustrative values from the Figma prototype.
private val previewFoods = listOf(
    HomeFoodUi("demo-food-001", "Nasi Kotak Ayam Bakar", "Resto Sambal Hijau", "Makanan Berat", 10,
        "FILKOM Universitas Brawijaya", "Hari ini, 18.00 WIB", "Baru dimasak", R.drawable.sb_food_nasi_ayam, 0.6),
    HomeFoodUi("demo-food-002", "Aneka Roti Manis & Pastry", "Toko Roti Bu Siti", "Roti & Pastry", 6,
        "Soekarno Hatta, Malang", "Hari ini, 17.30 WIB", "Layak konsumsi", R.drawable.sb_food_pastry, 1.2),
    HomeFoodUi("demo-food-003", "Pisang Cavendish Segar", "Dimas Anggara", "Buah & Sayur", 4,
        "Lowokwaru, Malang", "Hari ini, 19.00 WIB", "Segar", R.drawable.sb_food_pisang, 1.8, true),
    HomeFoodUi("demo-food-004", "Snack Box Rapat", "Resto Sambal Hijau", "Minuman & Camilan", 12,
        "Ketawanggede, Malang", "Hari ini, 16.00 WIB", "Kemasan tersegel", R.drawable.sb_food_snack_box, 2.4)
)

private data class HomeCategory(val name: String, val icon: Int)
private val categories = listOf(
    HomeCategory("Semua", R.drawable.sb_home_all),
    HomeCategory("Makanan Berat", R.drawable.sb_home_meal),
    HomeCategory("Roti & Pastry", R.drawable.sb_home_pastry),
    HomeCategory("Buah & Sayur", R.drawable.sb_home_fruit),
    HomeCategory("Minuman & Camilan", R.drawable.sb_home_snack)
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    foods: List<HomeFoodUi> = previewFoods,
    userName: String = "Dimas Anggara",
    onFoodClick: ((String) -> Unit)? = null,
    onNotificationClick: (() -> Unit)? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("Semua") }
    var sort by rememberSaveable { mutableStateOf("Terbaru") }
    var menuOpen by remember { mutableStateOf(false) }
    val filtered = foods.filter { food ->
        (selected == "Semua" || food.category == selected) &&
                (query.isBlank() || listOf(food.name, food.provider, food.location, food.category)
                    .any { it.contains(query.trim(), ignoreCase = true) })
    }.let { list ->
        when (sort) {
            "Porsi terbanyak" -> list.sortedByDescending { it.availablePortions }
            "Nama A-Z" -> list.sortedBy { it.name.lowercase() }
            else -> list
        }
    }
    val legacyDetail = actions.firstOrNull { it.first.contains("detail", ignoreCase = true) }?.second
    val legacyNotification = actions.firstOrNull { it.first.contains("notifikasi", ignoreCase = true) }?.second
    val showDetail: (HomeFoodUi) -> Unit = { food ->
        when {
            onFoodClick != null -> onFoodClick(food.id)
            food.id == "demo-food-001" && legacyDetail != null -> legacyDetail()
            else -> Toast.makeText(context, "Detail makanan ini belum terhubung.", Toast.LENGTH_SHORT).show()
        }
    }
    val showNotification: () -> Unit = {
        val callback = onNotificationClick ?: legacyNotification
        if (callback != null) callback() else
            Toast.makeText(context, "Navigasi notifikasi belum terhubung.", Toast.LENGTH_SHORT).show()
    }
    // BottomNavigationBar is owned by the existing AppNavHost/Scaffold, not this screen.
    Column(Modifier.fillMaxSize().background(Bg)) {
        HomeHeader(showNotification)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
                        .shadow(1.dp, RoundedCornerShape(12.dp)).background(Color(0xFFF9F0FF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeIcon(R.drawable.sb_home_search, 22)
                    BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                        modifier = Modifier.weight(1f), cursorBrush = SolidColor(Purple),
                        textStyle = TextStyle(fontFamily = Manrope, fontSize = 14.sp, color = Ink),
                        decorationBox = { inner ->
                            Box { if (query.isEmpty()) HomeLabel("Cari makanan berlebih di sekitarmu...", 14, Color(0xFF7D7481), maxLines = 1); inner() }
                        })
                    Box {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE8DFED))
                            .clickable(role = Role.Button) { menuOpen = true }, contentAlignment = Alignment.Center) {
                            HomeIcon(R.drawable.sb_home_filter, 18, description = "Urutkan makanan")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            listOf("Terbaru", "Porsi terbanyak", "Nama A-Z").forEach { option ->
                                DropdownMenuItem(text = { HomeLabel(option, 14) }, onClick = { sort = option; menuOpen = false })
                            }
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 8.dp)) {
                    HomeLabel("Halo, $userName! 👋", 18, weight = FontWeight.SemiBold, heading = true, line = 24)
                    HomeLabel("Temukan makanan yang bisa kamu ambil hari ini.", 12, Muted, line = 16)
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(categories) { category ->
                        val active = category.name == selected
                        Row(Modifier.height(32.dp).clip(CircleShape).background(if (active) Purple else Pale)
                            .clickable(role = Role.Button) { selected = category.name }.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HomeIcon(category.icon, 16, tint = if (active) Color.White else Muted)
                            HomeLabel(category.name, 12, if (active) Color.White else Muted, FontWeight.SemiBold, line = 16)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    HomeLabel("Makanan Tersedia", 18, weight = FontWeight.SemiBold, heading = true, line = 24, modifier = Modifier.weight(1f))
                    Row(Modifier.width(129.dp).clip(CircleShape).background(Pale).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HomeIcon(R.drawable.sb_home_radius, 14)
                        HomeLabel(
                            if (foods.isNotEmpty() && foods.all { it.distanceKm != null })
                                "Radius demo 3\nkm" else "Lokasi\nmakanan",
                            10, Muted, FontWeight.Bold, line = 14
                        )
                    }
                }
            }
            if (isLoading) item {
                HomeLabel("Memuat makanan...", 14, Muted, modifier = Modifier.padding(16.dp))
            } else if (errorMessage != null) item {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    HomeLabel(errorMessage, 14, Red)
                    if (onRetry != null) {
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Pale)
                            .clickable(role = Role.Button, onClick = onRetry).padding(12.dp)) {
                            HomeLabel("Coba lagi", 14, Purple, FontWeight.SemiBold)
                        }
                    }
                }
            } else if (filtered.isEmpty()) item {
                HomeLabel("Tidak ada makanan yang ditemukan.", 14, Muted, modifier = Modifier.padding(16.dp))
            }
            items(filtered, key = { it.id }) { food ->
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    FoodCard(food) { showDetail(food) }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(onNotification: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(64.dp).background(Bg).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HomeIcon(R.drawable.sb_welcome_logo, 32, description = "Logo ShareBite")
        Column(Modifier.weight(1f)) {
            HomeLabel("ShareBite", 18, Purple, FontWeight.Bold, heading = true, line = 18)
            HomeLabel("Beranda", 10, Muted, FontWeight.SemiBold, line = 14)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onNotification), contentAlignment = Alignment.Center) {
            HomeIcon(R.drawable.sb_home_notification, 24, description = "Notifikasi")
            Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(10.dp).background(Color(0xFFCFA62B), CircleShape))
        }
    }
}

@Composable
private fun FoodCard(food: HomeFoodUi, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val unavailable = food.availablePortions <= 0
    val low = food.lowStock || unavailable
    Column(Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(Color.White).clickable(role = Role.Button, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            val remoteUrl = food.photoPath?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
            val uploadedPhoto = if (remoteUrl == null) rememberFoodPhoto(food.photoPath) else null
            if (remoteUrl != null) {
                SubcomposeAsyncImage(
                    model = remoteUrl,
                    contentDescription = food.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(Modifier.fillMaxSize().background(Pale), contentAlignment = Alignment.Center) {
                            HomeLabel("Memuat foto...", 14, Muted)
                        }
                    },
                    error = {
                        Box(Modifier.fillMaxSize().background(Pale), contentAlignment = Alignment.Center) {
                            HomeLabel("Foto belum tersedia", 14, Muted)
                        }
                    }
                )
            } else if (uploadedPhoto != null) {
                Image(uploadedPhoto, contentDescription = food.name,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                val foodNameLower = food.name.lowercase()
                val foodCatLower = food.category.lowercase()
                val fallbackRes = when {
                    foodNameLower.contains("roti") || foodCatLower.contains("roti") -> R.drawable.sb_food_pastry
                    foodNameLower.contains("pisang") || foodNameLower.contains("buah") || foodNameLower.contains("cavendish") -> R.drawable.sb_food_pisang
                    foodNameLower.contains("nasi") || foodNameLower.contains("ayam") -> R.drawable.sb_food_nasi_ayam
                    else -> R.drawable.sb_food_snack_box
                }
                Image(painterResource(fallbackRes), contentDescription = food.name,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            if (food.distanceKm != null) {
                Row(Modifier.align(Alignment.TopStart).padding(12.dp).clip(CircleShape).background(Color(0xAA1E1A23))
                    .padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HomeIcon(R.drawable.sb_home_distance, 13, Color.White)
                    HomeLabel("${food.distanceKm} km", 10, Color.White, FontWeight.Bold, line = 14)
                }
            }
            Row(Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(if (low) Color(0xFFFFDAD6) else Lavender)
                .padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(6.dp).background(if (low) Red else Purple, CircleShape))
                HomeLabel(if (unavailable) "Habis" else if (low) "Tersisa Sedikit" else "Bisa Diambil", 10,
                    if (low) Red else Purple, FontWeight.Bold, line = 14)
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    HomeLabel(food.name, 16, weight = FontWeight.SemiBold, heading = true, line = 22, maxLines = 2)
                    Spacer(Modifier.height(2.dp))
                    HomeLabel(food.provider, 12, Muted, line = 16, maxLines = 1)
                }
                Row(Modifier.clip(CircleShape).background(Gold).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HomeIcon(R.drawable.sb_home_portion, 13)
                    HomeLabel("${food.availablePortions} porsi", 10, Color(0xFF241A00), FontWeight.Bold, line = 14)
                }
            }
            Spacer(Modifier.height(10.dp))
            FoodInfo(R.drawable.sb_home_location, food.location, Muted)
            Spacer(Modifier.height(4.dp))
            FoodInfo(R.drawable.sb_home_clock, "Batas ambil: ${food.deadline}", Color(0xFF765900))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeLabel(food.condition, 10, Muted, line = 14, maxLines = 2, modifier = Modifier.weight(1f))
                Box(Modifier.height(32.dp).clip(CircleShape).background(Pale).clickable(role = Role.Button, onClick = onClick)
                    .padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    HomeLabel("Lihat Detail", 12, Purple, FontWeight.SemiBold, line = 16)
                }
            }
        }
    }
}

@Composable
private fun FoodInfo(icon: Int, label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        HomeIcon(icon, 16, color)
        HomeLabel(label, 12, color, line = 16, maxLines = 2)
    }
}

@Composable
private fun HomeIcon(res: Int, size: Int, tint: Color? = null, description: String? = null) {
    Image(painterResource(res), contentDescription = description, modifier = Modifier.size(size.dp),
        colorFilter = tint?.let { ColorFilter.tint(it) }, contentScale = ContentScale.Fit)
}

@Composable
private fun HomeLabel(text: String, size: Int, color: Color = Ink, weight: FontWeight = FontWeight.Normal,
                      heading: Boolean = false, line: Int = size + 4, maxLines: Int = Int.MAX_VALUE, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontFamily = if (heading) Epilogue else Manrope, fontWeight = weight, fontSize = size.sp,
            color = color, lineHeight = line.sp, platformStyle = PlatformTextStyle(includeFontPadding = false)))
}


// API models match the current public Supabase schema, not local Room IDs.
@Serializable
private data class HomeRemoteCategory(
    @SerialName("category_name") val name: String
)

@Serializable
private data class HomeRemoteProfile(
    @SerialName("full_name") val fullName: String
)

@Serializable
private data class HomeRemoteFood(
    val id: Long,
    @SerialName("user_id") val providerId: String? = null,
    @SerialName("food_name") val name: String,
    val quantity: Int,
    @SerialName("total_quantity") val totalQuantity: Int? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("image_url_2") val imageUrl2: String? = null,
    @SerialName("image_url_3") val imageUrl3: String? = null,
    val location: String? = null,
    @SerialName("expired_at") val expiredAt: String? = null,
    @SerialName("food_condition") val condition: String? = null,
    val categories: HomeRemoteCategory? = null
)

@Serializable
private data class HomeProviderName(
    @SerialName("food_id")
    val foodId: Long,

    @SerialName("provider_name")
    val providerName: String? = null
)

private data class HomeOnlineState(
    val foods: List<HomeFoodUi> = emptyList(),
    val userName: String = "Pengguna",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@Composable
fun HomeRoute(
    onFoodClick: (String) -> Unit,
    onNotificationClick: () -> Unit
) {
    val client = remember { SupabaseProvider.client }
    var state by remember { mutableStateOf(HomeOnlineState()) }
    var retry by remember { mutableStateOf(0) }

    LaunchedEffect(client, retry) {
        state = HomeOnlineState()
        try {
            client.auth.awaitInitialization()
            val userId = client.auth.currentSessionOrNull()?.user?.id
                ?: client.auth.currentUserOrNull()?.id
            if (userId == null) {
                state = HomeOnlineState(
                    isLoading = false,
                    errorMessage = "Sesi Supabase belum tersedia. Silakan login kembali."
                )
                return@LaunchedEffect
            }

            val profile = client.from("profiles")
                .select(columns = Columns.raw("full_name")) {
                    filter { eq("id", userId) }
                }.decodeList<HomeRemoteProfile>().firstOrNull()

            val foods = client.from("food_listings")
                .select(columns = Columns.raw(
                    "id,user_id,food_name,quantity,total_quantity,image_url,image_url_2,image_url_3," +
                            "location,expired_at,food_condition,categories(category_name)"
                )) {
                    filter {
                        eq("status", "available")
                        gt("quantity", 0)
                    }
                    order("created_at", order = Order.DESCENDING)
                }.decodeList<HomeRemoteFood>()

            // Invalid/ownerless, expired and own listings cannot be requested.
            // No dummy fallback: a real empty response remains an empty list.
            val now = Instant.now()
            val providerNames = client.postgrest
                .rpc("get_food_provider_names")
                .decodeList<HomeProviderName>()
                .associate { it.foodId to it.providerName
                }
            val available = foods.mapNotNull { food ->
                val deadline = parseHomeInstant(food.expiredAt) ?: return@mapNotNull null
                if (food.providerId.isNullOrBlank() || food.providerId == userId ||
                    !deadline.isAfter(now)) return@mapNotNull null
                food.toHomeUi(deadline, providerNames[food.id])
            }
            state = HomeOnlineState(
                foods = available,
                userName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Pengguna",
                isLoading = false
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            android.util.Log.e("ShareBiteHome", "Failed to load Supabase data", error)
            state = HomeOnlineState(isLoading = false, errorMessage = "Gagal memuat makanan dari Supabase.")
        }
    }

    HomeScreen(
        foods = state.foods,
        userName = state.userName,
        onFoodClick = onFoodClick,
        onNotificationClick = onNotificationClick,
        isLoading = state.isLoading,
        errorMessage = state.errorMessage,
        onRetry = { retry++ }
    )
}

private fun parseHomeInstant(value: String?): Instant? {
    if (value.isNullOrBlank()) return null
    return runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(value.replace(' ', 'T')).toInstant() }.getOrNull()
}

private fun HomeRemoteFood.toHomeUi(
    deadline: Instant,
    providerName: String?
): HomeFoodUi
{
    val categoryName = categories?.name.orEmpty()
    val mappedCategory = when (categoryName.trim().lowercase(Locale.ROOT)) {
        "makanan berat" -> "Makanan Berat"
        "roti dan bakery", "roti & pastry", "roti dan pastry" -> "Roti & Pastry"
        "buah-buahan", "sayuran", "sayuran & mentah", "buah & sayur" -> "Buah & Sayur"
        "snack", "minuman", "minuman & camilan" -> "Minuman & Camilan"
        else -> categoryName.ifBlank { "Lainnya" }
    }
    val initialStock = totalQuantity ?: 0
    return HomeFoodUi(
        id = id.toString(),
        name = name,
        // RLS currently allows users to read only their own profile.
        provider = providerName?.takeIf { it.isNotBlank() } ?: "Pemberi makanan",
        category = mappedCategory,
        availablePortions = quantity,
        location = location?.takeIf { it.isNotBlank() } ?: "Lokasi belum tersedia",
        deadline = formatHomeDeadline(deadline.toEpochMilli()),
        condition = condition?.takeIf { it.isNotBlank() } ?: "Kondisi belum dicantumkan",
        imageRes = 0,
        photoPath = listOfNotNull(imageUrl, imageUrl2, imageUrl3)
            .firstOrNull { it.isNotBlank() },
        distanceKm = null,
        lowStock = quantity in 1..2 ||
                (initialStock > 0 && quantity.toDouble() / initialStock <= 0.25)
    )
}

private fun formatHomeDeadline(epochMillis: Long): String {
    val zone = ZoneId.of("Asia/Jakarta")
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
    val locale = Locale("id", "ID")
    val date = if (dateTime.toLocalDate() == LocalDate.now(zone)) "Hari ini"
    else dateTime.format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale))
    val time = dateTime.format(DateTimeFormatter.ofPattern("HH.mm", locale))
    return "$date, $time WIB"
}
