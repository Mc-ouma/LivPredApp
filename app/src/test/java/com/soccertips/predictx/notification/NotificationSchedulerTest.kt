package com.soccertips.predictx.notification

import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationSchedulerTest {

    @Test
    fun `reminder time is scheduled exactly 15 minutes before kickoff`() {
        val kickoff = NotificationScheduler.calculateKickoffTimeMillis(
            mDate = "2026-12-26",
            mTime = "18:30",
            zoneId = ZoneOffset.UTC
        )
        val reminder = NotificationScheduler.calculateReminderTimeMillis(
            mDate = "2026-12-26",
            mTime = "18:30",
            zoneId = ZoneOffset.UTC
        )
        assertTrue(kickoff > 0L)
        assertEquals(TimeUnit.MINUTES.toMillis(15), kickoff - reminder)
    }

    @Test
    fun `invalid or blank match date returns zero`() {
        assertEquals(0L, NotificationScheduler.calculateKickoffTimeMillis(null, "18:30", ZoneOffset.UTC))
        assertEquals(0L, NotificationScheduler.calculateKickoffTimeMillis("invalid", "18:30", ZoneOffset.UTC))
        assertEquals(0L, NotificationScheduler.calculateReminderTimeMillis("2026-12-26", "", ZoneOffset.UTC))
    }

    @Test
    fun `live update initial delay waits until kickoff for future matches and starts immediately for live matches`() {
        val kickoff = NotificationScheduler.calculateKickoffTimeMillis("2026-12-26", "20:00", ZoneOffset.UTC)
        val twoHoursBefore = kickoff - TimeUnit.HOURS.toMillis(2)
        val thirtyMinsAfter = kickoff + TimeUnit.MINUTES.toMillis(30)

        assertEquals(
            TimeUnit.HOURS.toMillis(2),
            NotificationScheduler.calculateUpdateInitialDelayMillis("2026-12-26", "20:00", twoHoursBefore, ZoneOffset.UTC)
        )
        assertEquals(
            0L,
            NotificationScheduler.calculateUpdateInitialDelayMillis("2026-12-26", "20:00", thirtyMinsAfter, ZoneOffset.UTC)
        )
    }

    @Test
    fun `terminal status detection correctly distinguishes finished and active fixtures`() {
        assertTrue(NotificationScheduler.isTerminalStatus("FT"))
        assertTrue(NotificationScheduler.isTerminalStatus("AET"))
        assertTrue(NotificationScheduler.isTerminalStatus("Match Finished"))
        assertTrue(NotificationScheduler.isTerminalStatus("CANC"))
        assertFalse(NotificationScheduler.isTerminalStatus("NS"))
        assertFalse(NotificationScheduler.isTerminalStatus("1H"))
        assertFalse(NotificationScheduler.isTerminalStatus(null))
    }
}
