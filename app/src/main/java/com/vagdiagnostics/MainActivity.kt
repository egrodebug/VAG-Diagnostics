
package com.vagdiagnostics

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private val bg = Color.rgb(9, 14, 23)
    private val card = Color.rgb(22, 30, 43)
    private val accent = Color.rgb(0, 174, 239)
    private val white = Color.WHITE
    private val muted = Color.rgb(145, 158, 177)
    private val green = Color.rgb(65, 210, 135)
    private val orange = Color.rgb(255, 184, 77)

    private val sppUuid =
        UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var bluetoothSocket: BluetoothSocket? = null
    private var elmClient: Elm327Client? = null
    private var connecting = false
    private var busy = false

    private lateinit var connectionStatus: TextView
    private lateinit var adapterInfo: TextView
    private lateinit var protocolInfo: TextView
    private lateinit var voltageInfo: TextView
    private lateinit var outputInfo: TextView
    private lateinit var connectButton: Button
    private lateinit var actionContainer: LinearLayout

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) connectAdapter()
            else setStatus("Bluetooth dozvola nije odobrena", orange)
        }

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
        page.addView(space(16))
        addConnectionDetails(page)
        page.addView(space(16))
        addDiagnosticsPanel(page)
        addFeatureSections(page)

        val footer = panel().apply {
            setPadding(dp(16), dp(15), dp(16), dp(15))
        }

        footer.addView(label("VAG DIAGNOSTICS", 12f, accent, true))
        footer.addView(space(5))
        footer.addView(label("Created by Renato", 12f, muted, false))
        footer.addView(space(5))
        footer.addView(label(
            "Napredne VAG funkcije zahtijevaju dodatnu komunikaciju s ECU modulima.",
            10f, muted, false
        ))

        page.addView(space(18))
        page.addView(footer)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(page)
        }

        setContentView(scroll)
        refreshActionAvailability()
    }

    private fun addVehicleCard(parent: LinearLayout) {
        val box = panel().apply {
            setPadding(dp(17), dp(17), dp(17), dp(17))
        }

        box.addView(label("YOUR VEHICLE", 10f, muted, true))
        box.addView(space(8))
        box.addView(label("Audi A4 B9", 27f, white, true))
        box.addView(space(5))
        box.addView(label(
            "2017  •  2.0 TDI quattro  •  140 kW",
            12f, muted, false
        ))
        box.addView(space(15))

        connectionStatus =
            label("●  Adapter nije povezan", 13f, orange, true)

        box.addView(connectionStatus)
        box.addView(space(12))

        connectButton = Button(this).apply {
            text = "POVEŽI ADAPTER"
            isAllCaps = false
            textSize = 14f
            setTextColor(white)
            background = rounded(accent, 12)

            setOnClickListener {
                if (bluetoothSocket?.isConnected == true) {
                    disconnectAdapter()
                } else {
                    connectAdapter()
                }
            }
        }

        box.addView(connectButton, matchWidth())
        box.addView(space(7))
        box.addView(label(
            "Vgate iCar Pro  •  Android-Vlink",
            10f, muted, false
        ))

        parent.addView(box)
    }

    private fun addConnectionDetails(parent: LinearLayout) {
        val box = panel().apply {
            setPadding(dp(15), dp(14), dp(15), dp(14))
        }

        box.addView(label("ADAPTER INFORMATION", 11f, accent, true))
        box.addView(space(9))

        adapterInfo = label("Verzija: —", 12f, white, false)
        protocolInfo = label("Protokol: —", 12f, white, false)
        voltageInfo = label("Napon: —", 12f, white, false)

        box.addView(adapterInfo)
        box.addView(space(6))
        box.addView(protocolInfo)
        box.addView(space(6))
        box.addView(voltageInfo)

        parent.addView(box)
    }

    private fun addDiagnosticsPanel(parent: LinearLayout) {
        val box = panel().apply {
            setPadding(dp(15), dp(15), dp(15), dp(15))
        }

        box.addView(label("OBD-II DIAGNOSTICS", 13f, accent, true))
        box.addView(space(5))
        box.addView(label(
            "Osnovne funkcije standardnog OBD-II protokola",
            10f, muted, false
        ))
        box.addView(space(12))

        actionContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        box.addView(actionContainer)

        addActionButton("PROČITAJ SPREMLJENE GREŠKE") {
            runElmAction("Čitanje spremljenih grešaka...") {
                it.storedFaultCodes()
            }
        }

        addActionButton("PROČITAJ PRIVREMENE GREŠKE") {
            runElmAction("Čitanje privremenih grešaka...") {
                it.pendingFaultCodes()
            }
        }

        addActionButton("PROČITAJ TRAJNE GREŠKE") {
            runElmAction("Čitanje trajnih grešaka...") {
                it.permanentFaultCodes()
            }
        }

        addActionButton("PODACI MOTORA UŽIVO") {
            readLiveData()
        }

        addActionButton("IDENTIFIKACIJA VIN") {
            runElmAction("Čitanje VIN-a...") {
                it.vin()
            }
        }

        addActionButton("OBRIŠI OBD-II GREŠKE") {
            confirmClearCodes()
        }

        box.addView(space(12))
        box.addView(label("REZULTAT", 10f, muted, true))
        box.addView(space(6))

        outputInfo = label(
            "Poveži adapter za početak dijagnostike.",
            11f, white, false
        ).apply {
            setPadding(dp(11), dp(11), dp(11), dp(11))
            background = rounded(Color.rgb(13, 20, 31), 9)
        }

        box.addView(outputInfo, matchWidth())
        parent.addView(box)
    }

    private fun addActionButton(
        title: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = title
            isAllCaps = false
            textSize = 11f
            setTextColor(white)
            background = rounded(Color.rgb(39, 54, 72), 9)
            setOnClickListener { action() }
        }

        val params = matchWidth()
        params.bottomMargin = dp(6)
        actionContainer.addView(button, params)
    }

    private fun addFeatureSections(parent: LinearLayout) {
        addSection(parent, "01", "GENERAL DIAGNOSTICS", listOf(
            "Full vehicle scan" to "Skeniranje dostupnih upravljačkih jedinica",
            "Control units" to "Elektronički moduli vozila",
            "Fault codes" to "OBD-II greške motora",
            "Vehicle information" to "Identifikacija vozila i ECU-a"
        ))

        addSection(parent, "02", "ENGINE & POWERTRAIN", listOf(
            "Live data" to "Podaci senzora u stvarnom vremenu",
            "Turbocharger" to "Tlak prednabijanja, ako je podržan",
            "DPF" to "Dostupni podaci filtra čestica",
            "EGR" to "Dostupni podaci EGR sustava",
            "Fuel system" to "Podaci sustava goriva"
        ))

        addSection(parent, "03", "ONECLICK FUNCTIONS", listOf(
            "Start / Stop" to "Kodiranje nakon implementacije VAG komunikacije",
            "Coming Home / Leaving Home" to "Kodiranje nakon implementacije VAG komunikacije",
            "Central locking" to "Kodiranje nakon implementacije VAG komunikacije",
            "Windows / Mirrors / Lighting" to "Kodiranje nakon implementacije VAG komunikacije"
        ))

        addSection(parent, "04", "CODING & ADAPTATIONS", listOf(
            "Control unit coding" to "Potrebna je podržana VAG komunikacija",
            "Long coding" to "Potrebna je podržana VAG komunikacija",
            "Adaptations" to "Potrebna je podržana VAG komunikacija",
            "Basic settings" to "Potrebna je podržana VAG komunikacija"
        ))

        addSection(parent, "05", "SERVICE FUNCTIONS", listOf(
            "Oil service reset" to "Potrebna je provjera podrške ECU-a",
            "Inspection reset" to "Potrebna je provjera podrške ECU-a",
            "EPB / DPF service" to "Napredne servisne funkcije nisu aktivne",
            "Battery registration" to "Napredna VAG funkcija nije aktivna"
        ))

        addSection(parent, "06", "VEHICLE MODULES", listOf(
            "Engine ECU" to "Motorna upravljačka jedinica",
            "Transmission" to "Mjenjač",
            "ABS / ESP" to "Kočnice i stabilnost",
            "Airbag / Gateway" to "Sigurnosni i komunikacijski moduli",
            "Infotainment / Climate" to "Multimedija i klima"
        ))

        addSection(parent, "07", "SMART HEALTH MONITOR", listOf(
            "Vehicle health" to "Pregled dostupnih OBD-II podataka",
            "Battery monitoring" to "Napon koji prijavljuje adapter",
            "Engine temperature" to "Temperatura rashladne tekućine",
            "Fault monitoring" to "Spremljene i privremene OBD-II greške"
        ))

        addSection(parent, "08", "TOOLS & SETTINGS", listOf(
            "Bluetooth adapter" to "Vgate iCar Pro",
            "Adapter information" to "Verzija, protokol i napon",
            "About" to "VAG Diagnostics — Created by Renato"
        ))
    }

    private fun addSection(
        parent: LinearLayout,
        number: String,
        title: String,
        items: List<Pair<String, String>>
    ) {
        parent.addView(space(18))

        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        heading.addView(label(number, 12f, accent, true))
        heading.addView(label("  $title", 13f, white, true))

        parent.addView(heading)
        parent.addView(space(9))

        items.forEach { item ->
            val box = panel().apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(12), dp(12), dp(12))
            }

            box.addView(
                label("›", 23f, accent, true),
                LinearLayout.LayoutParams(dp(24), dp(38))
            )

            val textColumn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            textColumn.addView(label(item.first, 13f, white, true))
            textColumn.addView(space(3))
            textColumn.addView(label(item.second, 10f, muted, false))

            box.addView(
                textColumn,
                LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            box.addView(label("INFO", 9f, muted, true))

            val params = matchWidth()
            params.bottomMargin = dp(6)
            parent.addView(box, params)
        }
    }

    private fun connectAdapter() {
        if (connecting || busy) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(
                Manifest.permission.BLUETOOTH_CONNECT
            )
            return
        }

        try {
            val manager = getSystemService(BluetoothManager::class.java)
            val adapter: BluetoothAdapter? = manager?.adapter

            if (adapter == null) {
                setStatus("Telefon ne podržava Bluetooth", orange)
                return
            }

            if (!adapter.isEnabled) {
                setStatus("Uključi Bluetooth na telefonu", orange)
                startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                )
                return
            }

            val devices = adapter.bondedDevices.filter { device ->
                val name = device.name?.lowercase() ?: ""
                name.contains("vlink") ||
                name.contains("vgate") ||
                name.contains("elm") ||
                name.contains("obd")
            }

            if (devices.isEmpty()) {
                setStatus(
                    "Upari Android-Vlink u Bluetooth postavkama",
                    orange
                )

                AlertDialog.Builder(this)
                    .setTitle("Adapter nije uparen")
                    .setMessage(
                        "U Bluetooth postavkama telefona upari Vgate adapter. " +
                        "Često se prikazuje kao Android-Vlink. PIN provjeri " +
                        "u uputama adaptera."
                    )
                    .setPositiveButton("Bluetooth postavke") { _, _ ->
                        startActivity(
                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        )
                    }
                    .setNegativeButton("Odustani", null)
                    .show()
                return
            }

            if (devices.size == 1) {
                openConnection(devices.first())
            } else {
                val list = devices.toList()

                AlertDialog.Builder(this)
                    .setTitle("Odaberi OBD adapter")
                    .setItems(
                        list.map { it.name ?: "Bluetooth uređaj" }
                            .toTypedArray()
                    ) { _, which ->
                        openConnection(list[which])
                    }
                    .show()
            }

        } catch (e: SecurityException) {
            setStatus("Nedostaje Bluetooth dozvola", orange)
        }
    }

    private fun openConnection(device: BluetoothDevice) {
        if (connecting) return

        connecting = true
        connectButton.text = "POVEZIVANJE..."
        setStatus("Povezivanje s adapterom...", orange)

        Thread {
            var socket: BluetoothSocket? = null

            try {
                try {
                    socket =
                        device.createRfcommSocketToServiceRecord(sppUuid)
                    socket.connect()
                } catch (firstError: Exception) {
                    try {
                        socket?.close()
                    } catch (_: Exception) {
                    }

                    socket =
                        device.createInsecureRfcommSocketToServiceRecord(sppUuid)
                    socket.connect()
                }

                val connectedSocket =
                    socket ?: throw IllegalStateException("Bluetooth socket nije otvoren")

                val client = Elm327Client(
                    connectedSocket.inputStream,
                    connectedSocket.outputStream
                )

                runOnUiThread {
                    bluetoothSocket = connectedSocket
                    elmClient = client
                    connecting = false
                    connectButton.text = "ODSPoji ADAPTER"
                    setStatus("Bluetooth spojen — pokrećem ELM327", green)
                    refreshActionAvailability()
                }

                initializeAdapter(client)

            } catch (e: Exception) {
                try {
                    socket?.close()
                } catch (_: Exception) {
                }

                runOnUiThread {
                    connecting = false
                    bluetoothSocket = null
                    elmClient = null
                    connectButton.text = "POVEŽI ADAPTER"

                    setStatus(
                        "SPP veza nije uspjela. Možda je potreban BLE.",
                        orange
                    )

                    outputInfo.text =
                        "Povezivanje nije uspjelo: " +
                        (e.message ?: "nepoznata greška") +
                        "\n\nAko se Android-Vlink vidi u drugim aplikacijama, " +
                        "to još ne potvrđuje da koristi klasični Bluetooth SPP. " +
                        "Ako je BLE model, napravit ćemo BLE povezivanje."

                    refreshActionAvailability()
                }
            }
        }.start()
    }

    private fun initializeAdapter(client: Elm327Client) {
        Thread {
            try {
                client.initialize()

                val version = client.adapterVersion()
                val protocol = client.protocol()
                val voltage = client.voltage()

                runOnUiThread {
                    if (elmClient === client) {
                        adapterInfo.text =
                            "Verzija: " + cleanResult(version)

                        protocolInfo.text =
                            "Protokol: " + cleanResult(protocol)

                        voltageInfo.text =
                            "Napon: " + cleanResult(voltage)

                        setStatus(
                            "Adapter spojen i ELM327 odgovara",
                            green
                        )

                        outputInfo.text =
                            "Inicijalizacija završena.\n" +
                            "Adapter: " + cleanResult(version) +
                            "\nProtokol: " + cleanResult(protocol) +
                            "\nNapon: " + cleanResult(voltage)
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    setStatus(
                        "Bluetooth spojen, ali ELM327 ne odgovara",
                        orange
                    )
                    outputInfo.text =
                        "Greška pri inicijalizaciji: " +
                        (e.message ?: "nepoznata greška")
                }
            }
        }.start()
    }

    private fun runElmAction(
        progress: String,
        operation: (Elm327Client) -> String
    ) {
        val client = elmClient

        if (client == null || bluetoothSocket?.isConnected != true) {
            setStatus("Prvo poveži adapter", orange)
            return
        }

        if (busy) return

        busy = true
        outputInfo.text = progress
        refreshActionAvailability()

        Thread {
            try {
                val result = operation(client)

                runOnUiThread {
                    outputInfo.text =
                        if (result.isBlank()) "Nema odgovora adaptera."
                        else result

                    busy = false
                    refreshActionAvailability()
                }

            } catch (e: Exception) {
                runOnUiThread {
                    outputInfo.text =
                        "Greška: " + (e.message ?: "nepoznata greška")

                    busy = false
                    refreshActionAvailability()
                }
            }
        }.start()
    }

    private fun readLiveData() {
        val client = elmClient

        if (client == null || bluetoothSocket?.isConnected != true) {
            setStatus("Prvo poveži adapter", orange)
            return
        }

        if (busy) return

        busy = true
        outputInfo.text = "Čitam podatke motora..."
        refreshActionAvailability()

        Thread {
            try {
                val rpmRaw = client.rpm()
                val speedRaw = client.speed()
                val coolantRaw = client.coolantTemperature()
                val loadRaw = client.engineLoad()
                val throttleRaw = client.throttlePosition()

                val rpm = Elm327Client.decodeRpm(rpmRaw)
                val speed = Elm327Client.decodeSpeed(speedRaw)
                val coolant = Elm327Client.decodeCoolant(coolantRaw)
                val load =
                    Elm327Client.decodePercentage(loadRaw, "4104")
                val throttle =
                    Elm327Client.decodePercentage(throttleRaw, "4111")

                val report = buildString {
                    append("PODACI MOTORA\n")
                    append("Okretaji: ")
                    append(rpm?.toString() ?: "N/A")
                    append(" o/min\n")

                    append("Brzina: ")
                    append(speed?.toString() ?: "N/A")
                    append(" km/h\n")

                    append("Temperatura rashladne tekućine: ")
                    append(coolant?.toString() ?: "N/A")
                    append(" °C\n")

                    append("Opterećenje motora: ")
                    append(
                        load?.let {
                            Elm327Client.formatNumber(it) + " %"
                        } ?: "N/A"
                    )
                    append("\n")

                    append("Položaj leptira: ")
                    append(
                        throttle?.let {
                            Elm327Client.formatNumber(it) + " %"
                        } ?: "N/A"
                    )

                    append(
                        "\n\nDostupnost podataka ovisi o podršci vozila."
                    )
                }

                runOnUiThread {
                    outputInfo.text = report
                    busy = false
                    refreshActionAvailability()
                }

            } catch (e: Exception) {
                runOnUiThread {
                    outputInfo.text =
                        "Greška pri čitanju: " +
                        (e.message ?: "nepoznata greška")

                    busy = false
                    refreshActionAvailability()
                }
            }
        }.start()
    }

    private fun confirmClearCodes() {
        AlertDialog.Builder(this)
            .setTitle("Obrisati OBD-II greške?")
            .setMessage(
                "Prije brisanja zabilježi sve kodove i uzrok kvara. " +
                "Ova naredba može obrisati spremljene greške i zamrznute podatke."
            )
            .setNegativeButton("Odustani", null)
            .setPositiveButton("Obriši") { _, _ ->
                runElmAction("Šaljem naredbu za brisanje...") {
                    it.command("04", 10000)
                }
            }
            .show()
    }

    private fun disconnectAdapter() {
        try {
            bluetoothSocket?.close()
        } catch (_: Exception) {
        }

        bluetoothSocket = null
        elmClient = null
        connecting = false
        busy = false

        if (::connectionStatus.isInitialized) {
            setStatus("Adapter nije povezan", orange)
            connectButton.text = "POVEŽI ADAPTER"
            adapterInfo.text = "Verzija: —"
            protocolInfo.text = "Protokol: —"
            voltageInfo.text = "Napon: —"
            outputInfo.text = "Poveži adapter za početak dijagnostike."
            refreshActionAvailability()
        }
    }

    private fun refreshActionAvailability() {
        if (!::actionContainer.isInitialized) return

        val enabled =
            elmClient != null &&
            bluetoothSocket?.isConnected == true &&
            !busy

        for (i in 0 until actionContainer.childCount) {
            actionContainer.getChildAt(i).isEnabled = enabled
            actionContainer.getChildAt(i).alpha =
                if (enabled) 1f else 0.45f
        }
    }

    private fun setStatus(message: String, color: Int) {
        if (::connectionStatus.isInitialized) {
            connectionStatus.text = "●  " + message
            connectionStatus.setTextColor(color)
        }
    }

    private fun cleanResult(value: String): String {
        val cleaned = value.replace("\n", " ").trim()
        return if (cleaned.isBlank()) "Nema odgovora" else cleaned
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
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams =
                LinearLayout.LayoutParams(1, dp(height))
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

    private fun matchWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        try {
            bluetoothSocket?.close()
        } catch (_: Exception) {
        }

        bluetoothSocket = null
        elmClient = null
        super.onDestroy()
    }
}
