package app.sinceus.screens

import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual object LocalNotifications {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    actual fun request(onResult: (Boolean) -> Unit) {
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            dispatch_async(dispatch_get_main_queue()) { onResult(granted) }
        }
    }

    actual fun check(onResult: (Boolean) -> Unit) {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            val ok = status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional
            dispatch_async(dispatch_get_main_queue()) { onResult(ok) }
        }
    }

    actual fun schedule(items: List<PlannedNotification>, hour: Int, minute: Int) {
        center.removeAllPendingNotificationRequests()
        items.take(MAX_PENDING).forEach { n ->
            val date = NSDateComponents().apply {
                setYear(n.year.toLong())
                setMonth(n.month.toLong())
                setDay(n.day.toLong())
                setHour(hour.toLong())
                setMinute(minute.toLong())
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(date, repeats = false)
            val id = "day-${n.year}-${n.month}-${n.day}"
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(id, content(n.title, n.body), trigger), null)
        }
    }

    actual fun cancelAll() = center.removeAllPendingNotificationRequests()

    actual fun showNow(title: String, body: String) {
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(1.0, repeats = false)
        center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("test", content(title, body), trigger), null)
    }

    private fun content(title: String, body: String) = UNMutableNotificationContent().apply {
        setTitle(title)
        setBody(body)
        setSound(UNNotificationSound.defaultSound)
    }

    /** Das iPhone hält höchstens 64 Mitteilungen bereit, eine bleibt für die Testmitteilung frei */
    private const val MAX_PENDING = 63
}
