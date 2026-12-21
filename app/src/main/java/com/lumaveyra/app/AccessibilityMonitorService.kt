package com.lumaveyra.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Quiet LUMAVEYRA reading-support service.
 *
 * No floating panels, tint windows, or automatic screen scanning are used.
 * Text is collected locally only after the user explicitly requests a Reader capture.
 */
class AccessibilityMonitorService : AccessibilityService() {
    private val prefs by lazy { getSharedPreferences("lumaveyra_beta", MODE_PRIVATE) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Disable legacy beta overlays so an earlier preference cannot recreate them.
        prefs.edit()
            .putBoolean("live_text_overlay", false)
            .putInt("clarity_filter", 0)
            .apply()
    }

    private fun collectVisibleText(root: AccessibilityNodeInfo): String {
        val lines = ArrayList<String>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var visited = 0
        var chars = 0
        while (stack.isNotEmpty() && visited < 500 && chars < 14000) {
            val node = stack.removeLast()
            visited++
            try {
                if (node.isVisibleToUser && !node.isPassword) {
                    val value = (node.text?.toString() ?: node.contentDescription?.toString()).orEmpty().trim()
                    if (value.isNotBlank() && lines.lastOrNull() != value) {
                        val safe = value.take((14000 - chars).coerceAtLeast(0))
                        if (safe.isNotBlank()) {
                            lines.add(safe)
                            chars += safe.length
                        }
                    }
                }
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { stack.add(it) }
                }
            } finally {
                if (node !== root) node.recycle()
            }
        }
        return lines.joinToString("\n\n").take(14000)
    }

    private fun captureVisibleTextForReader() {
        prefs.edit().putBoolean("reader_capture_request", false).apply()
        val root = rootInActiveWindow ?: run {
            prefs.edit().putString(
                "reader_capture_status",
                "No readable screen is available. Open a supported app and try again."
            ).apply()
            return
        }
        val extracted = try {
            collectVisibleText(root)
        } catch (_: Exception) {
            ""
        } finally {
            root.recycle()
        }
        prefs.edit()
            .putString("reader_snapshot", extracted)
            .putString(
                "reader_capture_status",
                if (extracted.isBlank())
                    "No selectable text was exposed by this app. Paste text into the reader instead."
                else
                    "Captured visible text locally. Review before opening the reader."
            )
            .putLong("reader_capture_time", System.currentTimeMillis())
            .apply()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!prefs.getBoolean("accessibility_disclosure_accepted", false)) return
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != packageName && prefs.getBoolean("reader_capture_request", false) &&
            (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
             event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED)) {
            captureVisibleTextForReader()
        }
    }

    override fun onInterrupt() = Unit
}
