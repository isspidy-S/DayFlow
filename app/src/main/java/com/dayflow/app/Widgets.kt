package com.dayflow.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object Widgets {
    fun refresh(ctx: Context) {
        val m = AppWidgetManager.getInstance(ctx)
        for (id in m.getAppWidgetIds(ComponentName(ctx, TasksWidget::class.java))) {
            m.updateAppWidget(id, tasksViews(ctx))
        }
        for (id in m.getAppWidgetIds(ComponentName(ctx, CounterWidget::class.java))) {
            m.updateAppWidget(id, counterViews(ctx))
        }
    }

    private fun bgRes(shape: Int, dark: Boolean): Int = when (shape) {
        1 -> if (dark) R.drawable.w_sq_d else R.drawable.w_sq_l
        2 -> if (dark) R.drawable.w_oval_d else R.drawable.w_oval_l
        else -> if (dark) R.drawable.w_round_d else R.drawable.w_round_l
    }

    private fun openApp(ctx: Context, code: Int): PendingIntent =
        PendingIntent.getActivity(
            ctx, code, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun tasksViews(ctx: Context): RemoteViews {
        val d = Store.data
        val pr = d.prefs
        val dark = pr.theme == 2
        val fg = if (dark) 0xFFF5F5F5.toInt() else 0xFF0A0A0A.toInt()
        val mu = if (dark) 0xFF8C8C8C.toInt() else 0xFF8A8A8A.toInt()
        val rv = RemoteViews(ctx.packageName, R.layout.widget_tasks)
        rv.setInt(R.id.root, "setBackgroundResource", bgRes(pr.widgetShape, dark))
        val left = d.tasks.filter { !it.done }.sortedBy { it.pri }
        rv.setTextViewText(R.id.count, left.size.toString())
        rv.setTextViewText(R.id.sub, if (left.size == 1) "task left" else "tasks left")
        rv.setTextColor(R.id.title, mu)
        rv.setTextColor(R.id.count, fg)
        rv.setTextColor(R.id.sub, mu)
        val ids = intArrayOf(R.id.t1, R.id.t2, R.id.t3, R.id.t4)
        for (i in ids.indices) {
            if (i < left.size) {
                rv.setViewVisibility(ids[i], View.VISIBLE)
                rv.setTextViewText(ids[i], "\u2022 " + left[i].text)
                rv.setTextColor(ids[i], fg)
            } else {
                rv.setViewVisibility(ids[i], View.GONE)
            }
        }
        rv.setOnClickPendingIntent(R.id.root, openApp(ctx, 21))
        return rv
    }

    fun counterViews(ctx: Context): RemoteViews {
        val d = Store.data
        val pr = d.prefs
        val inverse = pr.theme != 2
        val fg = if (inverse) 0xFFF5F5F5.toInt() else 0xFF0A0A0A.toInt()
        val mu = if (inverse) 0xFFBDBDBD.toInt() else 0xFF8A8A8A.toInt()
        val rv = RemoteViews(ctx.packageName, R.layout.widget_counter)
        rv.setInt(R.id.root, "setBackgroundResource", bgRes(pr.widgetShape, inverse))
        val today = LocalDate.now()
        val next = d.days.filter { !LocalDate.parse(it.date).isBefore(today) }.minByOrNull { it.date }
        if (next == null) {
            rv.setTextViewText(R.id.num, "--")
            rv.setTextViewText(R.id.unit, "no upcoming date")
            rv.setTextViewText(R.id.label, "Add one in Dayflow")
            rv.setTextViewText(R.id.date, "")
        } else {
            val target = LocalDate.parse(next.date)
            val n = ChronoUnit.DAYS.between(today, target).toInt()
            rv.setTextViewText(R.id.num, if (n == 0) "Today" else n.toString())
            rv.setTextViewText(R.id.unit, if (n == 0) "" else if (n == 1) "day left" else "days left")
            rv.setTextViewText(R.id.label, next.label)
            rv.setTextViewText(R.id.date, target.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")))
        }
        rv.setTextColor(R.id.num, fg)
        rv.setTextColor(R.id.unit, mu)
        rv.setTextColor(R.id.label, fg)
        rv.setTextColor(R.id.date, mu)
        rv.setOnClickPendingIntent(R.id.root, openApp(ctx, 22))
        return rv
    }
}

class TasksWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, m: AppWidgetManager, ids: IntArray) {
        Store.init(ctx)
        for (id in ids) m.updateAppWidget(id, Widgets.tasksViews(ctx))
    }
}

class CounterWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, m: AppWidgetManager, ids: IntArray) {
        Store.init(ctx)
        for (id in ids) m.updateAppWidget(id, Widgets.counterViews(ctx))
    }
}
