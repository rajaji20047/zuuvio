package com.zuuvio.app.data.reikai

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import java.lang.ref.WeakReference

/**
 * Isolates uncaught plugin/network/UI exceptions so third-party addons cannot kill the app cleanly.
 */
object CrashGuard {
    private const val TAG = "ZuuvioCrashGuard"
    private const val WINDOW_MS = 20_000L
    private const val MAX_IN_WINDOW = 3

    @Volatile private var installed = false
    @Volatile private var dying = false
    private var appCtx: Context? = null
    private val recent = ArrayDeque<Long>()
    private val logBuffer = ArrayDeque<String>()

    @Synchronized
    fun log(category: String, message: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        if (logBuffer.size >= 250) logBuffer.removeFirst()
        logBuffer.addLast("[$time] [$category] $message")
    }

    @Synchronized
    fun getLogs(): List<String> = logBuffer.toList().asReversed()

    @Synchronized
    fun clearLogs() {
        logBuffer.clear()
        clearLastError()
    }

    @Volatile var activity: WeakReference<Activity>? = null

    val handler = CoroutineExceptionHandler { _, e ->
        if (e !is CancellationException) record(e, "coroutine")
    }

    val lastError: String?
        get() = appCtx?.getSharedPreferences("zuuvio_crash_guard", Context.MODE_PRIVATE)?.getString("last", null)

    fun clearLastError() {
        appCtx?.getSharedPreferences("zuuvio_crash_guard", Context.MODE_PRIVATE)?.edit()?.clear()?.apply()
    }

    fun install(context: Context) {
        if (installed) return
        installed = true
        appCtx = context.applicationContext
        val original = Thread.getDefaultUncaughtExceptionHandler()
        val main = Looper.getMainLooper().thread

        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            when {
                dying || isFatal(e) -> {
                    save(e)
                    original?.uncaughtException(t, e)
                }
                t === main -> {
                    record(e, "main coroutine")
                    if (tooMany()) {
                        dying = true
                        original?.uncaughtException(t, e)
                    } else {
                        Handler(Looper.getMainLooper()).post { recover() }
                    }
                }
                else -> record(e, "thread ${t.name}")
            }
        }

        Handler(Looper.getMainLooper()).postAtFrontOfQueue {
            while (true) {
                try {
                    Looper.loop()
                    return@postAtFrontOfQueue
                } catch (e: Throwable) {
                    if (isFatal(e) || duringLifecycle(e) || tooMany()) {
                        dying = true
                        save(e)
                        throw e
                    }
                    record(e, "main")
                    recover()
                }
            }
        }
    }

    private fun record(e: Throwable, where: String) {
        Log.e(TAG, "Recovered from an error ($where)", e)
        log("ERROR/$where", "${e::class.java.simpleName}: ${e.message ?: "Unknown"}")
        save(e)
    }

    private fun save(e: Throwable) {
        runCatching {
            appCtx?.getSharedPreferences("zuuvio_crash_guard", Context.MODE_PRIVATE)?.edit()
                ?.putString("last", Log.getStackTraceString(e).take(6_000))
                ?.putLong("at", System.currentTimeMillis())
                ?.apply()
        }
    }

    @Synchronized
    private fun tooMany(): Boolean {
        val now = SystemClock.elapsedRealtime()
        while (recent.isNotEmpty() && now - recent.first() > WINDOW_MS) recent.removeFirst()
        recent.addLast(now)
        return recent.size > MAX_IN_WINDOW
    }

    private fun recover() {
        val a = activity?.get() ?: return
        if (a.isFinishing || a.isDestroyed) return
        runCatching { Toast.makeText(a, "Something went wrong — reloaded screen", Toast.LENGTH_SHORT).show() }
        runCatching { a.recreate() }
    }

    private fun isFatal(e: Throwable): Boolean = e is OutOfMemoryError || e is InternalError

    private fun duringLifecycle(e: Throwable): Boolean = generateSequence(e) { it.cause }.take(6).any { t ->
        t.stackTrace.take(40).any {
            it.className == "android.app.ActivityThread" && (it.methodName.startsWith("handleLaunchActivity") ||
                it.methodName.startsWith("performLaunchActivity") ||
                it.methodName.startsWith("handleBindApplication") ||
                it.methodName.startsWith("handleRelaunchActivity"))
        }
    }
}
