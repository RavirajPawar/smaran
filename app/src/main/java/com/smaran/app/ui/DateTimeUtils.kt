package com.smaran.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateTimeUtils {

    fun formatRelativeTime(epochMillis: Long): String {
        val now = System.currentTimeMillis()
        val diff = (now - epochMillis).coerceAtLeast(0)
        val minutes = diff / 60_000
        val hours = diff / 3_600_000
        val days = diff / 86_400_000

        return when {
            minutes < 1 -> "Just now"
            minutes == 1L -> "1 min ago"
            minutes < 60 -> "$minutes mins ago"
            hours == 1L -> "1 hour ago"
            hours < 24 -> "$hours hours ago"
            days == 1L -> "Yesterday"
            else -> {
                val date = Instant.ofEpochMilli(epochMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                val formatter = DateTimeFormatter.ofPattern("MMM d")
                date.format(formatter)
            }
        }
    }

    fun formatPlannedDateTime(epochMillis: Long): String {
        val plannedDateTime = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
        val plannedDate = plannedDateTime.toLocalDate()
        val today = LocalDate.now(ZoneId.systemDefault())
        val tomorrow = today.plusDays(1)

        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
        val formattedTime = plannedDateTime.format(timeFormatter)

        val datePrefix = when (plannedDate) {
            today -> "Today"
            tomorrow -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> {
                val dateFormatter = if (plannedDate.year == today.year) {
                    DateTimeFormatter.ofPattern("MMM d")
                } else {
                    DateTimeFormatter.ofPattern("MMM d, yyyy")
                }
                plannedDate.format(dateFormatter)
            }
        }
        return "$datePrefix, $formattedTime"
    }

    fun formatCompletedDate(epochMillis: Long): String {
        val completedDateTime = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
        val completedDate = completedDateTime.toLocalDate()
        val today = LocalDate.now(ZoneId.systemDefault())

        val dateString = when (completedDate) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> {
                val formatter = if (completedDate.year == today.year) {
                    DateTimeFormatter.ofPattern("MMM d")
                } else {
                    DateTimeFormatter.ofPattern("MMM d, yyyy")
                }
                completedDate.format(formatter)
            }
        }
        return "Done: $dateString"
    }

    fun combineDateAndTime(utcDateMillis: Long, hour: Int, minute: Int): Long {
        val localDate = Instant.ofEpochMilli(utcDateMillis)
            .atZone(ZoneId.of("UTC"))
            .toLocalDate()
        val localTime = LocalTime.of(hour, minute)
        val localDateTime = LocalDateTime.of(localDate, localTime)
        return localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun toUtcDateMillis(epochMillis: Long): Long {
        val localDate = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    }

    fun toLocalHourMinute(epochMillis: Long): Pair<Int, Int> {
        val localTime = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        return localTime.hour to localTime.minute
    }
}
