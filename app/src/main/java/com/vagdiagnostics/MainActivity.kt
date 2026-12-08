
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

    private val bg = Color.rgb(9, 14, 23)
    private val card = Color.rgb(22, 30, 43)
    private val accent = Color.rgb(0, 174, 239)
    private val white = Color.WHITE
    private val muted = Color.rgb(145, 158, 177)
    private val orange = Color.rgb(255, 184, 77)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
            setBackgroundColor(bg)
        }

        page.addView(label("VAG DIAGNOSTICS", 12f, accent, true))
        page.addView(space(5))
        page.addView(label("Vehicle dashboard", 28f, white, true))
        page.addView(space(18))

        addVehicleCard(page)

        page.addView(space(22))

        addSection(page, "01", "GENERAL DIAGNOSTICS",
            listOf(
                "Full vehicle scan" to "Scan all available control units",
                "Control units" to "Vehicle electronic modules",
                "Fault codes" to "Read stored diagnostic errors",
                "Clear fault codes" to "Clear eligible stored errors",
                "Scan history" to "Previously saved vehicle scans",
                "Vehicle information" to "Identification and ECU information"
            )
        )

        addSection(page, "02", "ENGINE & POWERTRAIN",
            listOf(
                "Live data" to "Real-time engine sensor values",
                "Engine diagnostics" to "Engine control unit",
                "Turbocharger" to "Boost pressure and turbo data",
                "DPF" to "Diesel particulate filter data",
                "EGR" to "Exhaust gas recirculation data",
                "AdBlue / SCR" to "Selective catalytic reduction",
                "Fuel system" to "Fuel pressure and injection data",
                "Temperature sensors" to "Engine and exhaust temperatures",
                "Lambda sensors" to "Oxygen sensor information",
                "Exhaust system" to "Exhaust-related measurements"
            )
        )

        addSection(page, "03", "ONECLICK FUNCTIONS",
            listOf(
                "Start / Stop" to "Available start-stop settings",
                "Auto Hold" to "Available Auto Hold settings",
                "Coming Home" to "Coming Home lighting",
                "Leaving Home" to "Leaving Home lighting",
                "Central locking" to "Locking and unlocking settings",
                "Windows" to "Window convenience settings",
                "Lighting" to "Exterior lighting options",
                "Dashboard" to "Instrument display options",
                "Mirrors" to "Mirror convenience settings",
                "Acoustic signals" to "Available warning sounds"
            )
        )

        addSection(page, "04", "CODING & ADAPTATIONS",
            listOf(
                "Control unit coding" to "Supported ECU coding",
                "Long coding" to "Long coding information",
                "Adaptations" to "Available adaptation channels",
                "Basic settings" to "Supported basic settings",
                "Gateway installation list" to "Installed control units",
                "Vehicle configuration" to "Vehicle equipment configuration"
            )
        )

        addSection(page, "05", "SERVICE FUNCTIONS",
            listOf(
                "Oil service reset" to "Oil maintenance information",
                "Inspection reset" to "Inspection interval",
                "Electronic parking brake" to "EPB service functions",
                "Brake system" to "Brake system information",
                "Battery registration" to "Battery adaptation information",
                "DPF service" to "Particulate filter service information",
                "Steering angle" to "Steering angle sensor",
                "Throttle adaptation" to "Throttle body information"
            )
        )

        addSection(page, "06", "VEHICLE MODULES",
            listOf(
                "Engine ECU" to "Engine control module",
                "Transmission" to "Gearbox control module",
                "ABS / ESP" to "Braking and stability system",
                "Airbag" to "Airbag control module",
                "Gateway" to "CAN Gateway",
                "Instrument cluster" to "Dashboard electronics",
                "Central electronics" to "Vehicle electrical system",
                "Climate control" to "Heating and air conditioning",
                "Infotainment" to "Multimedia system",
                "Parking assistance" to "Parking sensors and assistance",
                "Steering assistance" to "Steering electronics",
                "Comfort system" to "Comfort and convenience electronics"
            )
        )

        addSection(page, "07", "SMART HEALTH MONITOR",
            listOf(
                "Vehicle health" to "Overall vehicle status",
                "Battery monitoring" to "Battery voltage information",
                "Engine temperature" to "Temperature monitoring",
                "DPF monitoring" to "Available DPF measurements",
                "Fault monitoring" to "Stored diagnostic faults",
                "Maintenance tracking" to "Service information",
                "Live dashboard" to "Selected live sensor values"
            )
        )

        addSection(page, "08", "TOOLS & SETTINGS",
            listOf(
                "Bluetooth adapter" to "ELM327 connection settings",
                "Adapter information" to "Adapter identification",
                "Connection status" to "Communication status",
                "App settings" to "Application preferences",
                "About" to "VAG Diagnostics information"
            )
        )

        page.addView(space(18))

        val footer = panel()
        footer.setPadding(dp(16), dp(16), dp(16), dp(16))
        footer.addView(label(
            "VAG DIAGNOSTICS",
            13f, accent, true
        ))
        footer.addView(space(6))
        footer.addView(label(
            "Created by Renato",
            12f, muted, false
        ))
        footer.addView(space(8))
        footer.addView(label(
            "Diagnostic functions will be enabled after compatibility and safety checks.",
            11f, muted, false
        ))
        page.addView(footer)

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(page)
        }

        setContentView(scroll)
    }

    private fun addVehicleCard(parent: LinearLayout) {
        val box = panel()
        box.setPadding(dp(17), dp(17), dp(17), dp(17))

        box.addView(label("YOUR VEHICLE", 10f, muted, true))
        box.addView(space(8))
        box.addView(label("Audi A4 B9", 27f, white, true))
        box.addView(space(5))
        box.addView(label(
            "2017  •  2.0 TDI quattro  •  140 kW",
            12f, muted, false
        ))
        box.addView(space(18))

        val line = View(this).apply {
            setBackgroundColor(Color.rgb(45, 57, 73))
        }
        box.addView(line, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
        ))

        box.addView(space(14))

        val status = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        status.addView(label("●", 12f, orange, true))
        status.addView(label(
            "  Adapter not connected",
            13f, orange, true
        ))

        box.addView(status)
        box.addView(space(8))
        box.addView(label(
            "Vgate iCar Pro  •  Bluetooth 4.0",
            11f, muted, false
        ))

        parent.addView(box)
    }

    private fun addSection(
        parent: LinearLayout,
        number: String,
        title: String,
        items: List<Pair<String, String>>
    ) {
        parent.addView(space(20))

        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        heading.addView(label(
            number, 12f, accent, true
        ))

        val headingText = label(
            "  $title", 13f, white, true
        )
        heading.addView(headingText)

        parent.addView(heading)
        parent.addView(space(11))

        items.forEach { item ->
            val box = panel().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(13), dp(12), dp(13))
            }

            val marker = label("›", 25f, accent, true)
            marker.gravity = Gravity.CENTER

            box.addView(marker, LinearLayout.LayoutParams(dp(25), dp(42)))

            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            texts.addView(label(
                item.first, 14f, white, true
            ))

            texts.addView(space(3))

            texts.addView(label(
                item.second, 11f, muted, false
            ))

            box.addView(texts, LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ))

            box.addView(label(
                "SOON", 9f, muted, true
            ))

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = dp(7)

            parent.addView(box, params)
        }
    }

    private fun panel(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(card, 15)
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
