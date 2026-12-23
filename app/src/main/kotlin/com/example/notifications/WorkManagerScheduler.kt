package com.example.notifications

import com.example.desktop.Context

/**
 * Desktop replacement for the Android WorkManager / JobScheduler.
 * Background sync runs inside the running desktop app (see AgendaViewModel periodic loop).
 */
object WorkManagerScheduler {
    fun schedule(context: Context) = Unit
    fun scheduleKeepAliveOnly(context: Context) = Unit
    fun cancel(context: Context) = Unit
}

/** No-op desktop replacement for the Android JobService monitor. */
object ScheduleMonitorJobService {
    fun schedule(context: Context) = Unit
    fun cancel(context: Context) = Unit
}
