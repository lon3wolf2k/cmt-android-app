package com.cmt.app.domain

/**
 * Flash patterns for the flashlight. Each step is (light on?, duration in ms);
 * the list repeats. One flash every 10 s is far under the 3 flashes a second
 * that WCAG gives as the limit for photosensitive users.
 */
object TorchPattern {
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
