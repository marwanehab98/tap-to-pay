package com.wallet.shortcut

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class SplashScreenExitTest {

    private val start = Instant.parse("2026-01-01T00:00:00Z")
    private val duration = Duration.ofMillis(620)

    @Test
    fun waitsForTheRestOfTheAnimation() {
        assertEquals(420L, remainingSplashMillis(start, duration, start.plusMillis(200)))
    }

    @Test
    fun doesNotWaitOnceTheAnimationIsOver() {
        assertEquals(0L, remainingSplashMillis(start, duration, start.plusMillis(2_000)))
    }

    @Test
    fun doesNotWaitWithoutAnAnimatedIcon() {
        assertEquals(0L, remainingSplashMillis(null, null, start))
    }

    @Test
    fun neverHoldsTheAppLongerThanTheCap() {
        assertEquals(700L, remainingSplashMillis(start, Duration.ofSeconds(30), start))
    }
}
