
package com.vagdiagnostics

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.InputStream
import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private val bg = Color.rgb(9, 14, 23)
    private val card = Color.rgb(22, 30, 43)
    private val accent = Color.rgb(0, 174, 239)
    private val white = Color.WHITE
    private val muted = Color.rgb(145, 158, 177)
    private val green = Color.rgb(65, 210, 135)
    private val orange = Color.rgb(255, 184, 77)

    private val mainHandler = Handler(Looper.getMainLooper())

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var bleTransport: BleTransport? = null
    private var elmClient: Elm327Client? = null

    private var scanning = false
    private var connecting = false
    private var busy = false

    private val foundDevices =
        LinkedHashMap<String, BluetoothDevice>()

    private lateinit var connectionStatus: TextView
    private lateinit var adapterInfo: TextView
    private lateinit var protocolInfo: TextView
    private lateinit var voltageInfo: TextView
    private lateinit var outputInfo: TextView
    private lateinit var connectButton: Button
    private lateinit var actionContainer: LinearLayout

    private val scanTimeout = Runnable {
        finishScan()
    }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->
            if (result.values.all { it }) {
                startBleScan()
            } else {
                setStatus(
                    "Bluetooth dozvole nisu odobrene",
                    orange
                )
            }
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

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        brand.addView(label("VAG DIAGNOSTICS", 11f, accent, true))
        brand.addView(space(3))
        brand.addView(label("Vehicle diagnostics", 23f, white, true))
        topBar.addView(brand, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val versionPill = TextView(this).apply {
            text = "BETA"
            textSize = 10f
            setTextColor(accent)
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = rounded(Color.rgb(15, 54, 75), 20)
            setTypeface(typeface, Typeface.BOLD)
        }
        topBar.addView(versionPill)
        page.addView(topBar)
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
        footer.addView(label("Made by Renato", 12f, muted, true))
        footer.addView(space(5))
        footer.addView(label(
            "BLE connection • ELM327 • Audi A4 B9",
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
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(22, 57, 78), Color.rgb(19, 34, 52), Color.rgb(18, 27, 41))
            ).apply { cornerRadius = dp(18).toFloat() }
        }

        box.addView(label("CONNECTED VEHICLE  /  VAG PLATFORM", 10f, Color.rgb(151, 210, 235), true))
        box.addView(space(8))
        box.addView(label("Audi A4 B9", 27f, white, true))
        box.addView(space(5))
        box.addView(label(
            "2017  •  2.0 TDI quattro  •  140 kW",
            12f, muted, false
        ))
        box.addView(space(15))

        connectionStatus =
            label("●  BLE adapter nije povezan", 13f, orange, true)

        box.addView(connectionStatus)
        box.addView(space(12))

        connectButton = Button(this).apply {
            text = "PRONAĐI BLE ADAPTER"
            isAllCaps = false
            textSize = 14f
            setTextColor(white)
            background = rounded(accent, 12)

            setOnClickListener {
                if (bluetoothGatt != null) {
                    disconnectAdapter()
                } else {
                    requestBlePermissions()
                }
            }
        }

        box.addView(connectButton, matchWidth())
        box.addView(space(7))
        box.addView(label(
            "Vgate iCar Pro  •  Android-Vlink  •  BLE",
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

        addActionButton("SPREMLJENE GREŠKE  •  MODE 03") {
            runElmAction("Čitanje spremljenih grešaka...") { client ->
                formatDtcReport("Spremljene greške", client.storedFaultCodes())
            }
        }

        addActionButton("PRIVREMENE GREŠKE  •  MODE 07") {
            runElmAction("Čitanje privremenih grešaka...") { client ->
                formatDtcReport("Privremene greške", client.pendingFaultCodes())
            }
        }

        addActionButton("TRAJNE GREŠKE  •  MODE 0A") {
            runElmAction("Čitanje trajnih grešaka...") { client ->
                formatDtcReport("Trajne greške", client.permanentFaultCodes())
            }
        }

        addActionButton("PODACI MOTORA UŽIVO") {
            readLiveData()
        }

        addActionButton("IDENTIFIKACIJA VOZILA  •  VIN") {
            runElmAction("Čitanje VIN-a...") { client ->
                val raw = client.vin()
                val vin = DiagnosticCodec.decodeVin(raw)
                if (vin != null) "IDENTIFIKACIJA VOZILA\nVIN: $vin"
                else "VIN nije vraćen u valjanom obliku.\nOdgovor adaptera: $raw"
            }
        }

        addActionButton("VAG UDS  •  IDENTIFIKACIJA ECU-a MOTORA") {
            runElmAction("Čitanje identifikacijskih DID-ova ECU-a motora preko UDS-a...") { client ->
                val identity = VagUdsClient(client).readEngineIdentity()
                buildString {
                    append("VAG UDS — ECU MOTORA\\n")
                    append("CAN zahtjev: ${identity.requestId}  •  odgovor: ${identity.responseId}\\n")
                    append("VIN (F190): ${identity.vin ?: "nije vraćen"}\\n")
                    append("Broj dijela (F187): ${identity.sparePartNumber ?: "nije vraćen"}\\n")
                    append("Verzija softvera (F189): ${identity.softwareVersion ?: "nije vraćena"}\\n")
                    append("Identifikacija ECU-a (F197): ${identity.ecuName ?: "nije vraćena"}\\n\\n")
                    append("Sirovi odgovori:\\n")
                    identity.rawResponses.forEach { (did, value) ->
                        append("$did: ${if (value.isBlank()) "bez pozitivnog odgovora" else value}\\n")
                    }
                    append("\\nOvo je samo read-only identifikacija motornog ECU-a; ne mijenja kodiranje ni adaptacije.")
                }
            }
        }

        addActionButton("OBRIŠI OBD-II GREŠKE") {
            confirmClearCodes()
        }

        box.addView(space(12))
        box.addView(label("REZULTAT", 10f, muted, true))
        box.addView(space(6))

        outputInfo = label(
            "Pronađi i poveži BLE adapter.",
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
        parent.addView(space(22))
        parent.addView(label("ISTRAŽI MOGUĆNOSTI", 11f, accent, true))
        parent.addView(space(5))
        parent.addView(label("Sve funkcije na jednom mjestu", 19f, white, true))
        parent.addView(space(5))
        parent.addView(label(
            "Prikaz i dostupnost ovise o odgovoru upravljačkih jedinica u vozilu.",
            11f, muted, false
        ))
        parent.addView(space(13))

        addFeatureGroup(parent, "DIJAGNOSTIKA", listOf(
            Triple("⌕", "Skeniranje vozila", "Prepoznavanje dostupnih ECU modula"),
            Triple("⚠", "Greške i izvještaji", "Čitanje i analiza DTC kodova"),
            Triple("◉", "Live data", "Senzori i parametri u stvarnom vremenu"),
            Triple("▤", "Identifikacija", "VIN i podaci upravljačkih jedinica")
        ))
        addFeatureGroup(parent, "MOTOR I POGON", listOf(
            Triple("↗", "DPF / čađa", "Samo vrijednosti koje ECU stvarno šalje"),
            Triple("↻", "EGR sustav", "Stvarne vrijednosti i zadane vrijednosti"),
            Triple("⌁", "Turbo / tlak", "Tlak punjenja i povezani senzori"),
            Triple("⛽", "Gorivo / AdBlue", "Dostupni podaci sustava motora")
        ))
        addFeatureGroup(parent, "VAG FUNKCIJE", listOf(
            Triple("✦", "One Click", "Komforne funkcije prema podršci modula"),
            Triple("⚙", "Kodiranje", "Long coding i konfiguracija ECU-a"),
            Triple("≋", "Adaptacije", "Čitanje i promjena podržanih kanala"),
            Triple("⌁", "Osnovne postavke", "Servisne procedure uz provjeru uvjeta")
        ))
        addFeatureGroup(parent, "SERVIS I VOZILO", listOf(
            Triple("◷", "Servisni intervali", "Ulje i inspekcijski podsjetnici"),
            Triple("▣", "Moduli vozila", "Motor, ABS, mjenjač, gateway i ostali"),
            Triple("♥", "Stanje vozila", "Pregled dostupnih dijagnostičkih podataka"),
            Triple("⚡", "Napon akumulatora", "Očitavanje napona preko adaptera")
        ))
    }

    private fun addFeatureGroup(
        parent: LinearLayout,
        heading: String,
        items: List<Triple<String, String, String>>
    ) {
        parent.addView(space(15))
        parent.addView(label(heading, 11f, muted, true))
        parent.addView(space(9))

        var index = 0
        while (index < items.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            for (column in 0..1) {
                val itemIndex = index + column
                if (itemIndex < items.size) {
                    val item = items[itemIndex]
                    val tile = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(13), dp(13), dp(12), dp(13))
                        background = rounded(Color.rgb(20, 31, 46), 14)
                        isClickable = true
                        isFocusable = true
                        setOnClickListener { showFeatureCatalogue(heading) }
                    }
                    val icon = TextView(this).apply {
                        text = item.first
                        textSize = 21f
                        setTextColor(accent)
                        gravity = Gravity.CENTER
                        background = rounded(Color.rgb(17, 52, 72), 10)
                        layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
                    }
                    tile.addView(icon)
                    tile.addView(space(10))
                    tile.addView(label(item.second, 13f, white, true))
                    tile.addView(space(4))
                    tile.addView(label(item.third, 10f, muted, false))
                    tile.addView(space(9))
                    tile.addView(label("DOSTUPNOST SE PROVJERAVA", 8f, Color.rgb(116, 178, 204), true))
                    val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    if (column == 0) params.rightMargin = dp(6) else params.leftMargin = dp(6)
                    row.addView(tile, params)
                }
            }
            parent.addView(row, matchWidth())
            parent.addView(space(8))
            index += 2
        }
    }

    private fun showFeatureCatalogue(section: String) {\n        val entries = when (section) {\n            "DIJAGNOSTIKA" -> VagFeatureCatalog.all.filter {\n                it.kind == FeatureKind.LIVE_DATA || it.category == "Instrumenti"\n            }\n            "MOTOR I POGON" -> VagFeatureCatalog.all.filter {\n                it.category.startsWith("Motor") || it.category.startsWith("Mjenjač") ||\n                    it.category.startsWith("Kočnice")\n            }\n            "VAG FUNKCIJE" -> VagFeatureCatalog.all.filter {\n                it.kind == FeatureKind.CODING || it.kind == FeatureKind.ADAPTATION ||\n                    it.kind == FeatureKind.RETROFIT\n            }\n            else -> VagFeatureCatalog.all.filter {\n                it.kind == FeatureKind.SERVICE || it.category.contains("Akumulator") ||\n                    it.category.contains("Servis")\n            }\n        }\n\n        val content = LinearLayout(this).apply {\n            orientation = LinearLayout.VERTICAL\n            setPadding(dp(16), dp(8), dp(16), dp(16))\n        }\n        val intro = panel().apply {\n            setPadding(dp(15), dp(14), dp(15), dp(14))\n            addView(label("PREGLED FUNKCIJA", 10f, accent, true))\n            addView(space(6))\n            addView(label(\n                "Ovdje su grupirane funkcije za tvoje vozilo. Dostupnost se potvrđuje iz stvarnog odgovora odgovarajućeg modula.",\n                12f, white, false\n            ))\n            addView(space(7))\n            addView(label(\n                "Nema lažnih vrijednosti ni nasumičnih naredbi. Funkcije kodiranja ostaju zaključane dok se ne očita točan ECU i izvorna postavka.",\n                10f, muted, false\n            ))\n        }\n        content.addView(intro, matchWidth())\n\n        entries.forEach { feature ->\n            content.addView(space(10))\n            val routine = VagFunctionRegistry.routine(feature.id)\n            val moduleText = routine?.targetModules?.joinToString(" • ")\n                ?: feature.likelyModules.joinToString(" • ")\n            val kindText = when (feature.kind) {\n                FeatureKind.LIVE_DATA -> "PODACI UŽIVO"\n                FeatureKind.CODING -> "KODIRANJE"\n                FeatureKind.ADAPTATION -> "ADAPTACIJA"\n                FeatureKind.SERVICE -> "SERVISNI POSTUPAK"\n                FeatureKind.RETROFIT -> "DODATNA OPREMA"\n            }\n            val riskText = when (feature.risk) {\n                FeatureRisk.LOW -> "NIZAK RIZIK"\n                FeatureRisk.MEDIUM -> "SREDNJI RIZIK"\n                FeatureRisk.HIGH -> "VISOK RIZIK"\n            }\n            val item = panel().apply {\n                setPadding(dp(14), dp(13), dp(14), dp(13))\n                addView(label(feature.name, 15f, white, true))\n                addView(space(5))\n                addView(label(feature.description, 11f, muted, false))\n                addView(space(9))\n                val meta = LinearLayout(this@MainActivity).apply {\n                    orientation = LinearLayout.HORIZONTAL\n                    gravity = Gravity.CENTER_VERTICAL\n                }\n                meta.addView(label(kindText, 9f, accent, true))\n                meta.addView(label("   •   $riskText", 9f, muted, true))\n                addView(meta)\n                addView(space(5))\n                addView(label("MODUL: $moduleText", 10f, white, false))\n                addView(space(8))\n                addView(label("ČEKA PROVJERU NA VOZILU", 9f, orange, true))\n                addView(space(4))\n                addView(label(\n                    "Potrebno je potvrditi točan modul, verziju softvera i podržane podatke prije aktivacije.",\n                    10f, muted, false\n                ))\n            }\n            content.addView(item, matchWidth())\n        }\n\n        val scroll = ScrollView(this).apply {\n            isFillViewport = false\n            isVerticalScrollBarEnabled = true\n            addView(content)\n        }\n        AlertDialog.Builder(this)\n            .setTitle(section)\n            .setView(scroll)\n            .setPositiveButton("ZATVORI", null)\n            .show()\n    }\n\n    private fun requestBlePermissions() {
        val required = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            required.add(Manifest.permission.BLUETOOTH_SCAN)
            required.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            required.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        val missing = required.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            startBleScan()
        }
    }

    private fun startBleScan() {
        if (scanning || connecting) return

        try {
            val manager = getSystemService(BluetoothManager::class.java)
            bluetoothAdapter = manager?.adapter

            val adapter = bluetoothAdapter

            if (adapter == null) {
                setStatus("Bluetooth nije podržan", orange)
                return
            }

            if (!adapter.isEnabled) {
                setStatus("Uključi Bluetooth na telefonu", orange)
                startActivity(
                    android.content.Intent(
                        android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
                    )
                )
                return
            }

            val scanner = adapter.bluetoothLeScanner

            if (scanner == null) {
                setStatus("BLE skener nije dostupan", orange)
                return
            }

            foundDevices.clear()
            scanning = true
            connectButton.text = "TRAŽIM ADAPTER..."
            setStatus("BLE skeniranje u tijeku...", orange)
            outputInfo.text =
                "Tražim Android-Vlink / Vgate BLE uređaj. Pričekaj nekoliko sekundi."

            scanner.startScan(scanCallback)
            mainHandler.postDelayed(scanTimeout, 10000)

        } catch (e: SecurityException) {
            scanning = false
            setStatus("Nedostaje BLE dozvola", orange)
        } catch (e: Exception) {
            scanning = false
            setStatus("BLE skeniranje nije uspjelo", orange)
            outputInfo.text = e.message ?: "Nepoznata greška"
        }
    }

    private val scanCallback = object : ScanCallback() {

        override fun onScanResult(
            callbackType: Int,
            result: ScanResult
        ) {
            val device = result.device

            try {
                val name = device.name ?: result.scanRecord?.deviceName ?: return
                val key = device.address

                foundDevices[key] = device

                val lower = name.lowercase()

                if (lower.contains("vlink") ||
                    lower.contains("vgate") ||
                    lower.contains("elm") ||
                    lower.contains("obd")
                ) {
                    mainHandler.removeCallbacks(scanTimeout)
                    finishScan()
                }

            } catch (_: SecurityException) {
            }
        }

        override fun onScanFailed(errorCode: Int) {
            mainHandler.post {
                scanning = false
                connectButton.text = "PONOVI BLE PRETRAGU"
                setStatus("BLE skeniranje nije uspjelo: $errorCode", orange)
            }
        }
    }

    private fun finishScan() {
        if (!scanning) return

        scanning = false
        mainHandler.removeCallbacks(scanTimeout)

        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }

        if (foundDevices.isEmpty()) {
            connectButton.text = "PONOVI BLE PRETRAGU"
            setStatus("Adapter nije pronađen", orange)
            outputInfo.text =
                "Nije pronađen BLE uređaj. Provjeri je li adapter uključen i nije li već povezan s drugom aplikacijom."
            return
        }

        val devices = foundDevices.values.toList()

        val names = devices.map { device ->
            try {
                (device.name ?: "BLE uređaj") + "  •  " + device.address
            } catch (_: SecurityException) {
                "BLE uređaj"
            }
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Odaberi pronađeni BLE uređaj")
            .setItems(names) { _, which ->
                connectGatt(devices[which])
            }
            .setOnCancelListener {
                connectButton.text = "PONOVI BLE PRETRAGU"
                setStatus("BLE uređaj pronađen", green)
            }
            .show()

        connectButton.text = "ODABERI BLE ADAPTER"
        setStatus(
            "Pronađeno uređaja: ${devices.size}",
            green
        )
    }

    private fun connectGatt(device: BluetoothDevice) {
        if (connecting) return

        connecting = true
        connectButton.text = "POVEZIVANJE..."
        setStatus("Povezivanje BLE uređaja...", orange)

        try {
            bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(
                    this,
                    false,
                    gattCallback,
                    BluetoothDevice.TRANSPORT_LE
                )
            } else {
                device.connectGatt(this, false, gattCallback)
            }

            if (bluetoothGatt == null) {
                connecting = false
                setStatus("Nije moguće otvoriti BLE vezu", orange)
            }

        } catch (e: SecurityException) {
            connecting = false
            setStatus("Nedostaje Bluetooth dozvola", orange)
        } catch (e: Exception) {
            connecting = false
            setStatus("BLE povezivanje nije uspjelo", orange)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(
            gatt: BluetoothGatt,
            status: Int,
            newState: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                runOnUiThread {
                    connecting = false
                    setStatus("BLE veza prekinuta: $status", orange)
                    connectButton.text = "PONOVI BLE PRETRAGU"
                }
                closeGatt(gatt)
                return
            }

            if (newState == BluetoothProfile.STATE_CONNECTED) {
                runOnUiThread {
                    setStatus("BLE povezan — tražim servise...", green)
                }

                try {
                    gatt.discoverServices()
                } catch (_: SecurityException) {
                    runOnUiThread {
                        setStatus("Nedostaje Bluetooth dozvola", orange)
                    }
                }

            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                runOnUiThread {
                    if (bluetoothGatt === gatt) {
                        bluetoothGatt = null
                        bleTransport?.close()
                        bleTransport = null
                        elmClient = null
                        connecting = false
                        busy = false
                        connectButton.text = "PRONAĐI BLE ADAPTER"
                        setStatus("BLE veza prekinuta", orange)
                        refreshActionAvailability()
                    }
                }

                closeGatt(gatt)
            }
        }

        override fun onServicesDiscovered(
            gatt: BluetoothGatt,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                runOnUiThread {
                    connecting = false
                    setStatus("Nije moguće pročitati BLE servise", orange)
                }
                return
            }

            // Prefer the known Vgate iCar Pro BLE 4.0 / Android-Vlink GATT profile.
            // Do not select arbitrary first characteristics from unrelated services.
            val vgateServiceId = UUID.fromString("e7810a71-73ae-499d-8c15-faa9aef0c3f2")
            val vgateCharacteristicId = UUID.fromString("bef8d6c9-9c21-4c9e-b632-bd58c1009f9f")
            val vgateService = gatt.getService(vgateServiceId)
            val vgateCharacteristic = vgateService?.getCharacteristic(vgateCharacteristicId)
            val preferred = vgateCharacteristic?.takeIf { characteristic ->
                val p = characteristic.properties
                val canReceive = (p and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                    (p and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                val canSend = (p and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                    (p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
                canReceive && canSend
            }
            val serviceCharacteristics = vgateService?.characteristics
                ?: gatt.services.flatMap { it.characteristics }
            val notifyCharacteristic = preferred ?: serviceCharacteristics.firstOrNull {
                val p = it.properties
                (p and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                    (p and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
            }
            val writeCharacteristic = preferred ?: serviceCharacteristics.firstOrNull {
                val p = it.properties
                (p and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                    (p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
            }
            if (notifyCharacteristic == null || writeCharacteristic == null) {
                val discovered = gatt.services.joinToString("\\n") { svc ->
                    "Service " + svc.uuid + ": " + svc.characteristics.joinToString { ch ->
                        ch.uuid.toString() + " [properties=" + ch.properties + "]"
                    }
                }
                runOnUiThread {
                    connecting = false
                    setStatus("BLE uređaj je povezan, ali ELM kanal nije pronađen", orange)
                    outputInfo.text = "Nije pronađen kompatibilan RX/TX kanal. Vgate profil: " +
                        vgateServiceId + " / " + vgateCharacteristicId +
                        "\\n\\nPronađeni GATT servisi:\\n" + discovered
                    connectButton.text = "PONOVI BLE PRETRAGU"
                }
                return
            }

            val transport = BleTransport(
                gatt,
                notifyCharacteristic,
                writeCharacteristic
            )

            bleTransport = transport

            try {
                gatt.setCharacteristicNotification(
                    notifyCharacteristic,
                    true
                )

                val descriptor =
                    notifyCharacteristic.getDescriptor(
                        UUID.fromString(
                            "00002902-0000-1000-8000-00805f9b34fb"
                        )
                    )

                if (descriptor == null) {
                    runOnUiThread {
                        connecting = false
                        setStatus("BLE notification descriptor nije pronađen", orange)
                    }
                    return
                }

                val notificationValue =
                    if ((notifyCharacteristic.properties and
                        BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0 &&
                        (notifyCharacteristic.properties and
                        BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0
                    ) {
                        BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                    } else {
                        BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    }

                if (Build.VERSION.SDK_INT >= 33) {
                    gatt.writeDescriptor(descriptor, notificationValue)
                } else {
                    @Suppress("DEPRECATION")
                    descriptor.value = notificationValue

                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(descriptor)
                }

            } catch (e: Exception) {
                runOnUiThread {
                    connecting = false
                    setStatus("Ne mogu uključiti BLE obavijesti", orange)
                }
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                runOnUiThread {
                    connecting = false
                    setStatus("BLE obavijesti nisu uključene", orange)
                }
                return
            }

            val transport = bleTransport ?: return

            try {
                val client = Elm327Client(
                    transport.inputStream,
                    transport.outputStream
                )

                runOnUiThread {
                    elmClient = client
                    connecting = true
                    connectButton.text = "ODSPoji ADAPTER"
                    setStatus("BLE povezan — provjeravam ELM327 i ECU", orange)
                    refreshActionAvailability()
                }

                initializeAdapter(client)

            } catch (e: Exception) {
                runOnUiThread {
                    connecting = false
                    setStatus("Greška u BLE komunikaciji", orange)
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            val data = characteristic.value ?: return
            bleTransport?.receive(data)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            bleTransport?.receive(value)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            bleTransport?.writeCompleted(status)
        }
    }

    private inner class BleTransport(
        private val gatt: BluetoothGatt,
        private val notifyCharacteristic: BluetoothGattCharacteristic,
        private val writeCharacteristic: BluetoothGattCharacteristic
    ) {

        private val pipeInput = PipedInputStream(8192)
        private val pipeOutput = PipedOutputStream(pipeInput)

        private val writeLock = Object()
        @Volatile private var lastWriteStatus: Int? = null

        val inputStream: InputStream = pipeInput

        val outputStream: OutputStream = object : OutputStream() {

            override fun write(value: Int) {
                write(byteArrayOf(value.toByte()))
            }

            override fun write(
                bytes: ByteArray,
                offset: Int,
                length: Int
            ) {
                var position = offset
                val end = offset + length

                while (position < end) {
                    val count = minOf(20, end - position)
                    val chunk = bytes.copyOfRange(
                        position,
                        position + count
                    )

                    writeChunk(chunk)
                    position += count
                }
            }

            override fun flush() {
                // BLE writes are sent immediately.
            }
        }

        fun receive(data: ByteArray) {
            try {
                pipeOutput.write(data)
                pipeOutput.flush()
            } catch (_: Exception) {
            }
        }

        fun writeCompleted(status: Int) {
            synchronized(writeLock) {
                lastWriteStatus = status
                writeLock.notifyAll()
            }
        }

        private fun writeChunk(data: ByteArray) {
            val properties = writeCharacteristic.properties

            val withResponse =
                (properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0

            val writeType =
                if (withResponse) {
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                } else {
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                }

            try {
                if (withResponse) {
                    synchronized(writeLock) { lastWriteStatus = null }
                }
                val started = if (Build.VERSION.SDK_INT >= 33) {
                    gatt.writeCharacteristic(
                        writeCharacteristic,
                        data,
                        writeType
                    ) == android.bluetooth.BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    writeCharacteristic.writeType = writeType

                    @Suppress("DEPRECATION")
                    writeCharacteristic.value = data

                    @Suppress("DEPRECATION")
                    gatt.writeCharacteristic(writeCharacteristic)
                }

                if (!started) {
                    throw IllegalStateException("BLE write nije prihvaćen")
                }

                if (withResponse) {
                    synchronized(writeLock) {
                        val deadline = System.currentTimeMillis() + 3000
                        while (lastWriteStatus == null) {
                            val remaining = deadline - System.currentTimeMillis()
                            if (remaining <= 0) {
                                throw IllegalStateException("Isteklo vrijeme čekanja BLE potvrde slanja")
                            }
                            writeLock.wait(remaining)
                        }
                        if (lastWriteStatus != BluetoothGatt.GATT_SUCCESS) {
                            throw IllegalStateException("BLE slanje nije potvrđeno; GATT status=" + lastWriteStatus)
                        }
                    }
                } else {
                    Thread.sleep(35)
                }

            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IllegalStateException("BLE slanje prekinuto", e)
            }
        }

        fun close() {
            try {
                pipeInput.close()
                pipeOutput.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun initializeAdapter(client: Elm327Client) {
        Thread {
            try {
                client.initialize()

                val version = client.adapterVersion()
                val protocol = client.protocol()
                val voltage = client.voltage()
                // Confirm a real engine ECU response; BLE discovery alone is not ECU connectivity.
                val supported = client.supportedPids()
                val rpm = client.rpm()
                val ecuResponded = supported.contains("41 00", true) ||
                    supported.contains("4100", true) || rpm.contains("41 0C", true) ||
                    rpm.contains("410C", true)

                runOnUiThread {
                    if (elmClient === client) {
                        connecting = false
                        adapterInfo.text = "Verzija: " + cleanResult(version)
                        protocolInfo.text = "Protokol: " + cleanResult(protocol)
                        voltageInfo.text = "Napon: " + cleanResult(voltage)
                        if (ecuResponded) setStatus("Adapter i motorni ECU odgovaraju", green)
                        else setStatus("Adapter odgovara, ECU još nije potvrđen", orange)
                        outputInfo.text = "TEST KOMUNIKACIJE\\n" +
                            "BLE: POVEZAN\\n" +
                            "ELM327: " + cleanResult(version) + "\\n" +
                            "Protokol: " + cleanResult(protocol) + "\\n" +
                            "Napon: " + cleanResult(voltage) + "\\n" +
                            "ECU motor: " + (if (ecuResponded) "ODGOVARA" else "NEMA POTVRDE") +
                            "\\nPID 0100: " + cleanResult(supported) +
                            "\\nPID 010C: " + cleanResult(rpm)
                        refreshActionAvailability()
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    connecting = false
                    elmClient = null
                    setStatus("BLE je spojen, ali ELM327 inicijalizacija nije uspjela", orange)
                    outputInfo.text = "Greška inicijalizacije: " + (e.message ?: "nepoznata greška")
                    refreshActionAvailability()
                }
            }
        }.start()
    }

    private fun runElmAction(
        progress: String,
        operation: (Elm327Client) -> String
    ) {
        val client = elmClient

        if (client == null) {
            setStatus("Prvo poveži BLE adapter", orange)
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
        if (client == null) {
            setStatus("Prvo poveži BLE adapter", orange)
            return
        }
        if (busy) return
        busy = true
        outputInfo.text = "Prikupljam podržane OBD-II parametre..."
        refreshActionAvailability()
        Thread {
            try {
                val values = DiagnosticCodec.readCommonPids(client)
                val report = buildString {
                    append("LIVE DATA  •  OBD-II\n")
                    append("Dohvaćeni parametri: ${values.size}\n")
                    append("────────────────────────\n")
                    if (values.isEmpty()) {
                        append("ECU nije vratio podržane standardne PID vrijednosti.\n")
                        append("Provjeri kontakt, motor i odabrani protokol.")
                    } else {
                        values.forEach { item ->
                            append(if (item.available) "● " else "○ ")
                            append(item.name)
                            append("\n")
                            append("    ")
                            append(item.value)
                            append("   [PID 01")
                            append(item.pid)
                            append("]\n")
                        }
                    }
                    append("\nNapomena: prikazani su samo PID-ovi koje ECU prijavi kao podržane.")
                }
                runOnUiThread {
                    outputInfo.text = report
                    busy = false
                    refreshActionAvailability()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    outputInfo.text = "Greška pri čitanju podataka: ${e.message ?: "nepoznata greška"}"
                    busy = false
                    refreshActionAvailability()
                }
            }
        }.start()
    }

    private fun formatDtcReport(title: String, raw: String): String {
        val codes = DiagnosticCodec.decodeDtcs(raw)
        if (codes.isEmpty()) {
            val noData = raw.contains("NO DATA", true) ||
                raw.contains("NODATA", true) || raw.isBlank()
            return "$title\\n" +
                if (noData) "ECU nije vratio kodove za ovaj način očitavanja. To ne znači da su svi moduli vozila bez grešaka.\\n\\nOdgovor: $raw"
                else "Nisu prepoznati valjani DTC kodovi u odgovoru.\\n\\nSirovi odgovor adaptera:\\n$raw"
        }
        return buildString {
            append("$title  •  ${codes.size}\\n")
            append("────────────────────────\\n")
            codes.forEach { code ->
                append("$code\\n")
                append("  ${DiagnosticCodec.dtcDescription(code)}\\n\\n")
            }
            append("Očitavanje je standardni OBD-II pristup motoru; ne predstavlja potpuni pregled svih VAG modula.")
        }
    }

    private fun confirmClearCodes() {
        AlertDialog.Builder(this)
            .setTitle("Obrisati OBD-II greške?")
            .setMessage(
                "Prije brisanja zabilježi kodove i uzrok kvara. " +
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
        scanning = false
        connecting = false
        busy = false

        mainHandler.removeCallbacks(scanTimeout)

        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }

        bleTransport?.close()
        bleTransport = null
        elmClient = null

        val gatt = bluetoothGatt
        bluetoothGatt = null

        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (_: Exception) {
        }

        connectButton.text = "PRONAĐI BLE ADAPTER"
        adapterInfo.text = "Verzija: —"
        protocolInfo.text = "Protokol: —"
        voltageInfo.text = "Napon: —"
        outputInfo.text = "Pronađi i poveži BLE adapter."
        setStatus("BLE adapter nije povezan", orange)
        refreshActionAvailability()
    }

    private fun closeGatt(gatt: BluetoothGatt) {
        try {
            gatt.close()
        } catch (_: Exception) {
        }
    }

    private fun refreshActionAvailability() {
        if (!::actionContainer.isInitialized) return

        val enabled = elmClient != null && !busy && !connecting

        for (i in 0 until actionContainer.childCount) {
            actionContainer.getChildAt(i).isEnabled = enabled
            actionContainer.getChildAt(i).alpha =
                if (enabled) 1f else 0.45f
        }
    }

    private fun setStatus(message: String, color: Int) {
        if (::connectionStatus.isInitialized) {
            connectionStatus.text = "●  $message"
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
        mainHandler.removeCallbacks(scanTimeout)

        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        } catch (_: Exception) {
        }

        bleTransport?.close()

        try {
            bluetoothGatt?.close()
        } catch (_: Exception) {
        }

        bluetoothGatt = null
        elmClient = null

        super.onDestroy()
    }
}
