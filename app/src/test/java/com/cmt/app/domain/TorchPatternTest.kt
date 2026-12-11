package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TorchPatternTest {
    @Test
    fun sosIsThreeShortThreeLongThreeShort() {
        val flashes = TorchPattern.SOS.filter { it.first }.map { it.second / TorchPattern.UNIT_MS }
        assertEquals(listOf(1L, 1L, 1L, 3L, 3L, 3L, 1L, 1L, 1L), flashes)
        // Alternates on/off, ends dark with a word gap.
        TorchPattern.SOS.zipWithNext().forEach { (a, b) -> assertTrue(a.first != b.first) }
        assertEquals(false to 7 * TorchPattern.UNIT_MS, TorchPattern.SOS.last())
    }

    @Test
    fun mountainIsSixPerMinuteThenAMinuteOff() {
        val p = TorchPattern.MOUNTAIN
        assertEquals(6, p.count { it.first })
        assertEquals(120_000L, p.sumOf { it.second })
        assertEquals(60_000L, p.take(12).dropLast(1).sumOf { it.second } + 9_000L)
    }

    @Test
    fun neverFasterThanThreeFlashesASecond() {
        listOf(TorchPattern.SOS, TorchPattern.MOUNTAIN).forEach { p ->
            (p + p).zipWithNext().filter { it.first.first }.forEach { (on, off) ->
                assertTrue(on.second + off.second >= 334)
            }
        }
    }
}
