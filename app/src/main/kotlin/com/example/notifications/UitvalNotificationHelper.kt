package com.example.notifications

import com.example.data.AppPreferencesStore
import com.example.desktop.Context
import com.example.desktop.DesktopSnackbar
import com.example.model.Appointment
import com.example.model.HomeworkTask
import com.example.model.SmartBusAdvice
import com.example.model.SubjectGradeSummary
import com.example.model.WeatherInfo

data class ScheduleChangeAlert(
    val appointment: Appointment,
    val changeSummary: String,
    val changeKey: String
)

data class TestNotificationItem(
    val key: String,
    val subject: String,
    val title: String,
    val dateLabel: String
)

/**
 * Desktop replacement for Android notifications. Windows uses the in-app Snackbar host instead of
 * the Android notification shade; all evaluation hooks remain as safe no-ops.
 */
object UitvalNotificationHelper {

    fun isWithinQuietHours(nowMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean {
        return if (startMinutes <= endMinutes) {
            nowMinutes in startMinutes..endMinutes
        } else {
            nowMinutes >= startMinutes || nowMinutes <= endMinutes
        }
    }

    fun isSubjectMuted(subjectName: String?, mutedSubjects: Set<String>): Boolean {
        val clean = subjectName?.trim()?.lowercase() ?: return false
        return mutedSubjects.any { it.trim().lowercase() == clean }
    }

    fun isQuietHoursActive(store: AppPreferencesStore, nowMinutes: Int = currentClockMinutes()): Boolean {
        if (!store.isQuietHoursEnabled()) return false
        return isWithinQuietHours(nowMinutes, store.getQuietHoursStartMinutes(), store.getQuietHoursEndMinutes())
    }

    private fun currentClockMinutes(): Int {
        val cal = java.util.Calendar.getInstance()
        return cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    }

    fun ensureChannel(context: Context) = Unit

    fun hasNotificationPermission(context: Context): Boolean = false

    fun evaluateAllNotifications(
        context: Context,
        previousAppointments: List<Appointment>,
        newAppointments: List<Appointment>,
        newGrades: List<SubjectGradeSummary>,
        newTasks: List<HomeworkTask>,
        nowMinutes: Int = currentClockMinutes()
    ) = Unit

    fun postSmartBusNotification(
        context: Context,
        title: String,
        body: String,
        nowMinutes: Int = currentClockMinutes()
    ) {
        DesktopSnackbar.show("$title — $body")
    }

    fun postOrUpdateMorningOngoingNotification(
        context: Context,
        appointments: List<Appointment>,
        busAdvice: SmartBusAdvice?,
        weatherInfo: WeatherInfo? = null,
        nowMinutes: Int = currentClockMinutes(),
        todayIso: String = SmartBusPlanner.currentTodayIso(),
        forcePreview: Boolean = false
    ) = Unit

    fun rescheduleMorningNotificationAlarms(context: Context, appointments: List<Appointment>) = Unit

    fun cancelMorningOngoingNotification(context: Context) = Unit

    fun sendTestUitvalNotification(context: Context): Boolean {
        DesktopSnackbar.show("Systeemmeldingen zijn alleen beschikbaar in de mobiele app. Meldingen verschijnen hier als snackbar.")
        return true
    }
}
