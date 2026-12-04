package com.alive.appblocker

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {
    companion object {
        const val PREFS = "app_blocker_settings"
        const val KEY_BLOCKED = "blocked_apps"
        const val KEY_SCHEDULE_ENABLED = "schedule_enabled"
        const val KEY_START_MINUTE = "start_minute"
        const val KEY_END_MINUTE = "end_minute"
    }

    private val purple = Color.rgb(111, 66, 193)
    private val prefs by lazy { getSharedPreferences(PREFS, MODE_PRIVATE) }
    private lateinit var content: LinearLayout
    private var startMinute = 8 * 60
    private var endMinute = 15 * 60
    private var scheduleEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startMinute = prefs.getInt(KEY_START_MINUTE, 8 * 60)
        endMinute = prefs.getInt(KEY_END_MINUTE, 15 * 60)
        scheduleEnabled = prefs.getBoolean(KEY_SCHEDULE_ENABLED, false)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 28)
            setBackgroundColor(Color.rgb(18, 15, 29))
        }
        scroll.addView(content)
        setContentView(scroll)

        content.addView(label("APP BLOCKER", 27f, Color.WHITE, true))
        content.addView(label("Stay focused. Your games can wait.", 14f, Color.LTGRAY))
        content.addView(space(20))

        val scheduleTitle = label("Study schedule", 20f, Color.WHITE, true)
        content.addView(scheduleTitle)
        val scheduleCheck = CheckBox(this).apply {
            text = "Enable daily schedule"
            setTextColor(Color.WHITE)
            buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(190, 160, 255))
            isChecked = scheduleEnabled
            setOnCheckedChangeListener { _, checked ->
                scheduleEnabled = checked
                prefs.edit().putBoolean(KEY_SCHEDULE_ENABLED, checked).apply()
                updateScheduleText()
            }
        }
        content.addView(scheduleCheck)

        val times = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val startButton = button("Start: ${formatTime(startMinute)}") { pickTime(true) }
        val endButton = button("End: ${formatTime(endMinute)}") { pickTime(false) }
        startButton.tag = "start"
        endButton.tag = "end"
        times.addView(startButton, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 })
        times.addView(endButton, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(times)
        content.addView(label(scheduleDescription(), 12f, Color.LTGRAY).apply { tag = "schedule_description" })
        content.addView(space(24))

        content.addView(label("Blocked apps", 20f, Color.WHITE, true))
        content.addView(label("Turn on the apps you want redirected during your study time.", 13f, Color.LTGRAY))
        content.addView(space(8))

        val blocked = prefs.getStringSet(KEY_BLOCKED, emptySet())?.toMutableSet() ?: mutableSetOf()
        val apps = packageManager.getInstalledApplications(0)
            .filter { it.packageName != packageName && packageManager.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy { packageManager.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }

        if (apps.isEmpty()) content.addView(label("No launchable apps found.", 14f, Color.WHITE))
        for (app in apps) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(12, 5, 12, 5)
                setBackgroundColor(Color.rgb(34, 29, 49))
            }
            val name = packageManager.getApplicationLabel(app).toString()
            val check = CheckBox(this).apply {
                text = name
                setTextColor(Color.WHITE)
                textSize = 15f
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(190, 160, 255))
                isChecked = app.packageName in blocked
                setOnCheckedChangeListener { _, checked ->
                    val updated = (prefs.getStringSet(KEY_BLOCKED, emptySet()) ?: emptySet()).toMutableSet()
                    if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                    prefs.edit().putStringSet(KEY_BLOCKED, updated).apply()
                }
            }
            row.addView(check, LinearLayout.LayoutParams(-1, -2))
            val params = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 6 }
            content.addView(row, params)
        }

        content.addView(space(18))
        content.addView(button("Enable app detection") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        content.addView(label("In Accessibility settings, enable “App Blocker app detection”. You can disable it there whenever you want.", 12f, Color.LTGRAY))
        content.addView(space(12))
        content.addView(button("Refresh installed apps") { buildScreen() })
        content.addView(space(8))
        content.addView(label("Your block list and schedule are stored locally on this phone.", 12f, Color.LTGRAY))
    }

    private fun updateScheduleText() {
        content.findViewWithTag<View>("schedule_description")?.let {
            (it as? TextView)?.text = scheduleDescription()
        }
    }

    private fun scheduleDescription(): String =
        if (scheduleEnabled) "Selected apps are blocked daily from ${formatTime(startMinute)} to ${formatTime(endMinute)}."
        else "Schedule is off: selected apps are blocked whenever app detection is enabled."

    private fun pickTime(isStart: Boolean) {
        val value = if (isStart) startMinute else endMinute
        TimePickerDialog(this, { _, hour, minute ->
            val selected = hour * 60 + minute
            if (isStart) startMinute = selected else endMinute = selected
            prefs.edit()
                .putInt(KEY_START_MINUTE, startMinute)
                .putInt(KEY_END_MINUTE, endMinute)
                .apply()
            val start = content.findViewWithTag<Button>("start")
            val end = content.findViewWithTag<Button>("end")
            start?.text = "Start: ${formatTime(startMinute)}"
            end?.text = "End: ${formatTime(endMinute)}"
            updateScheduleText()
        }, value / 60, value % 60, false).show()
    }

    private fun formatTime(minutes: Int): String {
        val hour = minutes / 60
        val minute = minutes % 60
        val suffix = if (hour < 12) "AM" else "PM"
        val displayHour = when (hour % 12) { 0 -> 12; else -> hour % 12 }
        return String.format(Locale.getDefault(), "%d:%02d %s", displayHour, minute, suffix)
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 4, 0, 5)
        }

    private fun button(textValue: String, action: () -> Unit) =
        Button(this).apply {
            text = textValue
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(purple)
            setOnClickListener { action() }
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, height)
    }
}
