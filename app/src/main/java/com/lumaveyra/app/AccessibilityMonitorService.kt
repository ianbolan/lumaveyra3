package com.lumaveyra.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Privacy-first beta monitor. Records only the foreground app package name locally.
 * It does not retrieve window content, inspect text, interact with controls, or transmit data.
 */
class AccessibilityMonitorService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            getSharedPreferences("lumaveyra_beta", MODE_PRIVATE)
                .edit()
                .putString("last_app", packageName)
                .putLong("last_app_time", System.currentTimeMillis())
                .apply()
        }
    }

    override fun onInterrupt() = Unit
}
