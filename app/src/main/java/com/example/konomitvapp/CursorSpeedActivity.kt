// CursorSpeedActivity.kt
package com.example.konomitvapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.preference.PreferenceManager

class CursorSpeedActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val currentSpeed = prefs.getFloat("cursor_speed", 20f)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = 32
            setPadding(padding, padding, padding, padding)
        }

        val speedInput = EditText(this).apply {
            hint = "カーソル速度（例: 20）"
            setText(currentSpeed.toString())
        }

        val saveButton = Button(this).apply {
            text = "保存して戻る"
            setOnClickListener {
                val newSpeed = speedInput.text.toString().toFloatOrNull()
                if (newSpeed != null) {
                    prefs.edit { putFloat("cursor_speed", newSpeed) }
                }
                finish()
            }
        }

        layout.addView(speedInput)
        layout.addView(saveButton)
        setContentView(layout)
    }
}
