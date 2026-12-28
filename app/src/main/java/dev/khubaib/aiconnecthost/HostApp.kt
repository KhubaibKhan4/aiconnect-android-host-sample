package dev.khubaib.aiconnecthost

import android.app.Application
import android.os.Process
import android.util.Log
import java.io.File
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HostApp : Application() {
    lateinit var events: EventLog
        private set

    override fun onCreate() {
        super.onCreate()
        events = EventLog(File(filesDir, "events.log"))
        events.add("process start, pid ${Process.myPid()}")
    }
}

/** The host's side of a test. It is kept in a file, so the log still shows what came before a killed process. */
class EventLog(private val file: File) {
    private val _lines = MutableStateFlow(if (file.exists()) file.readLines().takeLast(MAX_LINES) else emptyList())
    val lines: StateFlow<List<String>> = _lines.asStateFlow()

    @Synchronized
    fun add(event: String) {
        val line = "${LocalTime.now().truncatedTo(ChronoUnit.MILLIS)} $event"
        Log.i("AiConnectHost", line)
        _lines.value = (_lines.value + line).takeLast(MAX_LINES)
        file.appendText("$line\n")
    }

    @Synchronized
    fun clear() {
        file.delete()
        _lines.value = emptyList()
    }

    private companion object {
        const val MAX_LINES = 500
    }
}
