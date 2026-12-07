package com.example.ui.util

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Tactile haptic feedback helper using Android's system-respecting View.performHapticFeedback.
 * Automatically honors the device's haptic settings and requires no extra permissions.
 * Leaves existing SoundEffects chime/audio untouched.
 */
object ForgeHaptics {

    fun tick(view: View) {
        safePerform(
            view = view,
            constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            },
            fallback = HapticFeedbackConstants.CLOCK_TICK
        )
    }

    fun tap(view: View) {
        safePerform(
            view = view,
            constant = HapticFeedbackConstants.VIRTUAL_KEY,
            fallback = HapticFeedbackConstants.KEYBOARD_TAP
        )
    }

    fun confirm(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        safePerform(view, constant, HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun reject(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        safePerform(view, constant, HapticFeedbackConstants.LONG_PRESS)
    }

    private fun safePerform(view: View, constant: Int, fallback: Int) {
        try {
            if (!view.performHapticFeedback(constant)) {
                view.performHapticFeedback(fallback)
            }
        } catch (_: Exception) {
            // Safe no-op on devices or robolectric environments without haptic drivers
        }
    }
}
