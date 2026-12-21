package com.lumaveyra.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.util.TypedValue

/**
 * LUMAVEYRA accessibility assistant.
 * Live enhanced text is extracted from supported accessibility nodes and re-rendered
 * locally in a touchable overlay panel. Original app content is never uploaded.
 */
class AccessibilityMonitorService : AccessibilityService() {
    private var tintView: View? = null
    private var livePanel: View? = null
    private var liveTextView: TextView? = null
    private var windowManager: WindowManager? = null
    private val prefs by lazy { getSharedPreferences("lumaveyra_beta", MODE_PRIVATE) }
    private val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "clarity_filter") updateTintOverlay()
        if (key == "live_text_overlay") {
            if (prefs.getBoolean("live_text_overlay", false)) refreshLiveTextOverlay()
            else removeLiveTextOverlay()
        }
        if (key == "ai_text_enhancement" || key == "ai_text_enhancement_strength") refreshLiveTextOverlay()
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
            existing.background = android.graphics.drawable.ColorDrawable(tint.toInt())
            return
        }
        val view = View(this).apply {
            background = android.graphics.drawable.ColorDrawable(tint.toInt())
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        try { windowManager?.addView(view, params); tintView = view } catch (_: Exception) { tintView = null }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun removeLiveTextOverlay() {
        livePanel?.let { try { windowManager?.removeView(it) } catch (_: Exception) {} }
        livePanel = null
        liveTextView = null
    }

    private fun ensureLiveTextOverlay() {
        if (livePanel != null) return
        val title = TextView(this).apply {
            text = "LUMAVEYRA  •  AI LIVE TEXT"
            setTextColor(Color.rgb(0, 217, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(14), dp(12), dp(8), dp(6))
        }
        val body = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setPadding(dp(14), dp(6), dp(14), dp(16))
            setLineSpacing(dp(7).toFloat(), 1.08f)
            setTextIsSelectable(true)
        }
        liveTextView = body
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(body, FrameLayout.LayoutParams(-1, -2))
        }
        val close = Button(this).apply {
            text = "Hide"
            setOnClickListener {
                prefs.edit().putBoolean("live_text_overlay", false).apply()
                removeLiveTextOverlay()
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title, LinearLayout.LayoutParams(0, -2, 1f))
            addView(close, LinearLayout.LayoutParams(-2, -2))
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(0xF20A1728.toInt())
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), 0xFF00D9FF.toInt())
            }
            addView(header, LinearLayout.LayoutParams(-1, -2))
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.43f).toInt(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = 0
            y = dp(8)
        }
        try {
            windowManager?.addView(container, params)
            livePanel = container
        } catch (_: Exception) {
            livePanel = null
            liveTextView = null
        }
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
                        if (safe.isNotBlank()) { lines.add(safe); chars += safe.length }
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

    private fun refreshLiveTextOverlay() {
        if (!prefs.getBoolean("live_text_overlay", false) ||
            !prefs.getBoolean("ai_text_enhancement", true)) return
        val root = rootInActiveWindow ?: return
        val extracted = try { collectVisibleText(root) } catch (_: Exception) { "" }
        finally { root.recycle() }
        if (extracted.isBlank()) return
        ensureLiveTextOverlay()
        val strength = prefs.getInt("ai_text_enhancement_strength", 70).coerceIn(0, 100)
        liveTextView?.apply {
            text = extracted
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f + (strength * 0.06f))
            setTypeface(typeface, if (strength >= 35) Typeface.BOLD else Typeface.NORMAL)
            letterSpacing = 0.015f + strength / 10000f
        }
    }

    /** Explicit capture for the separate adapted reader remains available. */
    private fun captureVisibleTextForReader() {
        prefs.edit().putBoolean("reader_capture_request", false).apply()
        val root = rootInActiveWindow ?: run {
            prefs.edit().putString("reader_capture_status", "No readable screen is available. Open a supported app and try again.").apply()
            return
        }
        val extracted = try { collectVisibleText(root) } catch (_: Exception) { "" } finally { root.recycle() }
        prefs.edit().putString("reader_snapshot", extracted)
            .putString("reader_capture_status", if (extracted.isBlank()) "No selectable text was exposed by this app. Paste text into the reader instead." else "Captured visible text locally. Review before opening the reader.")
            .putLong("reader_capture_time", System.currentTimeMillis()).apply()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!prefs.getBoolean("accessibility_disclosure_accepted", false)) return
        val pkg = event?.packageName?.toString() ?: return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            prefs.edit().putString("last_app", pkg).putLong("last_app_time", System.currentTimeMillis()).apply()
            if (pkg != packageName && prefs.getBoolean("reader_capture_request", false)) captureVisibleTextForReader()
            if (pkg != packageName && prefs.getBoolean("live_text_overlay", false)) refreshLiveTextOverlay()
            if (pkg == packageName) removeLiveTextOverlay()
        }
        if (pkg != packageName && (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)) {
            val root = rootInActiveWindow ?: return
            try {
                var visibleTextNodes = 0
                val stack = ArrayDeque<AccessibilityNodeInfo>()
                stack.add(root)
                var visited = 0
                while (stack.isNotEmpty() && visited < 180) {
                    val node = stack.removeLast()
                    visited++
                    try {
                        if (!node.isPassword && node.isVisibleToUser &&
                            (!node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank())) visibleTextNodes++
                        for (i in 0 until node.childCount) node.getChild(i)?.let { stack.add(it) }
                    } finally { if (node !== root) node.recycle() }
                }
                prefs.edit().putInt("visible_text_nodes", visibleTextNodes).putLong("text_scan_time", System.currentTimeMillis()).apply()
            } catch (_: Exception) {
                // Some apps expose incomplete or protected accessibility trees.
            } finally { root.recycle() }
            if (prefs.getBoolean("live_text_overlay", false)) refreshLiveTextOverlay()
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        tintView?.let { try { windowManager?.removeView(it) } catch (_: Exception) {} }
        removeLiveTextOverlay()
        tintView = null
        super.onDestroy()
    }
}