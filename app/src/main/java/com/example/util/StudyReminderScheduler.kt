package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object StudyReminderScheduler {
    const val CHANNEL_ID = "super_daily_study_reminder"
    private const val NOTIFICATION_ID = 1007
    private const val REQUEST_CODE = 1007
    const val EXTRA_IS_ARABIC = "extra_is_arabic"
    const val EXTRA_LANGUAGE_CODE = "extra_language_code"

    fun ensureChannel(context: Context, isArabic: Boolean = false) {
        ensureChannelForCode(context, if (isArabic) "ar" else "en")
    }

    fun ensureChannelForCode(context: Context, languageCode: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelName = when (languageCode) {
                "ar" -> "تذكير الدراسة اليومي"
                "fr" -> "Rappel d'étude quotidien"
                else -> "Daily Study Reminder"
            }
            val channelDesc = when (languageCode) {
                "ar" -> "تذكير لطيف لممارسة الألمانية والحفاظ على سلسلتك اليومية."
                "fr" -> "Petit rappel quotidien pour garder votre série d'allemand active."
                else -> "Gentle daily nudge to keep your German study streak alive."
            }
            val channel = NotificationChannel(
                CHANNEL_ID,
                channelName,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = channelDesc
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleDaily(context: Context, hour: Int, minute: Int, isArabic: Boolean) {
        scheduleDaily(context, hour, minute, if (isArabic) "ar" else "en")
    }

    fun scheduleDaily(context: Context, hour: Int, minute: Int, languageCode: String) {
        ensureChannelForCode(context, languageCode)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(EXTRA_LANGUAGE_CODE, languageCode)
            putExtra(EXTRA_IS_ARABIC, languageCode == "ar")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun showReminderNotification(context: Context, isArabic: Boolean) {
        showReminderNotification(context, if (isArabic) "ar" else "en")
    }

    fun showReminderNotification(context: Context, languageCode: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannelForCode(context, languageCode)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (languageCode) {
            "ar" -> "وقت الألمانية اليوم! 🇩🇪"
            "fr" -> "L'heure de votre allemand ! 🇩🇪"
            else -> "Time for your daily German! 🇩🇪"
        }
        val body = when (languageCode) {
            "ar" -> "راجع بطاقاتك أو اقرأ خبراً سريعاً للحفاظ على سلسلتك في SUPER!."
            "fr" -> "Révisez quelques cartes ou lisez les actualités pour atteindre votre objectif SUPER!."
            else -> "Review a few flashcards or read today's news to hit your daily SUPER! goal."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(StudyReminderScheduler.EXTRA_LANGUAGE_CODE)
            ?: if (intent.getBooleanExtra(StudyReminderScheduler.EXTRA_IS_ARABIC, false)) "ar" else "en"
        StudyReminderScheduler.showReminderNotification(context, code)
    }
}
