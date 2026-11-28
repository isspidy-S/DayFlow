package com.dayflow.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Reminders {
    const val CH = "reminders"

    fun channel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CH, "Task reminders", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun dailyIntent(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 7, Intent(ctx, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun everyIntent(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 9, Intent(ctx, ReminderReceiver::class.java).putExtra("iv", true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun schedule(ctx: Context, h: Int, m: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        var t = LocalDateTime.now().withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!t.isAfter(LocalDateTime.now())) t = t.plusDays(1)
        val ms = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, ms, AlarmManager.INTERVAL_DAY, dailyIntent(ctx))
    }

    fun scheduleEvery(ctx: Context, hours: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(everyIntent(ctx))
        if (hours <= 0) return
        val iv = hours * 3600000L
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + iv, iv, everyIntent(ctx))
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(dailyIntent(ctx))
        am.cancel(everyIntent(ctx))
    }

    fun apply(ctx: Context, p: Prefs) {
        if (p.remOn) {
            schedule(ctx, p.remH, p.remM)
            scheduleEvery(ctx, p.remEvery)
        } else {
            cancel(ctx)
        }
    }

    fun message(): String? {
        val left = Store.data.tasks.filter { !it.done }.sortedBy { it.pri }
        if (left.isEmpty()) return null
        val word = if (left.size == 1) "task" else "tasks"
        return "${left.size} $word left. Next: ${left[0].text}"
    }

    fun show(ctx: Context, body: String) {
        channel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 8, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CH)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Dayflow")
            .setContentText(body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(1, n)
        } catch (e: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        if (intent.getBooleanExtra("iv", false)) {
            val h = LocalTime.now().hour
            if (h < 8 || h >= 22) return
        }
        val m = Reminders.message()
        if (m != null) Reminders.show(ctx, m)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Reminders.apply(ctx, Store.data.prefs)
        try {
            Widgets.refresh(ctx)
        } catch (e: Exception) {
        }
    }
}
