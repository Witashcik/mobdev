package ru.witashcik.mobraz.chatlab.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object MessageTimeFormatter {
    private val formatter = DateTimeFormatter.ofPattern("dd.MM HH:mm")

    fun format(unixTime: String?): String {
        val millis = unixTime?.toLongOrNull() ?: return ""
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
}
