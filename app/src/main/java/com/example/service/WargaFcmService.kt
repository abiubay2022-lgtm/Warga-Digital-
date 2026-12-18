package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.WargaDigitalApp
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WargaFcmService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = applicationContext as? WargaDigitalApp ?: return
        serviceScope.launch {
            app.container.repository.updateFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        ensureChannels(this)

        val channelKey = message.data["channel"] ?: "announcement"
        val channelId = "warga_$channelKey"
        val title = message.notification?.title ?: message.data["title"] ?: "Sistem Warga Digital"
        val body = message.notification?.body ?: message.data["body"] ?: "Ada pembaruan baru."

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("fcm_channel", channelKey)
            putExtra("fcm_reference_id", message.data["referenceId"].orEmpty())
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            channelKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = if (channelKey == "panic") {
            NotificationCompat.PRIORITY_MAX
        } else {
            NotificationCompat.PRIORITY_HIGH
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (channelKey == "panic") {
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        }

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), builder.build())
    }

    companion object {
        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val panicChannel = NotificationChannel(
                "warga_panic",
                "Darurat & Panic Alert",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Peringatan darurat warga secara real-time"
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }

            val standardChannels = listOf(
                NotificationChannel("warga_finance", "Keuangan & Validasi Iuran", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel("warga_announcement", "Pengumuman Cluster", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel("warga_patrol", "Jadwal Ronda & Jimpitan", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel("warga_message", "Pesan Pribadi", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel("warga_letter", "Persetujuan Surat Pengantar", NotificationManager.IMPORTANCE_DEFAULT)
            )

            manager.createNotificationChannel(panicChannel)
            standardChannels.forEach { manager.createNotificationChannel(it) }
        }
    }
}
