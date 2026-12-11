package com.cmt.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TorchPatternTest {
    @Test
    fun mountainIsSixPerMinuteThenAMinuteOff() {
        val p = TorchPattern.MOUNTAIN
        assertEquals(6, p.count { it.first })
        assertEquals(120_000L, p.sumOf { it.second })
        assertEquals(60_000L, p.take(12).dropLast(1).sumOf { it.second } + 9_000L)
    }

    @Test
    fun neverFasterThanThreeFlashesASecond() {
        listOf(TorchPattern.MOUNTAIN).forEach { p ->
            (p + p).zipWithNext().filter { it.first.first }.forEach { (on, off) ->
                assertTrue(on.second + off.second >= 334)
            }
        }
    }
}
