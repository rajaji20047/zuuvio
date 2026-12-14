package com.zuuvio.app.data.reikai

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zuuvio.app.model.LayoutMode

enum class TvSignal(val label: String) {
    UI_MODE("TV mode"),
    LEANBACK("Android TV"),
    TELEVISION_FEATURE("TV hardware"),
    LEANBACK_LAUNCHER("TV home screen"),
    NO_TOUCHSCREEN("No touchscreen")
}

object ZuuvioLayout {
    private const val PREFS = "zuuvio_layout_v1"

    var mode by mutableStateOf(LayoutMode.AUTO)
        private set
    var detected by mutableStateOf<TvSignal?>(null)
        private set

    val isTv: Boolean
        get() = when (mode) {
            LayoutMode.AUTO -> detected != null
            LayoutMode.TV -> true
            LayoutMode.MOBILE -> false
        }

    fun init(context: Context, launch: Intent?, savedMode: LayoutMode = LayoutMode.AUTO) {
        val app = context.applicationContext
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (launch?.categories?.contains(Intent.CATEGORY_LEANBACK_LAUNCHER) == true) {
            p.edit().putBoolean("leanback_seen", true).apply()
        }
        mode = savedMode
        detected = detectTv(app, p.getBoolean("leanback_seen", false))
    }

    @JvmName("applyMode")
    fun setMode(newMode: LayoutMode) {
        mode = newMode
    }

    private fun detectTv(context: Context, leanbackSeen: Boolean): TvSignal? {
        val uiMode = (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.currentModeType
        if (uiMode == Configuration.UI_MODE_TYPE_TELEVISION) return TvSignal.UI_MODE
        val pm = context.packageManager
        if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) return TvSignal.LEANBACK
        @Suppress("DEPRECATION")
        if (pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)) return TvSignal.TELEVISION_FEATURE
        if (leanbackSeen) return TvSignal.LEANBACK_LAUNCHER
        val hasTouch = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
        val screenLayout = context.resources.configuration.screenLayout and Configuration.SCREENLAYOUT_SIZE_MASK
        if (!hasTouch && screenLayout >= Configuration.SCREENLAYOUT_SIZE_LARGE) return TvSignal.NO_TOUCHSCREEN
        return null
    }

    fun isRemoteNavKey(keyCode: Int): Boolean = keyCode in setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER
    )
}
