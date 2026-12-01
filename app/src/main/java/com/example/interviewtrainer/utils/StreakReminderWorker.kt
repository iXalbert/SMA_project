package com.example.interviewtrainer.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.interviewtrainer.MainActivity
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class StreakReminderWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val streakManager = StreakManager(appContext)
        val state = streakManager.getStreakState()

        // Dacă a exersat deja azi, nu trimitem notificare
        if (state.isCompletedToday) return Result.success()

        val hour = LocalTime.now().hour
        // Trimitem reminder doar în fereastra activă (17:00 - 23:00)
        if (hour !in 17..23) return Result.success()

        val title: String
        val body: String

        if (hour >= 21) {
            title = if (state.currentStreak > 0)
                "⏳ Mai ai ${state.hoursLeftToday}h ${state.minutesLeftToday}m până pierzi streak-ul de ${state.currentStreak} zile!"
            else
                "⏳ Ultima șansă azi! 2 minute cu Amalia îți pornesc streak-ul."
            body = "Intră acum pentru un Daily Warmup rapid înainte de miezul nopții."
        } else {
            title = if (state.currentStreak > 0)
                "🔥 Păstrează-ți streak-ul de ${state.currentStreak} zile!"
            else
                "🎯 Pregătit pentru interviul de azi?"
            body = "Mai ai ${state.hoursLeftToday} ore până la expirarea zilei. Amalia te așteaptă!"
        }

        showStreakNotification(title, body)
        return Result.success()
    }

    private fun showStreakNotification(title: String, message: String) {
        val channelId = "streak_reminders_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Streak & Antrenament Zilnic",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificări înainte să expire streak-ul zilnic de interviu"
            }
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            101,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(2026, notification)
    }

    companion object {
        private const val WORK_NAME = "daily_streak_reminder_work"

        fun schedulePeriodicChecks(context: Context) {
            val request = PeriodicWorkRequestBuilder<StreakReminderWorker>(
                2, TimeUnit.HOURS // Verifică la fiecare 2 ore dacă se apropie expirarea streak-ului
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}