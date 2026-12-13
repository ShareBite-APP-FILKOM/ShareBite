package com.app.sharebite.ui.screens.notification

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Kelompok tampilan pada halaman Notifikasi (sesuai Figma). */
enum class NotificationGroup(val label: String) {
    TODAY("Hari Ini"),
    YESTERDAY("Kemarin"),
    EARLIER("Sebelumnya")
}

private fun daysBetween(createdAt: Long, now: Long): Long {
    val zone = ZoneId.systemDefault()
    val created = Instant.ofEpochMilli(createdAt).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return ChronoUnit.DAYS.between(created, today)
}

fun notificationGroupOf(
    createdAt: Long,
    now: Long = System.currentTimeMillis()
): NotificationGroup {
    val days = daysBetween(createdAt, now)
    return when {
        days <= 0L -> NotificationGroup.TODAY
        days == 1L -> NotificationGroup.YESTERDAY
        else -> NotificationGroup.EARLIER
    }
}

/**
 * Contoh hasil: "Baru saja", "10m lalu", "2 jam lalu",
 * "Kemarin, 09.20", "3 hari lalu", "01 Nov 2024".
 */
fun formatNotificationTime(
    createdAt: Long,
    now: Long = System.currentTimeMillis()
): String {
    val zone = ZoneId.systemDefault()
    val created = Instant.ofEpochMilli(createdAt).atZone(zone)
    val nowZoned = Instant.ofEpochMilli(now).atZone(zone)

    val minutes = Duration.between(created, nowZoned).toMinutes()
    val days = daysBetween(createdAt, now)

    return when {
        minutes < 1 -> "Baru saja"
        days <= 0L && minutes < 60 -> "${minutes}m lalu"
        days <= 0L -> "${minutes / 60} jam lalu"
        days == 1L -> "Kemarin, " + created.format(DateTimeFormatter.ofPattern("HH.mm"))
        days < 7L -> "$days hari lalu"
        else -> created.format(
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
        )
    }
}