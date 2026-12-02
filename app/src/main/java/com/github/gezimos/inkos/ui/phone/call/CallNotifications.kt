package com.github.gezimos.inkos.ui.phone.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.github.gezimos.inkos.R

object CallNotifications {
    private const val CHANNEL_ID = "binkos_calls"
    private const val NOTIF_ID = 4201

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.phone_call_channel),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
    }

    fun update(context: Context) {
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        val model = CallManager.model()
        if (model is CallScreenModel.Idle || model is CallScreenModel.Ended) {
            mgr.cancel(NOTIF_ID)
            return
        }
        val title = when (model) {
            is CallScreenModel.Incoming -> model.call.title
            is CallScreenModel.Waiting -> model.incoming.title
            is CallScreenModel.InCall -> model.primary.title
            is CallScreenModel.SelectAccount -> model.call.title
            else -> null
        } ?: context.getString(R.string.phone_call)
        val intent = CallActivity.intent(context)
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.call_status_ongoing))
            .setContentIntent(pending)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        mgr.notify(NOTIF_ID, notif)
    }
}
