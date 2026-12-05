package com.kroos.aistudymentor.util

import android.app.Activity
import android.graphics.Color
import androidx.core.view.WindowCompat

object StatusBarUtils {
    /**
     * Configures the system status bar and navigation bar.
     * When [isLightBackground] is true (default for white screen backgrounds),
     * status bar icons (clock, battery, Wi-Fi, mobile signal) are rendered in DARK color.
     */
    fun setupStatusBar(activity: Activity, isLightBackground: Boolean = true) {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = isLightBackground
        controller.isAppearanceLightNavigationBars = isLightBackground
    }
}

