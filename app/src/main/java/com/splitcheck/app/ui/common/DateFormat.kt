package com.splitcheck.app.ui.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatDateTime(millis: Long, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", locale).format(Date(millis))

fun formatDay(millis: Long, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("d MMMM", locale).format(Date(millis))

fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun daysAgo(dayStart: Long, now: Long = System.currentTimeMillis()): Int =
    Math.round((startOfDay(now) - dayStart) / (24.0 * 60 * 60 * 1000)).toInt()
