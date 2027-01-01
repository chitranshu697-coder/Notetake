package com.morph.app

import com.morph.app.data.local.CalendarEventEntity
import com.morph.app.data.local.NoteEntity
import com.morph.app.data.local.ReminderEntity
import com.morph.app.data.remote.MorphCrypto
import com.morph.app.service.PomodoroMode
import com.morph.app.service.PomodoroTimerState
import com.morph.app.service.RemoteAnnouncementClient
import com.morph.app.ui.audio.LiquidSoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

class MorphUnitTest {

    @Test
    fun liquidSoundPlayer_generatesSoftClickFreeDropletPcm() {
        val pcm = LiquidSoundPlayer.generateDropletPcm()
        val expectedSamples = (LiquidSoundPlayer.SAMPLE_RATE_HZ * (LiquidSoundPlayer.TOTAL_DURATION_MS / 1000.0)).toInt()
        assertEquals(expectedSamples, pcm.size)

        // Start and end near zero to guarantee no harsh digital click or pop
        assertEquals(0, pcm.first().toInt())
        assertTrue(abs(pcm.last().toInt()) <= 2)

        // Peak amplitude stays soft and audible (~23% effective peak after envelope)
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected soft audible peak volume, got $peak", peak in 2000..(Short.MAX_VALUE * 0.30).toInt())
    }

    @Test
    fun morphCrypto_roundTripsPlainTextWithPrefix() {
        val userId = "user-1234-abcd"
        val secret = "My private journal note"
        val encrypted = MorphCrypto.encrypt(secret, userId)
        assertTrue(encrypted.startsWith("enc:v1:"))
        assertNotEquals(secret, encrypted)
        assertEquals(secret, MorphCrypto.decrypt(encrypted, userId))
    }

    @Test
    fun morphCrypto_usesUniqueIvEachTime() {
        val userId = "user-1234-abcd"
        val first = MorphCrypto.encrypt("same text", userId)
        val second = MorphCrypto.encrypt("same text", userId)
        assertNotEquals(first, second)
        assertEquals("same text", MorphCrypto.decrypt(first, userId))
        assertEquals("same text", MorphCrypto.decrypt(second, userId))
    }

    @Test
    fun morphCrypto_blocksOtherAccountKey() {
        val encrypted = MorphCrypto.encrypt("Private note", "account-a")
        assertNotEquals("Private note", MorphCrypto.decrypt(encrypted, "account-b"))
    }

    @Test
    fun morphCrypto_passesThroughLegacyPlainText() {
        assertEquals("old plain note", MorphCrypto.decrypt("old plain note", "account-a"))
    }

    @Test
    fun pomodoroTimer_formatsMinutesAndSeconds() {
        val state = PomodoroTimerState(totalSeconds = 1500, remainingSeconds = 125)
        assertEquals("02:05", state.formattedTime())
    }

    @Test
    fun pomodoroTimer_calculatesProgressCorrectly() {
        val half = PomodoroTimerState(totalSeconds = 1000, remainingSeconds = 500)
        assertEquals(0.5f, half.progress, 0.001f)

        val done = PomodoroTimerState(totalSeconds = 1000, remainingSeconds = 0)
        assertEquals(1.0f, done.progress, 0.001f)

        val zeroTotal = PomodoroTimerState(totalSeconds = 0, remainingSeconds = 0)
        assertEquals(0.0f, zeroTotal.progress, 0.001f)
    }

    @Test
    fun pomodoroTimer_returnsCustomDurationPerMode() {
        val state = PomodoroTimerState(
            focusMinutes = 50,
            shortBreakMinutes = 10,
            longBreakMinutes = 20
        )
        assertEquals(50, state.durationFor(PomodoroMode.FOCUS))
        assertEquals(10, state.durationFor(PomodoroMode.SHORT_BREAK))
        assertEquals(20, state.durationFor(PomodoroMode.LONG_BREAK))
    }

    @Test
    fun noteEntity_hasSafeDefaults() {
        val note = NoteEntity(title = "Ideas", content = "Liquid glass")
        assertEquals("General", note.folder)
        assertEquals("glass", note.tintKey)
        assertFalse(note.isPinned)
        assertFalse(note.isFavorite)
        assertFalse(note.isArchived)
    }

    @Test
    fun calendarEvent_roundTripsEpochDay() {
        val today = LocalDate.of(2026, 12, 29)
        val event = CalendarEventEntity(
            title = "Design review",
            dateEpochDay = today.toEpochDay(),
            startHour = 14,
            endHour = 15
        )
        assertEquals(today, LocalDate.ofEpochDay(event.dateEpochDay))
        assertTrue(event.endHour > event.startHour)
    }

    @Test
    fun reminderEntity_hasSafeDefaults() {
        val reminder = ReminderEntity(
            title = "Drink water",
            dueAtMillis = System.currentTimeMillis() + 60_000L
        )
        assertEquals("MEDIUM", reminder.priority)
        assertEquals("Personal", reminder.category)
        assertEquals("NONE", reminder.recurrence)
        assertFalse(reminder.isCompleted)
    }

    @Test
    fun remoteAnnouncement_comparesVersionsCorrectly() {
        assertTrue(RemoteAnnouncementClient.isNewerVersion("0.2.0", "0.1.0"))
        assertTrue(RemoteAnnouncementClient.isNewerVersion("v1.0.0", "0.9.9"))
        assertTrue(RemoteAnnouncementClient.isNewerVersion("0.1.10", "0.1.2"))
        assertFalse(RemoteAnnouncementClient.isNewerVersion("0.1.0", "0.1.0"))
        assertFalse(RemoteAnnouncementClient.isNewerVersion("0.0.9", "0.1.0"))
    }

    @Test
    fun remoteAnnouncement_filtersByCountryAndTimezone() {
        assertTrue(RemoteAnnouncementClient.matchesTarget(null, null, "IN", "Asia/Kolkata"))
        assertTrue(RemoteAnnouncementClient.matchesTarget("IN", "Asia/Kolkata", "in", "asia/kolkata"))
        assertTrue(RemoteAnnouncementClient.matchesTarget("IN", "Asia/Kolkata", "US", "Asia/Calcutta"))
        assertFalse(RemoteAnnouncementClient.matchesTarget("US", null, "IN", "Asia/Kolkata"))
        assertFalse(RemoteAnnouncementClient.matchesTarget(null, "America/New_York", "IN", "Asia/Kolkata"))
    }
}
