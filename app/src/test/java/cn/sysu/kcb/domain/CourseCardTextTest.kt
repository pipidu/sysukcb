package cn.sysu.kcb.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseCardTextTest {
    @Test
    fun wrappedPlaceCountsExplicitAndSoftBreaks() {
        assertEquals(1, CourseCardText.wrappedLineCount("黄埔 博信楼 207", charsPerLine = 12))
        assertEquals(2, CourseCardText.wrappedLineCount("黄埔 博信楼 207", charsPerLine = 6))
        assertEquals(2, CourseCardText.wrappedLineCount("东堂\nA101", charsPerLine = 8))
        assertEquals(0, CourseCardText.wrappedLineCount("  ", charsPerLine = 4))
    }

    @Test
    fun longNameYieldsLinesToTeacherAndFullPlace() {
        val nameLinePx = 12
        val metaLinePx = 10
        val twoPeriodCardPx = 58 * 2 - 2 - 4
        val placeLines = CourseCardText.wrappedLineCount("黄埔 博信楼 207", charsPerLine = 6)
        val reservedPx = (1 + placeLines) * metaLinePx
        val nameMax = CourseCardText.nameMaxLines(
            cardHeightPx = twoPeriodCardPx,
            nameLinePx = nameLinePx,
            reservedPx = reservedPx,
        )
        assertTrue(placeLines >= 2)
        assertTrue(nameMax >= 1)
        assertTrue(nameMax * nameLinePx + reservedPx <= twoPeriodCardPx + nameLinePx)
        assertTrue(nameMax < 8)
    }

    @Test
    fun tightCardStillKeepsOneNameLine() {
        assertEquals(
            1,
            CourseCardText.nameMaxLines(cardHeightPx = 40, nameLinePx = 12, reservedPx = 40),
        )
    }
}
