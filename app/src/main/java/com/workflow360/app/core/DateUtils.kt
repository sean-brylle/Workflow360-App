package com.workflow360.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Date helpers. All dates in the app are stored as epoch milliseconds (Long).
 * A task's dueDate is always the END of the chosen day (23:59:59), so a task due
 * "today" is not overdue until tomorrow.
 */
object DateUtils {
    const val HOUR_MS = 60L * 60L * 1000L
    const val DAY_MS = 24L * HOUR_MS

    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault())
    private val dayLabelFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())

    fun toLocalDate(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

    fun startOfDay(epochMs: Long): Long =
        toLocalDate(epochMs).atStartOfDay(zone).toInstant().toEpochMilli()

    /** 23:59:59 of the day containing [epochMs]. Use this when saving a due date. */
    fun endOfDay(epochMs: Long): Long =
        toLocalDate(epochMs).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1000L

    fun formatDate(epochMs: Long): String =
        dateFormatter.format(Instant.ofEpochMilli(epochMs).atZone(zone))

    fun formatDateTime(epochMs: Long): String =
        dateTimeFormatter.format(Instant.ofEpochMilli(epochMs).atZone(zone))

    /** Short weekday name such as "Mon", used as a chart label. */
    fun dayLabel(epochMs: Long): String =
        dayLabelFormatter.format(Instant.ofEpochMilli(epochMs).atZone(zone))

    /** Whole calendar days from [fromMs] to [toMs] (negative if toMs is earlier). */
    fun calendarDaysBetween(fromMs: Long, toMs: Long): Long =
        ChronoUnit.DAYS.between(toLocalDate(fromMs), toLocalDate(toMs))

    /** Human text such as "Overdue by 2 days", "Due today", "Due in 3 days". */
    fun formatRelativeDue(dueMs: Long, nowMs: Long): String {
        if (nowMs > dueMs) {
            val days = calendarDaysBetween(dueMs, nowMs)
            return when {
                days <= 0L -> "Overdue today"
                days == 1L -> "Overdue by 1 day"
                else -> "Overdue by $days days"
            }
        }
        return when (val days = calendarDaysBetween(nowMs, dueMs)) {
            0L -> "Due today"
            1L -> "Due tomorrow"
            else -> "Due in $days days"
        }
    }

    /**
     * Material's DatePicker reports the chosen day as midnight UTC. This converts that value
     * into our storage format: the end of the same calendar day in the device time zone.
     */
    fun endOfDayFromPickerMillis(pickerUtcMillis: Long): Long {
        val date = Instant.ofEpochMilli(pickerUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1000L
    }

    /** Inverse of [endOfDayFromPickerMillis]: the value to pre-select in the DatePicker. */
    fun toPickerMillis(epochMs: Long): Long =
        toLocalDate(epochMs).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}
