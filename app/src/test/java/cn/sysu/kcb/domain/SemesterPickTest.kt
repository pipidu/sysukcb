package cn.sysu.kcb.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SemesterPickTest {
    @Test
    fun viewerCurrentPrefersSavedSemesterThenLocalCurrentThenGuess() {
        assertEquals(
            "2026-1",
            SemesterPick.viewerCurrent("2026-1", "2026-2", LocalDate.of(2026, 12, 28)),
        )
        assertEquals(
            "2026-1",
            SemesterPick.viewerCurrent("", "2026-1", LocalDate.of(2026, 12, 28)),
        )
        assertEquals(
            "2026-1",
            SemesterPick.viewerCurrent("", null, LocalDate.of(2026, 12, 28)),
        )
        assertEquals("2026-2", SemesterRange.guessCurrent(LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun friendPageUsesViewerCurrentWhenPresent() {
        val options = listOf("2026-2", "2026-1", "2025-2")
        assertEquals(
            "2026-1",
            SemesterPick.pickAvailable(options, preferred = "2026-1", fallbackPreferred = "2026-2"),
        )
    }

    @Test
    fun friendPageFallsBackToPackCurrentThenNearestNotAfterPreferred() {
        val options = listOf("2026-2", "2025-2")
        assertEquals(
            "2026-2",
            SemesterPick.pickAvailable(options, preferred = "2026-1", fallbackPreferred = "2026-2"),
        )
        assertEquals(
            "2025-2",
            SemesterPick.pickAvailable(options, preferred = "2026-1", fallbackPreferred = null),
        )
    }

    @Test
    fun emptyOptionsStayEmpty() {
        assertEquals("", SemesterPick.pickAvailable(emptyList(), preferred = "2026-1"))
    }
}
