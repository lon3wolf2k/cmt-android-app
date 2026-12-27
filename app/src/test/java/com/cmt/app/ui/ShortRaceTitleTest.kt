package com.cmt.app.ui

import com.cmt.app.ui.components.shortRaceTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortRaceTitleTest {
    @Test
    fun `drops the event name in front of a stage`() {
        assertEquals("1ο στάδιο", shortRaceTitle("Corfu Odyssey", "Corfu Odyssey – 1ο στάδιο"))
    }

    @Test
    fun `keeps other names whole`() {
        assertEquals("Olive Tree", shortRaceTitle("Corfu Mountain Trail", "Olive Tree"))
        assertEquals("Trailblazer", shortRaceTitle("Trail", "Trailblazer"))
        assertEquals("Corfu Odyssey", shortRaceTitle("Corfu Odyssey", "Corfu Odyssey"))
    }
}
