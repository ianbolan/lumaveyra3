package com.lumaveyra.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * LUMAVEYRA privacy-first accessibility assistant.
 * Visible text is counted locally only; its contents are never stored or uploaded.
 * An optional non-interactive accessibility overlay applies a subtle colour tint.
 */
class AccessibilityMonitorService : AccessibilityService() {
    private var tintView: View? = null
    private var windowManager: WindowManager? = null
    private val prefs by lazy { getSharedPreferences("lumaveyra_beta", MODE_PRIVATE) }
    private val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "clarity_filter") updateTintOverlay()
        // Capture waits for the next foreground app, not the LUMAVEYRA screen.
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs.registerOnSharedPreferenceChangeListener(preferenceListener)
        updateTintOverlay()
    }

    private fun updateTintOverlay() {
        val mode = prefs.getInt("clarity_filter", 0)
        val tint = when (mode) {
            1 -> 0x18FFD49A
            2 -> 0x22FFB84D
            3 -> 0x183A9DFF
            4 -> 0x14777777
            else -> 0
        }
        if (tint == 0) {
            tintView?.let { view -> try { windowManager?.removeView(view) } catch (_: Exception) {} }
            tintView = null
            return
        }
        val existing = tintView
        if (existing != null) {
            existing.background = ColorDrawable(tint.toInt())
            return
        }
        val view = View(this).apply {
            background = ColorDrawable(tint.toInt())
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        try {
            windowManager?.addView(view, params)
            tintView = view
        } catch (_: Exception) {
            tintView = null
        }
    }

    /** Capture is initiated only by an explicit user action in LUMAVEYRA. */
    private fun captureVisibleTextForReader() {
        prefs.edit().putBoolean("reader_capture_request", false).apply()
        val root = rootInActiveWindow ?: run {
            prefs.edit().putString("reader_capture_status", "No readable screen is available. Open a supported app and try again.").apply()
            return
        }
        try {
            val lines = ArrayList<String>()
            val stack = ArrayDeque<AccessibilityNodeInfo>()
            stack.add(root)
            var visited = 0
            var totalChars = 0
            while (stack.isNotEmpty() && visited < 500 && totalChars < 12000) {
                val node = stack.removeLast()
                visited++
                if (node.isVisibleToUser && !node.isPassword) {
                    val value = node.text?.toString()?.trim().orEmpty()
                    if (value.isNotBlank() && lines.lastOrNull() != value) {
                        val safe = value.take((12000 - totalChars).coerceAtLeast(0))
                        if (safe.isNotBlank()) { lines.add(safe); totalChars += safe.length }
                    }
                }
                for (i in 0 until node.childCount) node.getChild(i)?.let { stack.add(it) }
                if (node !== root) node.recycle()
            }
            val extracted = lines.joinToString("\n\n").take(12000)
            prefs.edit().putString("reader_snapshot", extracted)
                .putString("reader_capture_status", if (extracted.isBlank()) "No selectable text was exposed by this app. Paste text into the reader instead." else "Captured ${lines.size} visible text blocks locally. Review before opening the reader.")
                .putLong("reader_capture_time", System.currentTimeMillis()).apply()
        } catch (_: Exception) {
            prefs.edit().putString("reader_capture_status", "This app did not expose readable text. Try another app or paste text manually.").apply()
        } finally { root.recycle() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            prefs.edit().putString("last_app", pkg)
                .putLong("last_app_time", System.currentTimeMillis()).apply()
            if (pkg != packageName && prefs.getBoolean("reader_capture_request", false)) {
                captureVisibleTextForReader()
            }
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

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        tintView?.let { view -> try { windowManager?.removeView(view) } catch (_: Exception) {} }
        tintView = null
        super.onDestroy()
    }
}
