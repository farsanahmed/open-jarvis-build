package com.openjarvis.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.delay

class JarvisAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_CLICKED or
                AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_FOCUSED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED or
                AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY
            notificationTimeout = 100
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Actions query the active window directly; no stale event snapshot is retained.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun openAppByPackage(packageName: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { startActivity(intent) }.isSuccess
    }

    fun openAppByLabel(label: String): Boolean {
        val apps = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER),
            0
        )
        val normalized = label.trim().lowercase()
        val match = apps.firstOrNull { resolve ->
            val appLabel = resolve.loadLabel(packageManager).toString().lowercase()
            appLabel == normalized || appLabel.contains(normalized) || normalized.contains(appLabel)
        } ?: return false
        return openAppByPackage(match.activityInfo.packageName)
    }

    fun tapByText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findNodeByText(root, text)
        val result = node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
        node?.recycle()
        root.recycle()
        return result
    }

    fun longPress(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findNodeByText(root, text)
        val bounds = android.graphics.Rect().also { node?.getBoundsInScreen(it) }
        val handled = node?.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK) == true
        node?.recycle()
        root.recycle()
        if (handled) return true
        return if (!bounds.isEmpty) tapByCoords(bounds.centerX(), bounds.centerY(), 800L) else false
    }

    fun tapByCoords(x: Int, y: Int, durationMs: Long = 80L): Boolean {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs.coerceAtLeast(50L)))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun typeText(text: String): Boolean = setFocusedText(text)

    fun clearText(text: String): Boolean {
        if (!setFocusedText("")) return false
        return setFocusedText(text)
    }

    private fun setFocusedText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        val result = focused?.performAction(
            AccessibilityNodeInfo.ACTION_SET_TEXT,
            android.os.Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            }
        ) == true
        focused?.recycle()
        root.recycle()
        return result
    }

    fun scroll(direction: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val scrollable = findScrollable(root)
        val action = if (direction.equals("up", true)) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        val handled = scrollable?.performAction(action) == true
        scrollable?.recycle()
        root.recycle()
        return if (handled) true else swipe(direction, "medium")
    }

    fun swipe(direction: String, distance: String = "medium"): Boolean {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat()
        val height = metrics.heightPixels.toFloat()
        val fraction = when (distance.lowercase()) {
            "short" -> 0.2f
            "long" -> 0.65f
            else -> 0.4f
        }
        val centerX = width / 2
        val centerY = height / 2
        val dx = width * fraction
        val dy = height * fraction
        val (startX, startY, endX, endY) = when (direction.lowercase()) {
            "up" -> arrayOf(centerX, centerY + dy / 2, centerX, centerY - dy / 2)
            "down" -> arrayOf(centerX, centerY - dy / 2, centerX, centerY + dy / 2)
            "left" -> arrayOf(centerX + dx / 2, centerY, centerX - dx / 2, centerY)
            "right" -> arrayOf(centerX - dx / 2, centerY, centerX + dx / 2, centerY)
            else -> return false
        }
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 350L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    suspend fun waitForText(text: String, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs.coerceIn(100L, 30_000L)
        while (System.currentTimeMillis() < deadline) {
            if (ScreenReader(this).extractAllText().contains(text, ignoreCase = true)) return true
            delay(250)
        }
        return false
    }

    fun pressBack() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun pressHome() = performGlobalAction(GLOBAL_ACTION_HOME)
    fun pressRecents() = performGlobalAction(GLOBAL_ACTION_RECENTS)

    private fun findNodeByText(root: AccessibilityNodeInfo, text: String): AccessibilityNodeInfo? {
        val normalized = text.lowercase()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val matches = node.text?.toString()?.lowercase()?.contains(normalized) == true ||
                node.contentDescription?.toString()?.lowercase()?.contains(normalized) == true
            if (matches && node.isVisibleToUser) {
                if (node.isClickable || node.isLongClickable) return node
                var parent = node.parent
                node.recycle()
                while (parent != null) {
                    if (parent.isClickable || parent.isLongClickable) return parent
                    val next = parent.parent
                    parent.recycle()
                    parent = next
                }
                return null
            }
            for (index in 0 until node.childCount) node.getChild(index)?.let(queue::add)
            node.recycle()
        }
        return null
    }

    private fun findScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isScrollable && node.isVisibleToUser) return node
            for (index in 0 until node.childCount) node.getChild(index)?.let(queue::add)
            node.recycle()
        }
        return null
    }

    companion object {
        var instance: JarvisAccessibilityService? = null
            private set
    }
}
