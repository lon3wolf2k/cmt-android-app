package com.cmt.app.domain

/**
 * Flash patterns for the flashlight. Each step is (light on?, duration in ms);
 * the list repeats. The fastest flash is 300 ms on / 300 ms off, under the
 * 3 flashes a second that WCAG gives as the limit for photosensitive users.
 */
object TorchPattern {
    /** Morse unit. Dot = 1, dash = 3, gap in a letter = 1, between letters = 3, between words = 7. */
    const val UNIT_MS = 300L

    /** ··· ——— ··· then a word gap. */
    val SOS: List<Pair<Boolean, Long>> = buildList {
        fun letter(marks: List<Int>) = marks.forEachIndexed { i, units ->
            add(true to units * UNIT_MS)
            if (i < marks.lastIndex) add(false to UNIT_MS)
        }
        letter(listOf(1, 1, 1)); add(false to 3 * UNIT_MS)
        letter(listOf(3, 3, 3)); add(false to 3 * UNIT_MS)
        letter(listOf(1, 1, 1)); add(false to 7 * UNIT_MS)
    }

    /**
     * International Mountain Distress Signal: six signals spread over one
     * minute (one every 10 s), then one minute without signals, repeated.
     */
    val MOUNTAIN: List<Pair<Boolean, Long>> = buildList {
        repeat(6) { i ->
            add(true to 1_000L)
            add(false to if (i < 5) 9_000L else 9_000L + 60_000L)
        }
    }
}
