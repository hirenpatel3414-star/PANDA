package com.blurr.voice

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PandaAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val brain = Brain(this)
    private var lastAnalysisTime = 0L
    private val ANALYSIS_INTERVAL = 2000L // 2 seconds

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Panda Accessibility Service Connected")
        // Initialize brain or other components
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // This is where we capture screen events.
        // For a full agent, we would parse the event and the node hierarchy here.
        // To avoid performance issues, we might filter events or throttle processing.

        event?.let {
            if (it.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                it.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                 // Trigger the brain to analyze the screen
                 analyzeScreen()
            }
        }
    }

    private fun analyzeScreen() {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastAnalysisTime < ANALYSIS_INTERVAL) {
            return
        }
        lastAnalysisTime = currentTime

        // Get the root node of the active window
        val rootNode = rootInActiveWindow ?: return

        // Retrieve the user goal from SharedPreferences
        val prefs = getSharedPreferences("PandaPrefs", Context.MODE_PRIVATE)
        val userGoal = prefs.getString("user_goal", "") ?: ""

        if (userGoal.isEmpty()) {
            Log.d(TAG, "No user goal set. Skipping analysis.")
            return
        }

        serviceScope.launch(Dispatchers.IO) {
            try {
                val hierarchy = traverseNode(rootNode)
                // Send hierarchy to Brain for processing
                brain.process(hierarchy, userGoal)
                Log.d(TAG, "Screen Hierarchy captured: ${hierarchy.take(100)}...")
            } finally {
                rootNode.recycle()
            }
        }
    }

    private fun traverseNode(node: AccessibilityNodeInfo, depth: Int = 0): String {
        val sb = StringBuilder()
        val indent = " ".repeat(depth * 2)
        sb.append("$indent${node.className} (text: ${node.text}, id: ${node.viewIdResourceName})\n")

        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            if (child != null) {
                sb.append(traverseNode(child, depth + 1))
                child.recycle()
            }
        }
        return sb.toString()
    }

    override fun onInterrupt() {
        Log.d(TAG, "Panda Service Interrupted")
    }

    // Actions that the Brain can request
    fun performTap(x: Float, y: Float) {
        val path = Path()
        path.moveTo(x, y)
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
    }

    fun performSwipe(startX: Float, startY: Float, endX: Float, endY: Float, duration: Long = 300) {
        val path = Path()
        path.moveTo(startX, startY)
        path.lineTo(endX, endY)
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration))
            .build()
        dispatchGesture(gesture, null, null)
    }

    fun performGlobalBack() {
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun performHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    companion object {
        const val TAG = "PandaService"
    }
}
