package app.sinceus.screens

// Hier plant die App ihre Mitteilungen selbst (Android: notify/), deshalb nichts zu tun
actual object LocalNotifications {
    actual fun request(onResult: (Boolean) -> Unit) = onResult(false)

    actual fun check(onResult: (Boolean) -> Unit) = onResult(false)

    actual fun schedule(items: List<PlannedNotification>, hour: Int, minute: Int) {}

    actual fun cancelAll() {}

    actual fun showNow(title: String, body: String) {}
}
