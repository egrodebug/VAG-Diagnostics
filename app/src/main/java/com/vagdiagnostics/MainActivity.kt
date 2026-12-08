
package com.vagdiagnostics

import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 20)
            setBackgroundColor(Color.rgb(15, 25, 40))
        }

        val title = TextView(this).apply {
            text = "VAG DIAGNOSTICS"
            textSize = 27f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Professional vehicle diagnostics"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "\nADAPTER STATUS\nNot connected"
            textSize = 18f
            setTextColor(Color.rgb(255, 190, 70))
            gravity = Gravity.CENTER
            setPadding(12, 32, 12, 32)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)

        val sections = listOf(
            "FULL VEHICLE SCAN",
            "LIVE DATA",
            "DPF / EGR / ADBLUE",
            "ONECLICK FUNCTIONS",
            "CODING & ADAPTATIONS",
            "SERVICE FUNCTIONS",
            "SMART HEALTH MONITOR"
        )

        sections.forEach { section ->
            val item = TextView(this).apply {
                text = section
                textSize = 16f
                setTextColor(Color.WHITE)
                setPadding(16, 18, 16, 18)
                setBackgroundColor(Color.rgb(29, 48, 70))
            }

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 6, 0, 6)
            root.addView(item, params)
        }

        val footer = TextView(this).apply {
            text = "Created by Renato"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.END
            setPadding(0, 20, 0, 0)
        }

        root.addView(
            footer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }
}
