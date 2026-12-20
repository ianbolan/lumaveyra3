package com.lumaveyra.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * LUMAVEYRA beta accessibility observer.
 * Inspects supported visible text nodes locally only. It never stores node text,
 * sends screen contents to the backend, or interacts with other apps.
 */
class AccessibilityMonitorService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val prefs = getSharedPreferences("lumaveyra_beta", MODE_PRIVATE)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            prefs.edit().putString("last_app", pkg)
                .putLong("last_app_time", System.currentTimeMillis()).apply()
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val root = rootInActiveWindow ?: return
            try {
                var visibleTextNodes = 0
                val stack = ArrayDeque<AccessibilityNodeInfo>()
                stack.add(root)
                var visited = 0
                while (stack.isNotEmpty() && visited < 180) {
                    val node = stack.removeLast()
                    visited++
                    if (!node.isPassword && node.isVisibleToUser &&
                        (!node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank())) {
                        visibleTextNodes++
                    }
                    for (i in 0 until node.childCount) {
                        node.getChild(i)?.let { stack.add(it) }
                    }
                }
                prefs.edit().putInt("visible_text_nodes", visibleTextNodes)
                    .putLong("text_scan_time", System.currentTimeMillis()).apply()
            } catch (_: Exception) {
                // Some apps expose incomplete or protected accessibility trees.
            } finally {
                root.recycle()
            }
        }
    }

    override fun onInterrupt() = Unit
}
