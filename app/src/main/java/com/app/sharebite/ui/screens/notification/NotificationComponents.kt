package com.app.sharebite.ui.screens.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.sharebite.data.model.NotificationItem
import com.app.sharebite.data.model.NotificationType

private val UnreadDotColor = Color(0xFFF59E0B)

private data class NotificationTypeStyle(
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
private fun NotificationType.style(): NotificationTypeStyle {
    val colors = MaterialTheme.colorScheme
    return when (this) {
        NotificationType.NEW_REQUEST -> NotificationTypeStyle(
            Icons.Outlined.VolunteerActivism, colors.primaryContainer, colors.primary
        )
        NotificationType.REQUEST_APPROVED -> NotificationTypeStyle(
            Icons.Filled.CheckCircle, colors.primaryContainer, colors.primary
        )
        NotificationType.REQUEST_REJECTED -> NotificationTypeStyle(
            Icons.Filled.Cancel, colors.errorContainer, colors.error
        )
        NotificationType.PICKUP_REMINDER -> NotificationTypeStyle(
            Icons.Outlined.AccessTime, colors.tertiaryContainer, colors.onTertiaryContainer
        )
        NotificationType.PICKUP_COMPLETED -> NotificationTypeStyle(
            Icons.Outlined.CheckCircle, colors.primaryContainer, colors.primary
        )
        NotificationType.OTHER -> NotificationTypeStyle(
            Icons.Outlined.NotificationsNone, colors.surfaceVariant, colors.onSurfaceVariant
        )
    }
}

/** Judul grup ("Hari Ini") + chip jumlah notifikasi belum dibaca ("2 Baru"). */
@Composable
internal fun NotificationSectionHeader(
    label: String,
    unreadCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (unreadCount > 0) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$unreadCount Baru",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/** Satu kartu notifikasi. Belum dibaca: kartu putih, judul tebal, titik oranye. */
@Composable
internal fun NotificationCard(
    item: NotificationItem,
    isProcessing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val style = item.type.style()
    val timeLabel = remember(item.createdAt) { formatNotificationTime(item.createdAt) }

    val containerColor = if (item.isRead) colors.surface else Color.White

    Card(
        onClick = onClick,
        enabled = !isProcessing,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            disabledContainerColor = containerColor
        ),
        border = if (item.isRead) null
        else BorderStroke(1.dp, colors.primary.copy(alpha = 0.18f)),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (item.isRead) 0.dp else 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ikon bulat + titik belum dibaca
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(style.containerColor, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = style.icon,
                        contentDescription = null,
                        tint = style.contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (!item.isRead) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .size(12.dp)
                            .background(UnreadDotColor, CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                            .semantics { contentDescription = "Belum dibaca" }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.size(4.dp))

                Text(
                    text = item.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.primary
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}