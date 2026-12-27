package com.example.deepfocus

import com.example.deepfocus.ui.progress.calculateStreak
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 12, 24)


    @Test
    fun noSessions_streakIsZero() {
        assertEquals(0, calculateStreak(emptySet(), today))
    }

@Test(timeout = 2000)
fun threeDaysInARow_streakIsThree() {
    val dates = setOf(today, today.minusDays(1), today.minusDays(2))
    assertEquals(3, calculateStreak(dates, today))
}

// Your part: only today is in the set, so the streak should be 1
@Test(timeout = 2000)
fun onlyToday_streakIsOne() {
    val dates = setOf(today);
    assertEquals(1, calculateStreak(dates, today))
}

// Yesterday is missing, so the streak stops after today
@Test(timeout = 2000)
fun gapYesterday_streakIsOne() {
    val dates = setOf(today, today.minusDays(2))
    assertEquals(1, calculateStreak(dates, today))
}

@Test(timeout = 2000)
fun fiveDaysInARow_streakIsFive() {
    val dates = (0L..4L).map { today.minusDays(it) }.toSet()
    assertEquals(5, calculateStreak(dates, today))
}
}
