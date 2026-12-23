package com.example.healthhub.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val time = DateTimeFormatter.ofPattern("HH:mm")

fun format(t: Instant): String = dateTime.format(t.atZone(ZoneId.systemDefault()))

fun formatRange(start: Instant, end: Instant): String {
    val zone = ZoneId.systemDefault()
    val from = start.atZone(zone)
    val to = end.atZone(zone)
    return if (from.toLocalDate() == to.toLocalDate()) {
        "${dateTime.format(from)}–${time.format(to)}"
    } else {
        "${dateTime.format(from)} – ${dateTime.format(to)}"
    }
}

fun format(v: Double): String = if (v % 1 == 0.0) v.toLong().toString() else "%.1f".format(v)
