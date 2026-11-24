package com.example.notifications

import android.Manifest
import android.app.AlarmManager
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
import com.example.MainActivity
import com.example.R
import com.example.util.OnboardingFormatters
import java.util.Calendar

object MonthlyCheckInNotifier {

    const val CHANNEL_ID = "pfp_monthly_checkin_channel"
    const val NOTIFICATION_ID = 4102
    const val EXTRA_OPEN_MONTHLY_CHECKIN = "extra_open_monthly_checkin"
    const val EXTRA_CLIENT_NAME = "extra_client_name"
    const val EXTRA_MONTHLY_PLAN_AMOUNT = "extra_monthly_plan_amount"
    const val EXTRA_REMINDER_DAY = "extra_reminder_day"
    const val EXTRA_REMINDER_HOUR = "extra_reminder_hour"

    private const val ALARM_REQUEST_CODE = 41020

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ежемесячная сверка бюджета и пополнений",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Напоминание в начале месяца разобрать расходы из банка и отметить пополнения по финансовому плану"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showMonthlyCheckInNotification(
        context: Context,
        clientName: String?,
        monthlyPlanAmount: Double
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_MONTHLY_CHECKIN, true)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val firstName = clientName
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.let { parts -> if (parts.size >= 2) parts[1] else parts.firstOrNull() }
            ?.takeIf { it.isNotBlank() && !it.startsWith("Клиент", ignoreCase = true) }

        val title = if (firstName != null) {
            "$firstName, пора на 2-минутную сверку месяца"
        } else {
            "Новый месяц — 2 минуты с Афиной"
        }

        val amountPhrase = if (monthlyPlanAmount > 0.0) {
            " и отметить плановые пополнения (${OnboardingFormatters.formatRub(monthlyPlanAmount)})"
        } else {
            " и сверить пополнения по целям"
        }

        val body = "Загрузите расходы за прошлый месяц из мобильного банка, чтобы обсудить бюджет с Афиной$amountPhrase."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("Загрузите траты из банка и отметьте пополнения по плану")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun scheduleNextMonthlyReminder(
        context: Context,
        dayOfMonth: Int,
        hourOfDay: Int,
        clientName: String?,
        monthlyPlanAmount: Double
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val clampedDay = dayOfMonth.coerceIn(1, 28)
        val clampedHour = hourOfDay.coerceIn(8, 21)

        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, clampedDay)
            set(Calendar.HOUR_OF_DAY, clampedHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.MONTH, 1)
                set(Calendar.DAY_OF_MONTH, clampedDay)
            }
        }

        val intent = Intent(context, MonthlyCheckInAlarmReceiver::class.java).apply {
            putExtra(EXTRA_CLIENT_NAME, clientName)
            putExtra(EXTRA_MONTHLY_PLAN_AMOUNT, monthlyPlanAmount)
            putExtra(EXTRA_REMINDER_DAY, clampedDay)
            putExtra(EXTRA_REMINDER_HOUR, clampedHour)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Use Play-compliant inexact scheduling (no SCHEDULE_EXACT_ALARM needed)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, next.timeInMillis, pendingIntent)
        }
    }

    fun cancelMonthlyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, MonthlyCheckInAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
