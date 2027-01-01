package com.bytespath.marketplace

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PhoneNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val message: String,
    val timestamp: Long
)

object NotificationStore {
    private val _notifications = MutableStateFlow<List<PhoneNotification>>(emptyList())
    val notifications: StateFlow<List<PhoneNotification>> = _notifications.asStateFlow()

    @Synchronized
    fun add(notification: PhoneNotification) {
        _notifications.value = listOf(notification) +
                _notifications.value.filterNot { it.key == notification.key }
    }

    @Synchronized
    fun remove(key: String) {
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    @Synchronized
    fun clear() {
        _notifications.value = emptyList()
    }
}

class PhoneNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras

        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val message = (
                extras.getCharSequence("android.text")
                    ?: extras.getCharSequence("android.bigText")
                )?.toString().orEmpty()

        if (title.isBlank() && message.isBlank()) return

        NotificationStore.add(
            PhoneNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title.ifBlank { sbn.packageName },
                message = message,
                timestamp = sbn.postTime
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        NotificationStore.remove(sbn.key)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()

        activeNotifications?.forEach { sbn ->
            onNotificationPosted(sbn)
        }
    }
}