package com.antigravity.nowbar95.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.antigravity.nowbar95.state.LiveNotificationItem
import com.antigravity.nowbar95.state.NowBarController

/**
 * Optional NotificationListenerService that mirrors active & media notifications
 * into NowBarController strictly in memory (RAM) for the current session.
 * No sensitive notification text is ever written to disk.
 */
class LiveNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        NowBarController.init(this)
        NowBarController.setNotificationPermissionGranted(true)
        syncCurrentActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        instance = null
        NowBarController.setNotificationPermissionGranted(isPermissionGranted(this))
        NowBarController.clearRealNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!NowBarController.state.value.realNotificationsEnabled) return
        val item = toLiveItem(sbn) ?: return
        NowBarController.upsertRealNotification(item)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        NowBarController.removeRealNotificationByKey(sbn.key)
    }

    fun syncCurrentActiveNotifications() {
        if (!NowBarController.state.value.realNotificationsEnabled) return
        val active = try {
            activeNotifications ?: emptyArray()
        } catch (_: Exception) {
            emptyArray()
        }
        val mapped = active.mapNotNull { toLiveItem(it) }
        NowBarController.replaceRealNotifications(mapped)
    }

    private fun toLiveItem(sbn: StatusBarNotification): LiveNotificationItem? {
        val pkg = sbn.packageName ?: return null
        if (pkg == packageName) return null

        val notif = sbn.notification ?: return null

        // Skip group summary headers to avoid duplicated cards
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        val extras = notif.extras ?: return null
        val isMedia = notif.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val isOngoing = sbn.isOngoing

        // Focus on meaningful active/ongoing/media/messaging notifications
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        if (rawTitle.isBlank() && rawText.isBlank()) return null

        val appName = resolveAppLabel(pkg)
        val displayTitle = rawTitle.ifBlank { appName }
        val displayText = rawText.ifBlank { if (isMedia) "Reproduciendo multimedia" else "Notificación activa" }

        return LiveNotificationItem(
            key = sbn.key,
            packageName = pkg,
            appName = appName,
            title = displayTitle,
            text = displayText,
            isMedia = isMedia,
            isOngoing = isOngoing,
            postedAt = sbn.postTime,
            contentIntent = notif.contentIntent
        )
    }

    private fun resolveAppLabel(pkg: String): String {
        return try {
            val ai = packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.')
                .replaceFirstChar { it.uppercase() }
        }
    }

    companion object {
        @Volatile
        private var instance: LiveNotificationListenerService? = null

        fun syncNowIfConnected() {
            instance?.syncCurrentActiveNotifications()
        }

        fun isPermissionGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val expected = ComponentName(context, LiveNotificationListenerService::class.java).flattenToString()
            return flat.contains(expected)
        }
    }
}
