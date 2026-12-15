package com.app.sharebite.ui.screens.kelola_permintaan

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatRequestDate(value: String?): String {
    if (value.isNullOrBlank()) return "-"

    return runCatching {
        OffsetDateTime.parse(value)
            .atZoneSameInstant(ZoneId.of("Asia/Jakarta"))
            .format(
                DateTimeFormatter.ofPattern(
                    "dd MMM yyyy, HH.mm 'WIB'",
                    Locale.forLanguageTag("id-ID")
                )
            )
    }.getOrDefault("-")
}