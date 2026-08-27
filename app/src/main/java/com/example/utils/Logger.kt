package com.example.utils

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogLevel {
    DEBUG, INFO, WARN, ERROR, ACTION
}

data class LogEvent(
    val id: Long = System.currentTimeMillis(),
    val timestamp: String = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date()),
    val level: LogLevel = LogLevel.INFO,
    val tag: String = "Skipper",
    val message: String
)

object SkipperLogger {
    private const val TAG = "Skipper"
    private const val MAX_LOGS = 300

    private val _logs = MutableStateFlow<List<LogEvent>>(
        listOf(
            LogEvent(message = "Skipper logging subsystem initialized", level = LogLevel.INFO)
        )
    )
    val logs: StateFlow<List<LogEvent>> = _logs.asStateFlow()

    fun d(tag: String = TAG, message: String) {
        Log.d(tag, message)
        append(LogLevel.DEBUG, tag, message)
    }

    fun i(tag: String = TAG, message: String) {
        Log.i(tag, message)
        append(LogLevel.INFO, tag, message)
    }

    fun a(tag: String = TAG, message: String) {
        Log.i(tag, ">>> ACTION: $message")
        append(LogLevel.ACTION, tag, message)
    }

    fun w(tag: String = TAG, message: String) {
        Log.w(tag, message)
        append(LogLevel.WARN, tag, message)
    }

    fun e(tag: String = TAG, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        val msg = if (throwable != null) "$message - ${throwable.message}" else message
        append(LogLevel.ERROR, tag, msg)
    }

    private fun append(level: LogLevel, tag: String, message: String) {
        val event = LogEvent(level = level, tag = tag, message = message)
        _logs.update { current ->
            val updated = current + event
            if (updated.size > MAX_LOGS) updated.takeLast(MAX_LOGS) else updated
        }
    }

    fun clear() {
        _logs.value = listOf(
            LogEvent(message = "Logs cleared", level = LogLevel.INFO)
        )
    }
}
