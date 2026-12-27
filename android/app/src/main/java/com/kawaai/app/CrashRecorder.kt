package com.kawaai.app

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Saves crash details to Downloads/kawaai_crash_report.txt so they can be shared
 * without a USB cable or adb.
 *
 * - Java crashes are written immediately by an uncaught-exception handler.
 * - Native crashes (for example inside TensorFlow Lite) are picked up on the next
 *   launch from Android's ApplicationExitInfo record (Android 11 and newer).
 */
object CrashRecorder {

    private const val FILE_NAME = "kawaai_crash_report.txt"
    private const val PREFS = "crash_recorder"
    private const val KEY_LAST_EXIT = "last_exit_timestamp"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
                save(appContext, header("Java crash", "Thread: ${thread.name}") + trace)
            }
            previous?.uncaughtException(thread, throwable)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { recordPreviousExit(appContext) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun recordPreviousExit(context: Context) {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seenUpTo = prefs.getLong(KEY_LAST_EXIT, 0L)
        val exit = manager.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            .filter { it.timestamp > seenUpTo }
            .firstOrNull {
                it.reason == ApplicationExitInfo.REASON_CRASH ||
                    it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE
            } ?: return

        prefs.edit().putLong(KEY_LAST_EXIT, exit.timestamp).apply()
        val trace = exit.traceInputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val text = header("Process exit (${reasonName(exit.reason)})", "Description: ${exit.description ?: "none"}") +
            "Exit status: ${exit.status}\n\n" + trace.take(200_000)
        save(context, text)
    }

    private fun reasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
        ApplicationExitInfo.REASON_CRASH -> "crash"
        else -> "reason $reason"
    }

    private fun header(kind: String, detail: String): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        return buildString {
            appendLine("KawaAI crash report")
            appendLine("Kind: $kind")
            appendLine("Time: $stamp")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine(detail)
            appendLine()
        }
    }

    private fun save(context: Context, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveToDownloads(context, text)
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            File(dir, FILE_NAME).writeText(text)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToDownloads(context: Context, text: String) {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        resolver.delete(collection, "${MediaStore.Downloads.DISPLAY_NAME}=?", arrayOf(FILE_NAME))
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, FILE_NAME)
            put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return
        resolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
}
