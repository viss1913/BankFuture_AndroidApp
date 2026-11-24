package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MonthlyCheckInAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val clientName = intent.getStringExtra(MonthlyCheckInNotifier.EXTRA_CLIENT_NAME)
        val monthlyAmount = intent.getDoubleExtra(MonthlyCheckInNotifier.EXTRA_MONTHLY_PLAN_AMOUNT, 0.0)
        val day = intent.getIntExtra(MonthlyCheckInNotifier.EXTRA_REMINDER_DAY, 2)
        val hour = intent.getIntExtra(MonthlyCheckInNotifier.EXTRA_REMINDER_HOUR, 11)

        MonthlyCheckInNotifier.showMonthlyCheckInNotification(
            context = context,
            clientName = clientName,
            monthlyPlanAmount = monthlyAmount
        )

        MonthlyCheckInNotifier.scheduleNextMonthlyReminder(
            context = context,
            dayOfMonth = day,
            hourOfDay = hour,
            clientName = clientName,
            monthlyPlanAmount = monthlyAmount
        )
    }
}
