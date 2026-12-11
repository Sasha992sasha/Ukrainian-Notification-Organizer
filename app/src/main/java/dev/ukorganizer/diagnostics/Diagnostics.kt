package dev.ukorganizer.diagnostics

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

class Diagnostics(private val context: Context) {
    fun postTestNotification(title: String, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL, "UkOrganizer tests", NotificationManager.IMPORTANCE_DEFAULT))
        manager.notify(NOTIFICATION_ID, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text)).setAutoCancel(true).build())
    }
    companion object { private const val CHANNEL = "ukorganizer-test"; private const val NOTIFICATION_ID = 7070 }
}
