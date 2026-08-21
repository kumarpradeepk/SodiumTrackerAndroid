package com.kabi.sodium.tracker

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import com.kabi.sodium.tracker.billing.BillingManager
import com.kabi.sodium.tracker.data.PinchRepository
import com.kabi.sodium.tracker.notifications.ReminderScheduler
import com.kabi.sodium.tracker.ui.PinchApp
import com.kabi.sodium.tracker.ui.PinchTheme
import com.kabi.sodium.tracker.widget.PinchWidgetSnapshot

class MainActivity : ComponentActivity() {
    val repository by lazy { PinchRepository(applicationContext) }
    val billing by lazy { BillingManager(applicationContext) }
    var openPaywallFromWidget by mutableStateOf(false)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openPaywallFromWidget = intent?.action == PinchWidgetSnapshot.ACTION_OPEN_PAYWALL
        enableEdgeToEdge()
        billing.start()
        refreshReminders()
        setContent {
            PinchTheme(repository.palette, repository.theme == "dark") {
                PinchApp(repository = repository, billing = billing, openPaywallFromWidget = openPaywallFromWidget)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        billing.refresh { PinchWidgetSnapshot.update(this, repository, billing.isPremium) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.action == PinchWidgetSnapshot.ACTION_OPEN_PAYWALL) {
            openPaywallFromWidget = true
        }
    }

    fun consumeWidgetPaywallRequest() {
        openPaywallFromWidget = false
    }

    override fun onDestroy() {
        billing.stop()
        super.onDestroy()
    }

    fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2401)
        }
    }

    fun refreshReminders() {
        ReminderScheduler.refresh(
            context = this,
            enabled = repository.notificationsEnabled,
            breakfast = repository.breakfastReminder,
            lunch = repository.lunchReminder,
            dinner = repository.dinnerReminder,
            remaining = repository.goal - repository.totalOn(System.currentTimeMillis()),
        )
    }
}
