package com.example.data

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DiagnosticLevel { INFO, WARN, ERROR }

data class DiagnosticEntry(
    val timestampMs: Long,
    val level: DiagnosticLevel,
    val source: String,
    val message: String
)

/**
 * Lightweight, privacy-safe on-device reliability log.
 * Stores up to [MAX_ENTRIES] non-PII error/event records strictly in memory
 * so friends can optionally attach diagnostics when reporting a bug.
 */
object KithDiagnostics {
    private const val MAX_ENTRIES = 50
    private val entries = ArrayDeque<DiagnosticEntry>(MAX_ENTRIES)
    private var errorCount: Int = 0
    private var uncaughtHookInstalled: Boolean = false

    @Synchronized
    fun recordEvent(source: String, message: String, nowMs: Long = System.currentTimeMillis()) {
        append(DiagnosticEntry(nowMs, DiagnosticLevel.INFO, sanitize(source), sanitize(message)))
    }

    @Synchronized
    fun recordWarning(source: String, message: String, nowMs: Long = System.currentTimeMillis()) {
        append(DiagnosticEntry(nowMs, DiagnosticLevel.WARN, sanitize(source), sanitize(message)))
    }

    @Synchronized
    fun recordError(
        source: String,
        message: String,
        throwable: Throwable? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        errorCount++
        val detail = if (throwable != null) {
            val type = throwable.javaClass.simpleName
            val rawMsg = throwable.message?.take(120).orEmpty()
            if (rawMsg.isNotBlank()) "$message ($type: $rawMsg)" else "$message ($type)"
        } else {
            message
        }
        append(DiagnosticEntry(nowMs, DiagnosticLevel.ERROR, sanitize(source), sanitize(detail)))
    }

    @Synchronized
    fun snapshot(): List<DiagnosticEntry> = entries.toList().asReversed()

    @Synchronized
    fun totalErrorCount(): Int = errorCount

    @Synchronized
    fun clear() {
        entries.clear()
        errorCount = 0
    }

    @Synchronized
    fun installUncaughtHook() {
        if (uncaughtHookInstalled) return
        uncaughtHookInstalled = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordError("Crash:${thread.name}", "Uncaught exception", throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun buildReport(
        appVersion: String = BuildConfig.VERSION_NAME,
        sdkInt: Int = Build.VERSION.SDK_INT,
        deviceLabel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
        pushEnabled: Boolean? = null
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val snap = snapshot()
        return buildString {
            appendLine("Kith Diagnostics Report")
            appendLine("App version: $appVersion")
            appendLine("Android API: $sdkInt")
            appendLine("Device: $deviceLabel")
            if (pushEnabled != null) {
                appendLine("Push alerts enabled: ${if (pushEnabled) "yes" else "no"}")
            }
            appendLine("Recorded errors (this session): ${totalErrorCount()}")
            appendLine("Recent entries: ${snap.size}")
            if (snap.isNotEmpty()) {
                appendLine("---")
                snap.take(20).forEach { entry ->
                    appendLine("[${fmt.format(Date(entry.timestampMs))}] ${entry.level} ${entry.source}: ${entry.message}")
                }
            }
        }.trim()
    }

    fun buildReport(context: Context, pushEnabled: Boolean? = null): String {
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?: BuildConfig.VERSION_NAME
        }.getOrDefault(BuildConfig.VERSION_NAME)
        return buildReport(
            appVersion = version,
            sdkInt = Build.VERSION.SDK_INT,
            deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}",
            pushEnabled = pushEnabled
        )
    }

    private fun append(entry: DiagnosticEntry) {
        if (entries.size >= MAX_ENTRIES) {
            entries.removeFirst()
        }
        entries.addLast(entry)
    }

    private fun sanitize(raw: String): String =
        raw.replace('\n', ' ')
            .replace('\r', ' ')
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[redacted-email]")
            .trim()
            .take(180)
}
