package com.example.automation

import com.example.desktop.Context
import com.example.model.Appointment
import com.example.model.LessonDndConfig
import java.util.TimeZone

data class LessonSilentWindow(
    val startMs: Long,
    val endMs: Long,
    val hasExam: Boolean,
    val labels: List<String>
)

/**
 * Desktop fork: silent windows are still calculated for the UI preview, while Android
 * AudioManager/AlarmManager actions are safe no-ops on Windows.
 */
object LessonDndScheduler {

    const val ACTION_START_LESSON_SILENT = "com.example.automation.ACTION_START_LESSON_SILENT"
    const val ACTION_END_LESSON_SILENT = "com.example.automation.ACTION_END_LESSON_SILENT"
    private const val TIMEZONE_AMSTERDAM = "Europe/Amsterdam"

    fun hasPolicyAccess(context: Context): Boolean = false

    fun canScheduleExactAlarms(context: Context): Boolean = true

    fun computeSilentWindows(
        appointments: List<Appointment>,
        config: LessonDndConfig,
        nowMs: Long = System.currentTimeMillis()
    ): List<LessonSilentWindow> {
        val tz = TimeZone.getTimeZone(TIMEZONE_AMSTERDAM)
        val startBufferMs = config.startBufferMinutes.coerceIn(0, 15) * 60_000L
        val endBufferMs = config.endBufferMinutes.coerceIn(0, 15) * 60_000L

        val rawWindows = appointments.mapNotNull { appt ->
            if (appt.isCanceled || appt.dateIso.isBlank()) return@mapNotNull null
            val lowerTitle = "${appt.title} ${appt.subjectName}".lowercase()
            if (lowerTitle.contains("tussenuur") || lowerTitle.contains("vakantie") || lowerTitle.contains("roostervrij")) {
                return@mapNotNull null
            }
            val startMs = CalendarBridgeManager.parseAmsterdamDateTimeMs(appt.dateIso, appt.startTime, tz)
                ?: return@mapNotNull null
            val rawEndMs = CalendarBridgeManager.parseAmsterdamDateTimeMs(appt.dateIso, appt.endTime, tz)
                ?.takeIf { it > startMs }
                ?: (startMs + 45 * 60_000L)

            val windowStart = startMs - startBufferMs
            val windowEnd = rawEndMs + endBufferMs
            if (windowEnd <= nowMs) return@mapNotNull null

            LessonSilentWindow(
                startMs = windowStart,
                endMs = windowEnd,
                hasExam = appt.isTestOrExam,
                labels = listOf(appt.subjectName.ifBlank { appt.title })
            )
        }.sortedBy { it.startMs }

        if (rawWindows.isEmpty()) return emptyList()

        val merged = mutableListOf<LessonSilentWindow>()
        var current = rawWindows.first()
        for (i in 1 until rawWindows.size) {
            val next = rawWindows[i]
            if (next.startMs <= current.endMs) {
                current = current.copy(
                    endMs = maxOf(current.endMs, next.endMs),
                    hasExam = current.hasExam || next.hasExam,
                    labels = (current.labels + next.labels).distinct()
                )
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    fun rescheduleFromPrefs(context: Context, nowMs: Long = System.currentTimeMillis()) = Unit

    fun rescheduleAlarms(
        context: Context,
        appointments: List<Appointment>,
        config: LessonDndConfig,
        nowMs: Long = System.currentTimeMillis()
    ) = Unit

    fun applySilentModeNow(
        context: Context,
        config: LessonDndConfig,
        hasExam: Boolean
    ) = Unit

    fun restoreAudioModeIfApplied(context: Context) = Unit

    fun cancelAll(context: Context) = Unit
}
