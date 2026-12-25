package com.shadowxr.maxray

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.os.Build
import android.util.Log

class MaxNotificationListener : NotificationListenerService() {

    private val browserPackages = setOf(
        "com.brave.browser",
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.microsoft.emmx",
        "com.opera.browser",
        "com.sec.android.app.sbrowser"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName

        if (packageName !in browserPackages) return

        val channelId = if (Build.VERSION.SDK_INT >= 26) {
            sbn.notification.channelId ?: "unknown"
        } else {
            "unknown"
        }

        // Пока только диагностика. Текст сообщений не записываем.
        Log.i(
            "MaxRayNotifications",
            "Browser=$packageName, Channel=$channelId, Tag=${sbn.tag}"
        )
    }
}
