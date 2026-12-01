package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PeriodLog
import com.example.data.model.UserProfile
import com.example.data.model.computeCycleSummary
import com.example.data.model.currentEpochDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MoodyFit", appName)
    }

    @Test
    fun `computeCycleSummary calculates phase and days remaining`() {
        val today = currentEpochDay()
        val profile = UserProfile(averageCycleLength = 28L, averagePeriodLength = 5L)
        val logs = listOf(PeriodLog(startDateEpochDay = today - 2L))
        val summary = computeCycleSummary(logs, profile)
        assertTrue(summary.hasLogs)
        assertEquals(3, summary.currentCycleDay)
        assertEquals("Menstrual Phase", summary.phaseName)
        assertEquals(26, summary.daysUntilNextPeriod)
    }
}
