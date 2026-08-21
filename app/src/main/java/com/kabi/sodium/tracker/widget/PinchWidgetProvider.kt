package com.kabi.sodium.tracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.kabi.sodium.tracker.R
import com.kabi.sodium.tracker.data.PinchFormat
import com.kabi.sodium.tracker.ui.PinchLocalization

/** Home-screen widget for the Plus plan. Free users see an intentional lock card. */
class PinchWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    override fun onEnabled(context: Context) {
        PinchWidgetSnapshot.reload(context)
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val snapshot = PinchWidgetSnapshot.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_pinch)
            val open = PendingIntent.getActivity(
                context,
                appWidgetId,
                if (snapshot.premium) {
                    android.content.Intent(context, com.kabi.sodium.tracker.MainActivity::class.java)
                } else {
                    PinchWidgetSnapshot.openAppIntent(context)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)

            if (snapshot.premium) {
                val remain = snapshot.remaining
                val progress = ((snapshot.consumed.toFloat() / snapshot.goal) * 100f).toInt().coerceIn(0, 100)
                views.setViewVisibility(R.id.widget_locked, android.view.View.GONE)
                views.setViewVisibility(R.id.widget_content, android.view.View.VISIBLE)
                views.setTextViewText(R.id.widget_title, PinchLocalization.resolve("Today"))
                views.setTextViewText(R.id.widget_streak, PinchLocalization.resolve("${snapshot.streak}-day streak"))
                views.setTextViewText(R.id.widget_consumed, PinchFormat.mg(snapshot.consumed))
                views.setTextViewText(R.id.widget_budget, PinchLocalization.resolve("of ${PinchFormat.mg(snapshot.goal)} mg"))
                views.setTextViewText(
                    R.id.widget_remaining,
                    PinchLocalization.resolve(if (remain >= 0) "${PinchFormat.mg(remain)} mg left" else "${PinchFormat.mg(-remain)} mg over"),
                )
                views.setProgressBar(R.id.widget_progress, 100, progress, false)
            } else {
                views.setViewVisibility(R.id.widget_locked, android.view.View.VISIBLE)
                views.setViewVisibility(R.id.widget_content, android.view.View.GONE)
                views.setTextViewText(R.id.widget_lock_title, PinchLocalization.resolve("Pinch Plus"))
                views.setTextViewText(R.id.widget_lock_subtitle, PinchLocalization.resolve("Unlock widgets"))
            }
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
