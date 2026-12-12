package com.app.sharebite.ui.screens.upload

import android.app.TimePickerDialog
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.sharebite.data.local.AppDatabase
import com.app.sharebite.data.local.entity.FoodEntity
import com.app.sharebite.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList

@Composable
fun UploadScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val foodDao = remember { AppDatabase.getDatabase(context).foodDao() }

// State Foto (Tetap tersimpan saat layar berotasi)
    val photoPaths = rememberSaveable(
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf<String>() }
    var activePhotoSlot by rememberSaveable { mutableIntStateOf(0) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = copyUriToInternalStorage(context, uri)
                if (savedPath != null) {
                    if (activePhotoSlot < photoPaths.size) {
                        photoPaths[activePhotoSlot] = savedPath
                    } else if (photoPaths.size < 3) {
                        photoPaths.add(savedPath)
                    }
                } else {
                    Toast.makeText(context, "Gagal memuat foto.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

// State Detail Makanan
    var foodName by rememberSaveable { mutableStateOf("") }
    val categories = listOf(
        "Makanan Berat",
        "Roti & Pastry",
        "Buah-buahan",
        "Sayuran & Mentah",
        "Minuman"
    )
    var selectedCategory by rememberSaveable { mutableStateOf("Makanan Berat") }
    var description by rememberSaveable { mutableStateOf("") }
    var portions by rememberSaveable { mutableIntStateOf(1) }

    val conditions = listOf(
        "Baru Dimasak / Hangat",
        "Siap Santap",
        "Kemasan Utuh",
        "Bahan Segar"
    )
    var selectedCondition by rememberSaveable { mutableStateOf("Baru Dimasak / Hangat") }

    // State Waktu (Default: disiapkan sekarang, batas ambil +4 jam ke depan)
    var preparedAtMillis by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis())
    }
    var pickupDeadlineMillis by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis() + 4 * 60 * 60 * 1000L)
    }

    // State Lokasi Pengambilan
    var locationAddress by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable { mutableStateOf<Double?>(null) }

    // State Jaminan Higienitas & Keamanan
    var hygieneChecked by rememberSaveable { mutableStateOf(false) }
    var halalSafeChecked by rememberSaveable { mutableStateOf(false) }
    var allergenFreeChecked by rememberSaveable { mutableStateOf(false) }

    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val navigateBack: () -> Unit = {
        val action = actions.find {
            it.first.contains("Batal", ignoreCase = true) ||
                    it.first.contains("Bagikan", ignoreCase = true)
        } ?: actions.firstOrNull()
        action?.second?.invoke()
    }

    Scaffold(
        containerColor = ShareBiteBackground,
        topBar = {
            Surface(
                color = ShareBiteBackground,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ShareBiteLavender)
                            .clickable { navigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = ShareBiteDarkPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Unggah Makanan",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShareBiteTextPrimary
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // 1. Banner Header Edukasi
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ShareBiteSurface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ShareBiteLavender
                    ) {
                        Text(
                            text = "FORMULIR UNGGAH MAKANAN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteDarkPurple,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(ShareBiteDarkPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = ShareBiteWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bantu Kurangi Food Waste",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Lengkapi detail hidangan lezatmu agar tetangga dan relawan bisa mengambil tepat waktu.",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = ShareBiteTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Foto Makanan (Maks. 3 Foto)
            SectionLabel(title = "Foto Makanan", isRequired = true)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Slot 1: Foto Utama (Lebih lebar)
                PhotoUploadSlot(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(126.dp),
                    imagePath = photoPaths.getOrNull(0),
                    title = "Foto Utama",
                    subtitle = "Maks. 3 foto (Jelas)",
                    onSelectClick = {
                        activePhotoSlot = 0
                        imagePickerLauncher.launch("image/*")
                    },
                    onRemoveClick = {
                        if (photoPaths.isNotEmpty()) photoPaths.removeAt(0)
                    }
                )

                // Slot 2 & 3
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PhotoUploadSlot(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        imagePath = photoPaths.getOrNull(1),
                        title = "Tambah foto",
                        subtitle = null,
                        compact = true,
                        onSelectClick = {
                            activePhotoSlot = if (photoPaths.size >= 1) 1 else 0
                            imagePickerLauncher.launch("image/*")
                        },
                        onRemoveClick = {
                            if (photoPaths.size > 1) photoPaths.removeAt(1)
                        }
                    )
                    PhotoUploadSlot(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        imagePath = photoPaths.getOrNull(2),
                        title = "Tambah foto",
                        subtitle = null,
                        compact = true,
                        onSelectClick = {
                            activePhotoSlot = if (photoPaths.size >= 2) 2 else photoPaths.size
                            imagePickerLauncher.launch("image/*")
                        },
                        onRemoveClick = {
                            if (photoPaths.size > 2) photoPaths.removeAt(2)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tips: Tampilkan makanan dalam wadah tertutup yang bersih atau porsi siap saji untuk membangun rasa percaya penerima.",
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = ShareBiteTextMuted
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Nama Makanan
            SectionLabel(title = "Nama Makanan", isRequired = true)
            Spacer(modifier = Modifier.height(6.dp))
            UploadTextField(
                value = foodName,
                onValueChange = {
                    foodName = it
                    errorMessage = null
                },
                placeholder = "cth. Nasi Kotak Ayam Bakar Komplit"
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Kategori Makanan
            SectionLabel(title = "Kategori Makanan", isRequired = true)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategory == category
                    Surface(
                        onClick = { selectedCategory = category },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) ShareBiteDarkPurple else ShareBiteSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) ShareBiteDarkPurple else ShareBiteLavender
                        )
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) ShareBiteWhite else ShareBiteTextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Kondisi Makanan (Mapping ke FoodEntity.foodCondition)
            SectionLabel(title = "Kondisi Hidangan", isRequired = true)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(conditions) { condition ->
                    val isSelected = selectedCondition == condition
                    Surface(
                        onClick = { selectedCondition = condition },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) ShareBitePrimary else ShareBiteSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) ShareBitePrimary else ShareBiteLavender
                        )
                    ) {
                        Text(
                            text = condition,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) ShareBiteWhite else ShareBiteTextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Deskripsi & Catatan Surplus
            SectionLabel(title = "Deskripsi & Catatan", isRequired = false)
            Spacer(modifier = Modifier.height(6.dp))
            UploadTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = "Isi deskripsi singkat makananan.",
                singleLine = false,
                minLines = 3
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 7. Jumlah Porsi (Stepper)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ShareBiteWhite,
                border = BorderStroke(1.dp, ShareBiteLavender)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jumlah Porsi *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteTextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Berapa porsi yang ingin dibagikan?",
                            fontSize = 12.sp,
                            color = ShareBiteTextSecondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Tombol Kurang (-)
                        Surface(
                            onClick = { if (portions > 1) portions-- },
                            shape = CircleShape,
                            color = ShareBiteSurface,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "−",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ShareBiteDarkPurple
                                )
                            }
                        }

                        Text(
                            text = portions.toString(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShareBiteTextPrimary,
                            modifier = Modifier.widthIn(min = 24.dp),
                            textAlign = TextAlign.Center
                        )

                        // Tombol Tambah (+)
                        Surface(
                            onClick = { if (portions < 100) portions++ },
                            shape = CircleShape,
                            color = ShareBiteDarkPurple,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Tambah Porsi",
                                    tint = ShareBiteWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 8. Waktu Selesai Disiapkan & Batas Waktu Pengambilan
            SectionLabel(title = "Waktu Selesai Disiapkan", isRequired = false)
            Spacer(modifier = Modifier.height(6.dp))
            TimeSelectorCard(
                timestampMillis = preparedAtMillis,
                onClick = {
                    showTimePicker(context, preparedAtMillis, ensureFuture = false) { picked ->
                        preparedAtMillis = picked
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            SectionLabel(title = "Batas Waktu Pengambilan", isRequired = true)
            Spacer(modifier = Modifier.height(6.dp))
            TimeSelectorCard(
                timestampMillis = pickupDeadlineMillis,
                onClick = {
                    showTimePicker(context, pickupDeadlineMillis, ensureFuture = true) { picked ->
                        pickupDeadlineMillis = picked
                        errorMessage = null
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ShareBiteAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = ShareBiteWarning,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Penting: Makanan akan otomatis diarsipkan setelah batas waktu ini.",
                    fontSize = 11.5.sp,
                    color = ShareBiteWarning,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 9. Lokasi Pengambilan (Manual / GPS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel(title = "Lokasi Pengambilan", isRequired = true)

                Surface(
                    onClick = {
                        locationAddress = "Jl. Veteran No. 8, Depan Pos Satpam FILKOM UB"
                        latitude = -7.9539
                        longitude = 112.6149
                        errorMessage = null
                        Toast.makeText(
                            context,
                            "Titik lokasi GPS FILKOM UB diterapkan",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(50),
                    color = ShareBiteLavender
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = ShareBiteDarkPurple,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Gunakan Lokasi Saat Ini",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ShareBiteDarkPurple
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            UploadTextField(
                value = locationAddress,
                onValueChange = {
                    locationAddress = it
                    errorMessage = null
                },
                placeholder = "Masukkan alamat atau titik temu pengambilan...",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = ShareBiteDarkPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Preview Peta Mini Radius 15 Meter
            MapRadiusPreviewCard(
                address = locationAddress.ifBlank { "Area Kampus Universitas Brawijaya, Malang" }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 10. Jaminan Higienitas & Keamanan
            SectionLabel(title = "Jaminan Higienitas & Keamanan", isRequired = true)
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ShareBiteWhite,
                border = BorderStroke(1.dp, ShareBiteLavender)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SafetyCheckboxRow(
                        checked = hygieneChecked,
                        onCheckedChange = {
                            hygieneChecked = it
                            errorMessage = null
                        },
                        title = "Makanan dikemas rapat & higienis",
                        subtitle = "Tersimpan dalam wadah steril dan layak konsumsi"
                    )

                    HorizontalDivider(color = ShareBiteSurface)

                    SafetyCheckboxRow(
                        checked = halalSafeChecked,
                        onCheckedChange = {
                            halalSafeChecked = it
                            errorMessage = null
                        },
                        title = "Bebas dari bahan non-halal / kadaluarsa",
                        subtitle = "Memastikan standar konsumsi aman bagi semua kalangan"
                    )

                    HorizontalDivider(color = ShareBiteSurface)

                    SafetyCheckboxRow(
                        checked = allergenFreeChecked,
                        onCheckedChange = { allergenFreeChecked = it },
                        title = "Bebas alergen umum (Kacang / Seafood / Telur)",
                        subtitle = "Centang jika aman untuk penderita alergi spesifik"
                    )
                }
            }

            // Pesan Error Validasi
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ShareBiteErrorContainer
                ) {
                    Text(
                        text = errorMessage!!,
                        color = ShareBiteError,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 11. Tombol Publikasi: Bagikan Sekarang
            Button(
                onClick = {
                    val cleanName = foodName.trim()
                    val cleanLocation = locationAddress.trim()
                    val cleanDescription = description.trim().ifEmpty {
                        "Hidangan surplus layak konsumsi dalam kondisi $selectedCondition."
                    }

                    when {
                        cleanName.isEmpty() ->
                            errorMessage = "Nama makanan wajib diisi."
                        portions <= 0 ->
                            errorMessage = "Jumlah porsi minimal 1 porsi."
                        pickupDeadlineMillis <= System.currentTimeMillis() ->
                            errorMessage = "Batas waktu pengambilan harus lebih dari waktu sekarang."
                        cleanLocation.isEmpty() ->
                            errorMessage = "Lokasi pengambilan wajib diisi atau pilih lokasi saat ini."
                        !hygieneChecked || !halalSafeChecked ->
                            errorMessage = "Wajib menyetujui dua jaminan higienitas & keamanan utama."
                        else -> {
                            isSubmitting = true
                            scope.launch {
                                val prefs = context.getSharedPreferences(
                                    "sharebite_auth",
                                    Context.MODE_PRIVATE
                                )
                                val activeUserId = prefs.getString("active_user_id", null)
                                    ?: "user-demo-001"

                                val newFood = FoodEntity(
                                    id = "food-${UUID.randomUUID()}",
                                    providerId = activeUserId,
                                    name = cleanName,
                                    category = selectedCategory,
                                    description = cleanDescription,
                                    totalPortions = portions,
                                    availablePortions = portions,
                                    photoUrl1 = photoPaths.getOrNull(0),
                                    photoUrl2 = photoPaths.getOrNull(1),
                                    photoUrl3 = photoPaths.getOrNull(2),
                                    location = cleanLocation,
                                    latitude = latitude ?: -7.9539,
                                    longitude = longitude ?: 112.6149,
                                    preparedAt = preparedAtMillis,
                                    pickupDeadline = pickupDeadlineMillis,
                                    foodCondition = selectedCondition,
                                    allergens = if (allergenFreeChecked) {
                                        "Bebas alergen umum (Kacang, Seafood, Telur)"
                                    } else {
                                        "Periksa kandungan alergen ke penyedia"
                                    },
                                    safetyConfirmed = true,
                                    status = "AVAILABLE",
                                    createdAt = System.currentTimeMillis()
                                )

                                foodDao.upsertFood(newFood)
                                isSubmitting = false

                                Toast.makeText(
                                    context,
                                    "Makanan berhasil dipublikasikan ke beranda!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                navigateBack()
                            }
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShareBiteDarkPurple,
                    contentColor = ShareBiteWhite
                )
            ) {
                Text(
                    text = if (isSubmitting) "Mempublikasikan..." else "Bagikan Sekarang",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Makanan yang dibagikan harus layak konsumsi dan 100% bebas biaya",
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                color = ShareBiteTextMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(title: String, isRequired: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = ShareBiteTextPrimary
        )
        if (isRequired) {
            Text(
                text = " *",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ShareBiteError
            )
        }
    }
}

@Composable
private fun UploadTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 13.sp,
                color = ShareBiteTextMuted
            )
        },
        leadingIcon = leadingIcon,
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = ShareBiteSurface,
            unfocusedContainerColor = ShareBiteSurface,
            disabledContainerColor = ShareBiteSurface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = ShareBiteDarkPurple,
            focusedTextColor = ShareBiteTextPrimary,
            unfocusedTextColor = ShareBiteTextPrimary
        )
    )
}

@Composable
private fun PhotoUploadSlot(
    modifier: Modifier = Modifier,
    imagePath: String?,
    title: String,
    subtitle: String?,
    compact: Boolean = false,
    onSelectClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    val bitmap = remember(imagePath) {
        imagePath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ShareBiteSurface)
            .border(
                width = 1.2.dp,
                color = if (bitmap != null) ShareBiteDarkPurple else ShareBiteOutline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onSelectClick() },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Badge Hapus Foto
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { onRemoveClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Hapus Foto",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else if (compact) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = ShareBiteDarkPurple,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ShareBiteDarkPurple
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(ShareBiteLavender, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CameraVectorIcon(
                        tint = ShareBiteDarkPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ShareBiteTextPrimary
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 10.5.sp,
                        color = ShareBiteTextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSelectorCard(
    timestampMillis: Long,
    onClick: () -> Unit
) {
    val formattedText = remember(timestampMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val today = Calendar.getInstance()
        val isToday = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFormat = SimpleDateFormat("dd MMM", Locale("id", "ID"))
        val prefix = if (isToday) "Hari ini" else dateFormat.format(Date(timestampMillis))
        "$prefix, ${timeFormat.format(Date(timestampMillis))} WIB"
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ShareBiteSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClockVectorIcon(
                    tint = ShareBiteDarkPurple,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = formattedText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ShareBiteTextPrimary
                )
            }
            Text(
                text = "Ubah Jam",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ShareBiteDarkPurple
            )
        }
    }
}

@Composable
private fun MapRadiusPreviewCard(address: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ShareBiteLavender),
        color = Color(0xFFEDF2EC)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Ilustrasi Peta & Radius 15 Meter
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Blok taman/kampus
                drawRoundRect(
                    color = Color(0xFFDCE8D8),
                    topLeft = Offset(w * 0.06f, h * 0.14f),
                    size = Size(w * 0.34f, h * 0.45f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = Color(0xFFE3DCEB),
                    topLeft = Offset(w * 0.62f, h * 0.12f),
                    size = Size(w * 0.32f, h * 0.52f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                // Garis jalan
                drawLine(
                    color = Color.White,
                    start = Offset(0f, h * 0.48f),
                    end = Offset(w, h * 0.56f),
                    strokeWidth = 10.dp.toPx()
                )
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.48f, 0f),
                    end = Offset(w * 0.52f, h),
                    strokeWidth = 9.dp.toPx()
                )

                // Lingkaran radius 15m di titik pusat
                val center = Offset(w * 0.5f, h * 0.5f)
                drawCircle(
                    color = ShareBitePrimary.copy(alpha = 0.18f),
                    radius = 34.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = ShareBitePrimary,
                    radius = 34.dp.toPx(),
                    center = center,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                )
                drawCircle(
                    color = ShareBiteDarkPurple,
                    radius = 7.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = center
                )
            }

            // Label alamat & radius di bagian bawah peta
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp),
                shape = RoundedCornerShape(10.dp),
                color = ShareBiteWhite.copy(alpha = 0.94f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = ShareBiteDarkPurple,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$address • Radius akurat 15m",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = ShareBiteTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = ShareBiteDarkPurple,
                uncheckedColor = ShareBiteOutline,
                checkmarkColor = ShareBiteWhite
            ),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ShareBiteTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = ShareBiteTextSecondary
            )
        }
    }
}

@Composable
private fun CameraVectorIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.1f, h * 0.26f),
            size = Size(w * 0.8f, h * 0.56f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.8.dp.toPx())
        )
        val topCap = Path().apply {
            moveTo(w * 0.32f, h * 0.26f)
            lineTo(w * 0.38f, h * 0.15f)
            lineTo(w * 0.62f, h * 0.15f)
            lineTo(w * 0.68f, h * 0.26f)
        }
        drawPath(path = topCap, color = tint, style = Stroke(width = 1.8.dp.toPx()))
        drawCircle(
            color = tint,
            radius = w * 0.15f,
            center = Offset(w * 0.5f, h * 0.54f),
            style = Stroke(width = 1.8.dp.toPx())
        )
    }
}

@Composable
private fun ClockVectorIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.42f
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.55f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.45f, center.y + radius * 0.15f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun showTimePicker(
    context: Context,
    initialMillis: Long,
    ensureFuture: Boolean,
    onTimeSelected: (Long) -> Unit
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initialMillis }
    TimePickerDialog(
        context,
        { _, selectedHour, selectedMinute ->
            val updated = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, selectedHour)
                set(Calendar.MINUTE, selectedMinute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (ensureFuture && updated.timeInMillis <= System.currentTimeMillis()) {
                updated.add(Calendar.DAY_OF_YEAR, 1)
            }
            onTimeSelected(updated.timeInMillis)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    ).show()
}

private suspend fun copyUriToInternalStorage(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, "food_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        }.getOrNull()
    }