
package com.vagdiagnostics

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val bg = Color.rgb(10, 15, 24)
    private val card = Color.rgb(22, 30, 43)
    private val muted = Color.rgb(145, 158, 177)
    private val accent = Color.rgb(0, 174, 239)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(24))
            setBackgroundColor(bg)
        }

        page.addView(label("VAG DIAGNOSTICS", 12f, accent, true))
        page.addView(space(6))
        page.addView(label("Vehicle dashboard", 27f, Color.WHITE, true))
        page.addView(space(20))

        val vehicle = panel()
        vehicle.setPadding(dp(18), dp(18), dp(18), dp(18))

        vehicle.addView(label("YOUR VEHICLE", 11f, muted, true))
        vehicle.addView(space(8))
        vehicle.addView(label("Audi A4 B9", 26f, Color.WHITE, true))
        vehicle.addView(space(5))
        vehicle.addView(label(
            "2017  •  2.0 TDI quattro  •  140 kW",
            13f, muted, false
        ))
        vehicle.addView(space(20))

        val status = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        status.addView(label("●", 13f, Color.rgb(255, 184, 77), true))
        status.addView(label(
            "  Adapter not connected",
            14f, Color.rgb(255, 199, 110), true
        ))

        vehicle.addView(status)
        page.addView(vehicle)

        page.addView(space(24))
        page.addView(label("DIAGNOSTICS", 12f, muted, true))
        page.addView(space(12))

        addFeatureRow(page,
            "⌕", "Full vehicle scan", "Scan control units",
            "⌁", "Live data", "View sensor values"
        )

        addFeatureRow(page,
            "⚙", "Engine & DPF", "Engine information",
            "▤", "Fault codes", "Read stored errors"
        )

        addFeatureRow(page,
            "◷", "Service", "Maintenance information",
            "▦", "Control units", "Vehicle modules"
        )

        page.addView(space(15))

        val info = panel()
        info.setPadding(dp(15), dp(14), dp(15), dp(14))
        info.addView(label(
            "SYSTEM STATUS",
            11f, accent, true
        ))
        info.addView(space(6))
        info.addView(label(
            "Bluetooth and diagnostic functions are not active yet.",
            12f, muted, false
        ))
        page.addView(info)

        page.addView(space(24))
        page.addView(label(
            "Created by Renato",
            11f, muted, false
        ).apply {
            gravity = Gravity.CENTER
        })

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(page)
        }

        setContentView(scroll)
    }

    private fun addFeatureRow(
        parent: LinearLayout,
        icon1: String,
        title1: String,
        sub1: String,
        icon2: String,
        title2: String,
        sub2: String
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        row.addView(
            featureCard(icon1, title1, sub1),
            LinearLayout.LayoutParams(0, dp(120), 1f)
        )

        row.addView(
            View(this),
            LinearLayout.LayoutParams(dp(10), 1)
        )

        row.addView(
            featureCard(icon2, title2, sub2),
            LinearLayout.LayoutParams(0, dp(120), 1f)
        )

        parent.addView(row)
        parent.addView(space(10))
    }

    private fun featureCard(
        icon: String,
        title: String,
        subtitle: String
    ): LinearLayout {
        return panel().apply {
            setPadding(dp(13), dp(13), dp(10), dp(10))

            addView(label(icon, 23f, accent, true))
            addView(space(6))
            addView(label(title, 14f, Color.WHITE, true))
            addView(space(3))
            addView(label(subtitle, 11f, muted, false))
        }
    }

    private fun panel(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(card, 16)
        }
    }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) {
                setTypeface(typeface, Typeface.BOLD)
            }
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1, dp(height)
            )
        }
    }

    private fun rounded(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
