package ru.nto.guestmanagement.mobile.data

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val apiFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val dateTimeFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT)

fun LocalDateTime.toApi(): String = format(apiFormat)

fun parseApi(value: String): LocalDateTime = LocalDateTime.parse(value)

fun formatDate(apiValue: String): String = parseApi(apiValue).format(dateFormat)

fun formatInterval(fromApi: String, toApi: String): String =
    parseApi(fromApi).format(timeFormat) + "–" + parseApi(toApi).format(timeFormat)

fun formatDateTime(apiValue: String): String = parseApi(apiValue).format(dateTimeFormat)
