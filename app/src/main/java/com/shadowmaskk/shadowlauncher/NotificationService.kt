package com.shadowmaskk.shadowlauncher

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class NotifItem(
    val key: String,
    val pkg: String,
    val title: String,
    val text: String,
    val whenMs: Long,
    val contentIntent: PendingIntent?,
    val clearable: Boolean,
    val autoCancel: Boolean,
)

/** In-memory list of the phone's current notifications. Nothing is saved to disk. */
object NotificationStore {
    var items by mutableStateOf<List<NotifItem>>(emptyList())
        private set
    var connected by mutableStateOf(false)
        private set
    private var service: NotificationListenerService? = null

    fun attach(s: NotificationListenerService) {
        service = s
        connected = true
    }

    fun detach() {
        service = null
        connected = false
        items = emptyList()
    }

    fun publish(list: List<NotifItem>) {
        items = list
    }

    fun dismiss(key: String) {
        try {
            service?.cancelNotification(key)
        } catch (e: Exception) {
        }
    }

    fun dismissAll() {
        try {
            service?.cancelAllNotifications()
        } catch (e: Exception) {
        }
    }
}

/** Android gives this service every notification once the user grants Notification access. */
class NotificationService : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationStore.attach(this)
        refresh()
    }

    override fun onListenerDisconnected() {
        NotificationStore.detach()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh()
    }

    private fun refresh() {
        val active = try {
            activeNotifications
        } catch (e: Exception) {
            null
        } ?: return
        NotificationStore.publish(
            active.mapNotNull { toItem(it) }.sortedByDescending { it.whenMs }
        )
    }

    private fun toItem(sbn: StatusBarNotification): NotifItem? {
        val n = sbn.notification ?: return null
        if (sbn.packageName == packageName) return null
        if (sbn.isOngoing) return null // music players, downloads, services
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null
        val extras = n.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return null
        return NotifItem(
            key = sbn.key,
            pkg = sbn.packageName,
            title = title,
            text = text,
            whenMs = sbn.postTime,
            contentIntent = n.contentIntent,
            clearable = sbn.isClearable,
            autoCancel = (n.flags and Notification.FLAG_AUTO_CANCEL) != 0,
        )
    }
}
