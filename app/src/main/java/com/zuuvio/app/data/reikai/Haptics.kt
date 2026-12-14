package com.zuuvio.app.data.reikai

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.roundToInt

enum class Haptic { TICK, CLICK, HEAVY }

object ZuuvioHaptics {
    var enabled: Boolean = true

    fun perform(view: View, kind: Haptic = Haptic.TICK, force: Boolean = false) {
        if (!enabled || ZuuvioLayout.isTv) return
        runCatching { performUnsafe(view, kind, force) }
    }

    private fun performUnsafe(view: View, kind: Haptic, force: Boolean) {
        val context = view.context
        if (!force && !systemEnabled(context)) return

        val vibrator = vibratorOf(context)
        if (vibrator == null || !vibrator.hasVibrator()) {
            view.performHapticFeedback(
                if (kind == Haptic.TICK) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
            )
            return
        }
        val f = 0.55f
        val effect: VibrationEffect? = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && primitivesSupported(vibrator, kind) -> {
                val primitive = when (kind) {
                    Haptic.TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
                    Haptic.CLICK -> VibrationEffect.Composition.PRIMITIVE_CLICK
                    Haptic.HEAVY -> VibrationEffect.Composition.PRIMITIVE_THUD
                }
                VibrationEffect.startComposition().addPrimitive(primitive, (0.14f + 0.86f * f)).compose()
            }
            vibrator.hasAmplitudeControl() -> {
                val amplitude = (8 + 247 * f).roundToInt().coerceIn(1, 255)
                val base = when (kind) {
                    Haptic.TICK -> 12L
                    Haptic.CLICK -> 22L
                    Haptic.HEAVY -> 34L
                }
                VibrationEffect.createOneShot((base * (0.6f + 0.9f * f)).roundToInt().toLong().coerceAtLeast(5L), amplitude)
            }
            else -> VibrationEffect.createOneShot(if (kind == Haptic.TICK) 12L else 24L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        val ok = if (effect != null) {
            runCatching { vibrator.vibrate(effect) }.isSuccess
        } else false
        if (!ok) {
            view.performHapticFeedback(
                if (kind == Haptic.TICK) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
            )
        }
    }

    private fun primitivesSupported(vibrator: Vibrator, kind: Haptic): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val primitive = when (kind) {
            Haptic.TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
            Haptic.CLICK -> VibrationEffect.Composition.PRIMITIVE_CLICK
            Haptic.HEAVY -> VibrationEffect.Composition.PRIMITIVE_THUD
        }
        return runCatching { vibrator.areAllPrimitivesSupported(primitive) }.getOrDefault(false)
    }

    private fun systemEnabled(context: Context): Boolean =
        runCatching { Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0 }.getOrDefault(true)

    @Suppress("DEPRECATION")
    private fun vibratorOf(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
}
