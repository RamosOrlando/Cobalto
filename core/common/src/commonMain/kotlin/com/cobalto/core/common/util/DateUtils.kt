package com.cobalto.core.common.util

import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

fun getCurrentDateStr(): String {
    val currentMoment = Clock.System.now()
    val localDateTime = currentMoment.toLocalDateTime(TimeZone.currentSystemDefault())
    val day = localDateTime.day.toString().padStart(2, '0')
    val month = localDateTime.month.number.toString().padStart(2, '0')
    val year = localDateTime.year
    return "$day/$month/$year"
}

fun getCurrentIsoDate(): String {
    return Clock.System.now().toString()
}

fun formatDateToDisplay(dateStr: String?): String {
    if (dateStr == null) return "---"
    
    // Attempt to parse dd-MM-yyyy or yyyy-MM-dd
    val parts = if (dateStr.contains("-")) {
        dateStr.split("-")
    } else if (dateStr.contains("/")) {
        dateStr.split("/")
    } else {
        return dateStr
    }

    if (parts.size != 3) return dateStr

    val day: String
    val monthNum: Int
    val year: String

    if (parts[0].length == 4) {
        // yyyy-MM-dd
        year = parts[0]
        monthNum = parts[1].toIntOrNull() ?: return dateStr
        day = parts[2].padStart(2, '0')
    } else {
        // dd-MM-yyyy
        day = parts[0].padStart(2, '0')
        monthNum = parts[1].toIntOrNull() ?: return dateStr
        year = parts[2]
    }

    val monthName = when (monthNum) {
        1 -> "Ene"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Abr"
        5 -> "May"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Ago"
        9 -> "Sep"
        10 -> "Oct"
        11 -> "Nov"
        12 -> "Dic"
        else -> monthNum.toString()
    }

    return "$day-$monthName-$year"
}

/**
 * Convierte una fecha en formato `dd-MM-yyyy`, `dd/MM/yyyy`, `yyyy-MM-dd` o ISO-8601
 * a una clave numérica comparable (`yyyyMMddHHmmss`) para ordenar por fecha más reciente.
 * Devuelve [Long.MIN_VALUE] si la fecha es nula, vacía o inválida.
 */
fun parseDateSortKey(dateStr: String?): Long {
    val trimmed = dateStr?.trim().orEmpty()
    if (trimmed.isEmpty()) return Long.MIN_VALUE

    val splitIndex = trimmed.indexOfFirst { it == 'T' || it == ' ' }
    val datePart = if (splitIndex >= 0) trimmed.substring(0, splitIndex) else trimmed
    val timePart = if (splitIndex >= 0) trimmed.substring(splitIndex + 1) else ""

    val parts = when {
        datePart.contains("-") -> datePart.split("-")
        datePart.contains("/") -> datePart.split("/")
        else -> return Long.MIN_VALUE
    }
    if (parts.size != 3) return Long.MIN_VALUE

    val year: Int
    val month: Int
    val day: Int
    if (parts[0].length == 4) {
        year = parts[0].toIntOrNull() ?: return Long.MIN_VALUE
        month = parts[1].toIntOrNull() ?: return Long.MIN_VALUE
        day = parts[2].toIntOrNull() ?: return Long.MIN_VALUE
    } else if (parts[2].length == 4) {
        day = parts[0].toIntOrNull() ?: return Long.MIN_VALUE
        month = parts[1].toIntOrNull() ?: return Long.MIN_VALUE
        year = parts[2].toIntOrNull() ?: return Long.MIN_VALUE
    } else {
        return Long.MIN_VALUE
    }

    if ((month !in 1..12) || (day !in 1..31)) return Long.MIN_VALUE

    var hour = 0
    var minute = 0
    var second = 0
    if (timePart.isNotEmpty()) {
        val cleanTime = timePart
            .substringBefore('.')
            .substringBefore('Z')
            .substringBefore('+')
            .substringBefore('-')
        val timeParts = cleanTime.split(":")
        hour = timeParts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        minute = timeParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        second = timeParts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    }

    return ((((year * 100L + month) * 100L + day) * 100L + hour) * 100L + minute) * 100L + second
}
