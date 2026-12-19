package com.lumaveyra.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Privacy-first beta monitor. It observes only that the active window changed.
 * It deliberately does not retrieve window content, read text, or transmit data.
 */
class AccessibilityMonitorService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Context-aware recommendations will be added after user testing.
        // No screen contents are inspected in this beta.
    }

    override fun onInterrupt() = Unit
}
