package com.kabi.sodium.tracker.widget

import android.content.Context
import android.content.Intent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import com.kabi.sodium.tracker.data.PinchRepository

/**
 * Small, deliberately separate widget projection of the tracker state.
 *
 * Widgets never read the full log or billing database directly. The app writes
 * this projection after state changes, and writes a locked projection for free
 * users. That keeps the widget useful for Plus while preventing a stale or
 * manually-added widget from leaking premium data to the free tier.
 */
object PinchWidgetSnapshot {
    private const val PREFS = "pinch_widget"
    private const val KEY_CONSUMED = "consumed"
    private const val KEY_GOAL = "goal"
    private const val KEY_REMAINING = "remaining"
    private const val KEY_STREAK = "streak"
    private const val KEY_PREMIUM = "premium"

    fun update(context: Context, repository: PinchRepository, isPremium: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Keep the projection itself private for free users, rather than only
        // hiding the values at render time. This prevents stale premium data
        // from remaining in app storage after entitlement expiry.
        val consumed = if (isPremium) repository.totalOn(System.currentTimeMillis()) else 0
        val goal = if (isPremium) repository.goal else 0
        prefs.edit()
            .putInt(KEY_CONSUMED, consumed)
            .putInt(KEY_GOAL, goal)
            .putInt(KEY_REMAINING, goal - consumed)
            .putInt(KEY_STREAK, repository.streak())
            .putBoolean(KEY_PREMIUM, isPremium)
            .apply()
        reload(context)
    }

    fun reload(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, PinchWidgetProvider::class.java)
        manager.getAppWidgetIds(provider).forEach { id ->
            PinchWidgetProvider.update(context, manager, id)
        }
    }

    fun openAppIntent(context: Context): Intent = Intent(context, com.kabi.sodium.tracker.MainActivity::class.java).apply {
        action = ACTION_OPEN_PAYWALL
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    fun read(context: Context): Snapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Snapshot(
            consumed = prefs.getInt(KEY_CONSUMED, 0),
            goal = prefs.getInt(KEY_GOAL, 2300).coerceAtLeast(1),
            remaining = prefs.getInt(KEY_REMAINING, 2300),
            streak = prefs.getInt(KEY_STREAK, 0),
            premium = prefs.getBoolean(KEY_PREMIUM, false),
        )
    }

    data class Snapshot(
        val consumed: Int,
        val goal: Int,
        val remaining: Int,
        val streak: Int,
        val premium: Boolean,
    )

    const val ACTION_OPEN_PAYWALL = "com.kabi.sodium.tracker.action.OPEN_PAYWALL"
}
