package com.alive.appblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.util.Calendar

class BlockAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (packageName == this.packageName || packageName == "com.whatsapp") return

        val prefs = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE)
        val blocked = prefs.getStringSet(MainActivity.KEY_BLOCKED, emptySet()) ?: emptySet()
        if (packageName !in blocked || !isBlockingTime(prefs)) return

        val whatsapp = packageManager.getLaunchIntentForPackage("com.whatsapp")
        val destination = whatsapp ?: packageManager.getLaunchIntentForPackage(this.packageName)
        destination?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (destination != null) startActivity(destination)
    }

    private fun isBlockingTime(prefs: android.content.SharedPreferences): Boolean {
        if (!prefs.getBoolean(MainActivity.KEY_SCHEDULE_ENABLED, false)) return true

        val start = prefs.getInt(MainActivity.KEY_START_MINUTE, 8 * 60)
        val end = prefs.getInt(MainActivity.KEY_END_MINUTE, 15 * 60)
        val now = Calendar.getInstance()
        val current = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        return if (start == end) {
            true
        } else if (start < end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }

    override fun onInterrupt() = Unit
}
