package com.app.sharebite.ui.screens.kelola_permintaan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.app.sharebite.data.model.ManageRequestItem

@Composable
fun RequestFoodPhoto(
    item: ManageRequestItem,
    modifier: Modifier = Modifier
) {
    val url = item.foodImageUrl?.trim()
        ?.takeIf { it.startsWith("https://", ignoreCase = true) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (url == null) {
            RequestPhotoFallback(item.foodName)
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = "Foto ${item.foodName}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = { RequestPhotoFallback(item.foodName) },
                error = { RequestPhotoFallback(item.foodName) }
            )
        }
    }
}

@Composable
private fun RequestPhotoFallback(foodName: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = foodName.trim().take(2).uppercase().ifBlank { "-" },
            modifier = Modifier.padding(4.dp),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )
    }
}
