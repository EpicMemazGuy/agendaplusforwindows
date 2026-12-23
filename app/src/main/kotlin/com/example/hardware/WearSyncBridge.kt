package com.example.hardware

import com.example.desktop.Context
import com.example.model.Appointment
import com.example.model.BusTrackingState
import com.example.model.SmartBusAdvice
import com.example.notifications.SmartBusPlanner
import org.json.JSONObject

/**
 * Wear OS sync is removed in the Windows fork. Status JSON is still built for diagnostics;
 * pushStatus is a safe no-op.
 */
object WearSyncBridge {

    const val DATA_PATH = "/agenda_plus/status"

    fun buildStatusJson(
        appointments: List<Appointment>,
        busTracking: BusTrackingState?,
        smartBusAdvice: SmartBusAdvice?,
        nowMinutes: Int = SmartBusPlanner.currentClockMinutes(),
        todayIso: String = SmartBusPlanner.currentTodayIso()
    ): String {
        val todayActive = appointments.filter {
            !it.isCanceled && (todayIso.isBlank() || it.dateIso.isBlank() || it.dateIso == todayIso)
        }.sortedBy { SmartBusPlanner.parseTimeMinutes(it.startTime) ?: Int.MAX_VALUE }

        val currentOrNext = todayActive.firstOrNull { appt ->
            val end = SmartBusPlanner.parseTimeMinutes(appt.endTime) ?: return@firstOrNull false
            end >= nowMinutes
        }

        val nearestStop = busTracking?.nearestStop
        return JSONObject().apply {
            put("updatedAt", System.currentTimeMillis())
            put("lessonTitle", currentOrNext?.subjectName ?: "")
            put("lessonTime", currentOrNext?.let { "${it.startTime}-${it.endTime}" } ?: "")
            put("classroom", currentOrNext?.classroom ?: "")
            put("busLine", busTracking?.lineNumber ?: smartBusAdvice?.busLine ?: "")
            put("busStop", nearestStop?.name ?: smartBusAdvice?.stopName ?: "")
            put("busDeparture", smartBusAdvice?.busDepartureTime ?: nearestStop?.expectedArrival ?: "")
            put("leaveHomeTime", smartBusAdvice?.leaveHomeTime ?: "")
        }.toString()
    }

    fun pushStatus(
        context: Context,
        appointments: List<Appointment>,
        busTracking: BusTrackingState?,
        smartBusAdvice: SmartBusAdvice?
    ) = Unit
}
