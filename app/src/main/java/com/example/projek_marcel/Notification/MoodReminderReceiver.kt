package com.example.projek_marcel.Notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.projek_marcel.BaseActivity
import com.example.projek_marcel.Helper.ReminderScheduler
import com.example.projek_marcel.MainActivity
import com.example.projek_marcel.R

class MoodReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("REMINDER", "Alarm BERBUNYI! Menampilkan notifikasi...")

        val channelId = "mood_reminder_channel"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Buat Notification Channel (wajib untuk Android 8.0 / Oreo ke atas)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Pengingat Catat Mood",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi harian untuk mengingatkan mencatat mood"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Intent agar saat notifikasi diklik, aplikasi terbuka
        val openAppIntent = Intent(context, BaseActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Bangun tampilan notifikasi
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.emoji_bahagia) // Pastikan icon ini valid / muncul di status bar
            .setContentTitle("Waktunya Catat Mood! 😊")
            .setContentText("Bagaimana perasaanmu hari ini? Yuk luangkan waktu sebentar untuk mencatatnya.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)

        // Jadwalkan ulang untuk besok di jam yang sama (jika pengingat masih aktif)
        val sharedPref = context.getSharedPreferences("reminder_pref", Context.MODE_PRIVATE)
        if (sharedPref.getBoolean("enabled", false)) {
            val hour = sharedPref.getInt("hour", 20)
            val minute = sharedPref.getInt("minute", 0)
            ReminderScheduler.scheduleDailyReminder(context, hour, minute)
            Log.d("REMINDER", "Dijadwalkan ulang untuk besok jam $hour:$minute")
        }
    }
}