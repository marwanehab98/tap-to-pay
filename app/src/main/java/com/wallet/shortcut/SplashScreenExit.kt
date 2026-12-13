package com.wallet.shortcut

import android.app.Activity
import android.view.View
import android.view.ViewPropertyAnimator
import android.window.SplashScreenView
import java.time.Duration
import java.time.Instant

private const val FADE_OUT_MILLIS = 180L

/** Longest the splash may outlive the app's first frame, whatever the system reports. */
private const val MAX_WAIT_MILLIS = 700L

/**
 * Lets the splash icon finish its animation, then fades the splash into the app. Without this the
 * system drops the splash as soon as the first frame is ready, often mid-animation.
 */
internal fun Activity.fadeOutSplashScreen() {
    splashScreen.setOnExitAnimationListener { splash ->
        val wait = splash.remainingIconAnimationMillis()
        // An animated icon is drawn on its own surface, which ignores its parent's alpha: fade it separately
        splash.iconView?.fadeOut(wait)
        splash.fadeOut(wait).withEndAction(splash::remove)
    }
}

private fun View.fadeOut(startDelay: Long): ViewPropertyAnimator =
    animate().alpha(0f).setStartDelay(startDelay).setDuration(FADE_OUT_MILLIS)

private fun SplashScreenView.remainingIconAnimationMillis(): Long =
    remainingSplashMillis(iconAnimationStart, iconAnimationDuration, Instant.now())

internal fun remainingSplashMillis(start: Instant?, duration: Duration?, now: Instant): Long {
    if (start == null || duration == null) return 0L
    return Duration.between(now, start + duration).toMillis().coerceIn(0L, MAX_WAIT_MILLIS)
}
