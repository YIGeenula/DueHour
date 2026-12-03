package com.duehour.app

import com.duehour.app.data.model.InstallmentStatus
import com.duehour.app.data.model.PaymentFrequency
import com.duehour.app.util.CurrencyFormatter
import com.duehour.app.util.DateUtils
import com.duehour.app.util.ScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ScheduleCalculatorTest {

    @Test
    fun `three installments of 999 split evenly and mark first paid`() {
        val cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 2, 0, 0, 0) }
        val schedule = ScheduleCalculator.generateInstallments(
            totalPrice = 999.0,
            totalInstallments = 3,
            frequency = PaymentFrequency.MONTHLY,
            purchaseDateMillis = cal.timeInMillis
        )

        assertEquals(3, schedule.size)
        assertTrue(schedule[0].isPaid)
        assertEquals(333.0, schedule[0].amountPaid, 0.001)
        assertFalse(schedule[1].isPaid)
        assertEquals(333.0, schedule[1].amountDue, 0.001)
        assertFalse(schedule[2].isPaid)
        assertEquals(333.0, schedule[2].amountDue, 0.001)
        assertEquals(999.0, schedule.sumOf { it.amountDue }, 0.001)
    }

    @Test
    fun `uneven total price preserves exact cent total`() {
        val schedule = ScheduleCalculator.generateInstallments(
            totalPrice = 1000.0,
            totalInstallments = 3,
            frequency = PaymentFrequency.WEEKLY
        )

        assertEquals(3, schedule.size)
        assertEquals(1000.0, CurrencyFormatter.roundToTwoDecimals(schedule.sumOf { it.amountDue }), 0.001)
        assertEquals(333.33, schedule[0].amountDue, 0.001)
        assertEquals(333.33, schedule[1].amountDue, 0.001)
        assertEquals(333.34, schedule[2].amountDue, 0.001)
    }

    @Test
    fun `weekly installments advance by 7 days`() {
        val today = DateUtils.todayStartMillis()
        val schedule = ScheduleCalculator.generateInstallments(
            totalPrice = 600.0,
            totalInstallments = 3,
            frequency = PaymentFrequency.WEEKLY,
            purchaseDateMillis = today
        )

        assertEquals(0, DateUtils.daysFromToday(schedule[0].dueDateMillis, today))
        assertEquals(7, DateUtils.daysFromToday(schedule[1].dueDateMillis, today))
        assertEquals(14, DateUtils.daysFromToday(schedule[2].dueDateMillis, today))
        assertEquals(InstallmentStatus.PAID, schedule[0].status(today))
        assertEquals(InstallmentStatus.UPCOMING, schedule[1].status(today))
    }
}
