package com.izhandroid.lenssearch.ui

import android.view.animation.PathInterpolator

/** Material 3 motion tokens used across the app. */
object Motion {
    val EMPHASIZED_DECELERATE = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)
    val EMPHASIZED_ACCELERATE = PathInterpolator(0.3f, 0f, 0.8f, 0.15f)
    val STANDARD = PathInterpolator(0.2f, 0f, 0f, 1f)

    const val DURATION_SHORT = 150L
    const val DURATION_MEDIUM = 300L
    const val DURATION_LONG = 450L
}
