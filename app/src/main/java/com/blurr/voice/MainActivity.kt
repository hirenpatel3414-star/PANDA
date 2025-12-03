package com.blurr.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils.SimpleStringSplitter
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusTextView: TextView
    private lateinit var actionButton: Button
    private lateinit var goalEditText: EditText
    private lateinit var saveGoalButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusTextView = findViewById(R.id.statusTextView)
        actionButton = findViewById(R.id.actionButton)
        goalEditText = findViewById(R.id.goalEditText)
        saveGoalButton = findViewById(R.id.saveGoalButton)

        // Load saved goal
        val prefs = getSharedPreferences("PandaPrefs", Context.MODE_PRIVATE)
        val savedGoal = prefs.getString("user_goal", "")
        goalEditText.setText(savedGoal)

        saveGoalButton.setOnClickListener {
            val goal = goalEditText.text.toString()
            prefs.edit().putString("user_goal", goal).apply()
            Toast.makeText(this, "Goal Saved", Toast.LENGTH_SHORT).show()
        }

        updateUI()

        actionButton.setOnClickListener {
            if (!isAccessibilityServiceEnabled()) {
                // Open Accessibility Settings
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
                Toast.makeText(this, "Find 'Panda Agent' and enable it.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Service is already enabled!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    private fun updateUI() {
        if (isAccessibilityServiceEnabled()) {
            statusTextView.text = getString(R.string.service_enabled)
            actionButton.text = "Service Running"
            actionButton.isEnabled = false
        } else {
            statusTextView.text = getString(R.string.service_not_enabled)
            actionButton.text = getString(R.string.grant_access)
            actionButton.isEnabled = true
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = ComponentName(this, PandaAccessibilityService::class.java)

        val enabledServicesSetting = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)

        while (colonSplitter.hasNext()) {
            val componentNameString = colonSplitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponentName) {
                return true
            }
        }
        return false
    }
}
