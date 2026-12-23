package com.example.automation

import com.example.desktop.Context
import com.example.desktop.DesktopPlatform
import com.example.data.db.CustomScheduleItem
import com.example.model.Appointment
import com.example.model.CalendarBridgeConfig
import com.example.model.SubjectCustomizationCatalog
import com.example.model.SubjectCustomizationState
import com.example.model.cleanSchoolText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CalendarSyncResult(
    val success: Boolean,
    val syncedCount: Int = 0,
    val calendarId: Long? = null,
    val errorMessage: String? = null
)

enum class IcsScope(val labelDutch: String) {
    ACTIVE_WEEK("Actieve week (7 dagen)"),
    FULL_MONTH("Volledige maand (30 dagen)")
}

/**
 * Desktop fork: no direct OS calendar access on Windows. ICS export stays fully functional so
 * users can import the schedule into Windows Calendar, Outlook or Google Calendar.
 */
object CalendarBridgeManager {

    const val ACCOUNT_NAME = "AgendaPlus"
    const val CALENDAR_DISPLAY_NAME = "Agenda+ Rooster"
    private const val TIMEZONE_AMSTERDAM = "Europe/Amsterdam"

    fun hasCalendarPermissions(context: Context): Boolean = false

    fun findExistingLocalCalendarId(context: Context): Long? = null

    fun findOrCreateLocalCalendarId(context: Context): Long? = null

    fun syncUpcomingSchedule(
        context: Context,
        appointments: List<Appointment>,
        config: CalendarBridgeConfig,
        customState: SubjectCustomizationState,
        nowMs: Long = System.currentTimeMillis()
    ): CalendarSyncResult = CalendarSyncResult(
        success = false,
        errorMessage = "Directe agenda-synchronisatie is niet beschikbaar op Windows. Gebruik de .ics export hieronder."
    )

    fun clearMirroredCalendar(context: Context): Boolean = true

