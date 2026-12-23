package com.example.hardware

import com.example.desktop.Context
import com.example.model.Appointment
import com.example.model.BusTrackingState
import com.example.model.SmartBusAdvice
import com.example.notifications.SmartBusPlanner
import kotlin.math.roundToInt

/**
 * Nothing Phone Glyph bridge: pure countdown helpers are kept, hardware output is a safe no-op on Windows.
 */
object NothingGlyphBridge {

    fun isNothingDevice(): Boolean = false

    fun computeCountdownProgress(
        nowMinutes: Int,
        targetMinutes: Int,
        windowMinutes: Int = 15
    ): Int? {
        val remaining = targetMinutes - nowMinutes
        if (remaining <= 0 || remaining > windowMinutes) return null
        return ((remaining.toFloat() / windowMinutes.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(1, 100)
    }

    fun selectActiveCountdownProgress(
        appointments: List<Appointment>,
        busAdvice: SmartBusAdvice?,
        busTracking: BusTrackingState?,
        nowMinutes: Int = SmartBusPlanner.currentClockMinutes(),
        todayIso: String = SmartBusPlanner.currentTodayIso()
    ): Int? {
        val todayActive = appointments.filter {
            !it.isCanceled && (todayIso.isBlank() || it.dateIso.isBlank() || it.dateIso == todayIso)
        }
        val activeLessonEnd = todayActive.firstOrNull { appt ->
            val start = SmartBusPlanner.parseTimeMinutes(appt.startTime) ?: return@firstOrNull false
            val end = SmartBusPlanner.parseTimeMinutes(appt.endTime) ?: return@firstOrNull false
            nowMinutes in start..end
        }?.let { SmartBusPlanner.parseTimeMinutes(it.endTime) }

        activeLessonEnd?.let { endMin ->
            computeCountdownProgress(nowMinutes, endMin)?.let { return it }
        }

        val busTargetMin = SmartBusPlanner.parseTimeMinutes(
            busAdvice?.busDepartureTime ?: busTracking?.nearestStop?.expectedArrival
        )
        if (busTargetMin != null) {
            computeCountdownProgress(nowMinutes, busTargetMin)?.let { return it }
        }
        return null
    }

    fun updateGlyphCountdown(
        context: Context,
        appointments: List<Appointment>,
        busAdvice: SmartBusAdvice?,
        busTracking: BusTrackingState?,
        nowMinutes: Int = SmartBusPlanner.currentClockMinutes(),
        todayIso: String = SmartBusPlanner.currentTodayIso()
    ) = Unit
}
