package com.vocabolt.ui.platform

import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

class IosReminderScheduler {
    private val center: UNUserNotificationCenter
        get() = UNUserNotificationCenter.currentNotificationCenter()

    fun sync(enabled: Boolean, hour: Int, title: String, body: String, onDenied: () -> Unit = {}) {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(REMINDER_ID))
        if (!enabled) return
        center.requestAuthorizationWithOptions(
            options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound
        ) { granted, _ ->
            if (!granted) {
                onDenied()
                return@requestAuthorizationWithOptions
            }
            val content = UNMutableNotificationContent().apply {
                setTitle(title)
                setBody(body)
            }
            val components = NSDateComponents().apply {
                setHour(hour.coerceIn(0, 23).toLong())
                setMinute(0L)
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                dateComponents = components,
                repeats = true
            )
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = REMINDER_ID,
                content = content,
                trigger = trigger
            )
            center.addNotificationRequest(request, withCompletionHandler = null)
        }
    }

    companion object {
        private const val REMINDER_ID = "vocabolt_daily_reminder"
    }
}