    fun buildIcsContent(
        appointments: List<Appointment>,
        customItems: List<CustomScheduleItem>,
        scope: IcsScope,
        customState: SubjectCustomizationState,
        hideCanceled: Boolean = true,
        referenceDateIso: String? = null
    ): String {
        val tz = TimeZone.getTimeZone(TIMEZONE_AMSTERDAM)
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val utcFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val anchorCal = Calendar.getInstance(tz).apply {
            if (!referenceDateIso.isNullOrBlank()) {
                runCatching { isoFormat.parse(referenceDateIso) }.getOrNull()?.let { time = it }
            }
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val startCal = (anchorCal.clone() as Calendar).apply {
            if (scope == IcsScope.ACTIVE_WEEK) {
                firstDayOfWeek = Calendar.MONDAY
                while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                    add(Calendar.DAY_OF_YEAR, -1)
                }
            }
        }
        val dayCount = if (scope == IcsScope.ACTIVE_WEEK) 7 else 30
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, dayCount - 1)
        }
        val startIso = isoFormat.format(startCal.time)
        val endIso = isoFormat.format(endCal.time)
        val dtStamp = utcFormat.format(Date())

        val sb = StringBuilder()
        fun line(text: String) {
            sb.append(text).append("\r\n")
        }

        line("BEGIN:VCALENDAR")
        line("VERSION:2.0")
        line("PRODID:-//Agenda+//Schoolrooster//NL")
        line("CALSCALE:GREGORIAN")
        line("METHOD:PUBLISH")
        line("X-WR-CALNAME:Agenda+ Schoolrooster")
        line("X-WR-TIMEZONE:$TIMEZONE_AMSTERDAM")

        val relevantAppts = appointments
            .filter { appt ->
                appt.dateIso.isNotBlank() &&
                    appt.dateIso >= startIso &&
                    appt.dateIso <= endIso &&
                    !(hideCanceled && appt.isCanceled)
            }
            .sortedWith(compareBy({ it.dateIso }, { it.startTime }, { it.periodIndex }))

        for (appt in relevantAppts) {
            val startMs = parseAmsterdamDateTimeMs(appt.dateIso, appt.startTime, tz) ?: continue
            val endMs = parseAmsterdamDateTimeMs(appt.dateIso, appt.endTime, tz)
                ?.takeIf { it > startMs }
                ?: (startMs + 45 * 60_000L)

            val resolved = SubjectCustomizationCatalog.resolveSubject(
                rawSubject = appt.subjectName.cleanSchoolText() ?: appt.title,
                rawTitle = appt.title,
                explicitCode = appt.subjectCode,
                state = customState
            )
            val summary = buildString {
                if (appt.isCanceled) append("[UITVAL] ")
                else if (appt.isTestOrExam) append("[TOETS] ")
                append(resolved.displayName)
            }
            val room = appt.classroom.cleanSchoolText()
            val location = if (room != null) "Lokaal $room" else ""
            val description = buildString {
                append("${appt.periodIndex}e uur (${appt.startTime} - ${appt.endTime})")
                appt.teacherName.cleanSchoolText()?.let { append("\nDocent: $it") }
                appt.homework.cleanSchoolText()?.let { append("\nHuiswerk: $it") }
            }

            line("BEGIN:VEVENT")
            line("UID:agendaplus-${appt.id}-${appt.dateIso}@agendaplus.nl")
            line("DTSTAMP:$dtStamp")
            line("DTSTART:${utcFormat.format(Date(startMs))}")
            line("DTEND:${utcFormat.format(Date(endMs))}")
            line("SUMMARY:${escapeIcsText(summary)}")
            if (location.isNotBlank()) line("LOCATION:${escapeIcsText(location)}")
            line("DESCRIPTION:${escapeIcsText(description)}")
            line(if (appt.isCanceled) "STATUS:CANCELLED" else "STATUS:CONFIRMED")
            line("END:VEVENT")
        }

        // Include custom schedule items across the selected window
        val dayCursor = startCal.clone() as Calendar
        for (d in 0 until dayCount) {
            val dayIso = isoFormat.format(dayCursor.time)
            val dayOfWeek = when (dayCursor.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                else -> 7
            }
            customItems.filter { it.appliesToDate(dayIso, dayOfWeek) }.forEach { item ->
                val startMs = parseAmsterdamDateTimeMs(dayIso, item.startTime, tz) ?: return@forEach
                val endMs = parseAmsterdamDateTimeMs(dayIso, item.endTime, tz)
                    ?.takeIf { it > startMs }
                    ?: (startMs + 45 * 60_000L)
                line("BEGIN:VEVENT")
                line("UID:agendaplus-custom-${item.id}-$dayIso@agendaplus.nl")
                line("DTSTAMP:$dtStamp")
                line("DTSTART:${utcFormat.format(Date(startMs))}")
                line("DTEND:${utcFormat.format(Date(endMs))}")
                line("SUMMARY:${escapeIcsText(item.title)}")
                if (item.description.isNotBlank()) {
                    line("DESCRIPTION:${escapeIcsText(item.description)}")
                }
                line("STATUS:CONFIRMED")
                line("END:VEVENT")
            }
            dayCursor.add(Calendar.DAY_OF_YEAR, 1)
        }

        line("END:VCALENDAR")
        return sb.toString()
    }


    fun exportIcsFile(
        context: Context,
        appointments: List<Appointment>,
        customItems: List<CustomScheduleItem>,
        scope: IcsScope,
        customState: SubjectCustomizationState,
        hideCanceled: Boolean = true,
        referenceDateIso: String? = null
    ): File {
        val dir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val suffix = if (scope == IcsScope.ACTIVE_WEEK) "week" else "maand"
        val outFile = File(dir, "agendaplus_rooster_${suffix}_${System.currentTimeMillis()}.ics")
        val content = buildIcsContent(
            appointments = appointments,
            customItems = customItems,
            scope = scope,
            customState = customState,
            hideCanceled = hideCanceled,
            referenceDateIso = referenceDateIso
        )
        outFile.writeText(content, Charsets.UTF_8)
        DesktopPlatform.openInExplorer(outFile)
        return outFile
    }

    internal fun parseAmsterdamDateTimeMs(
        dateIso: String,
        hhmm: String,
        tz: TimeZone = TimeZone.getTimeZone(TIMEZONE_AMSTERDAM)
    ): Long? {
        val dateParts = dateIso.trim().split("-")
        val timeParts = hhmm.trim().split(":")
        if (dateParts.size != 3 || timeParts.size < 2) return null
        val y = dateParts[0].toIntOrNull() ?: return null
        val m = dateParts[1].toIntOrNull() ?: return null
        val d = dateParts[2].toIntOrNull() ?: return null
        val h = timeParts[0].toIntOrNull() ?: return null
        val min = timeParts[1].toIntOrNull() ?: return null
        val cal = Calendar.getInstance(tz).apply {
            clear()
            set(y, m - 1, d, h, min, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    internal fun escapeIcsText(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")
    }
}
