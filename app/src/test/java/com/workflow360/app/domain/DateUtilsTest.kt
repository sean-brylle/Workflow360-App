package com.workflow360.app.domain

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.core.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DateUtilsTest {

    @Before fun setUp() = TestData.useUtc()

    @Test fun endOfDayIsOneSecondBeforeMidnight() {
        val end = DateUtils.endOfDay(NOW)
        assertEquals(DateUtils.startOfDay(NOW) + DAY - 1000L, end)
    }

    @Test fun relativeDueText() {
        assertEquals("Due today", DateUtils.formatRelativeDue(DateUtils.endOfDay(NOW), NOW))
        assertEquals("Due tomorrow", DateUtils.formatRelativeDue(DateUtils.endOfDay(NOW + DAY), NOW))
        assertEquals("Due in 3 days", DateUtils.formatRelativeDue(DateUtils.endOfDay(NOW + 3 * DAY), NOW))
        assertEquals("Overdue by 1 day", DateUtils.formatRelativeDue(DateUtils.endOfDay(NOW - DAY), NOW))
        assertTrue(DateUtils.formatRelativeDue(DateUtils.endOfDay(NOW - 4 * DAY), NOW).startsWith("Overdue by 4"))
    }

    @Test fun datePickerRoundTrip() {
        val due = DateUtils.endOfDay(NOW + 2 * DAY)
        val pickerValue = DateUtils.toPickerMillis(due)
        assertEquals(due, DateUtils.endOfDayFromPickerMillis(pickerValue))
    }
}
