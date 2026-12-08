package com.vagdiagnostics

/**
 * Metadata only: a catalogue entry is never proof that a vehicle supports a feature.
 * A feature becomes executable only after the exact ECU and adaptation are identified.
 */
enum class VagPlatform {
    UNKNOWN, K_LINE, PQ, MQB, MQB_EVO, MLB, MLB_EVO, MEB
}

enum class FeatureKind { CODING, ADAPTATION, LIVE_DATA, SERVICE, RETROFIT }
enum class FeatureRisk { LOW, MEDIUM, HIGH }

data class VagFeature(
    val id: String,
    val category: String,
    val name: String,
    val description: String,
    val kind: FeatureKind,
    val risk: FeatureRisk,
    val likelyModules: List<String>,
    val prerequisites: List<String>,
    val platformNote: String = "Ovisi o točnom ECU-u, hardveru i verziji softvera."
)

data class VagModuleIdentity(
    val address: String,
    val name: String,
    val partNumber: String?,
    val softwareVersion: String?,
    val coding: String?,
    val datasetId: String? = null
)

object VagFeatureCatalog {
    val all: List<VagFeature> = listOf(
        f("cluster.needle_sweep","Instrumenti","Needle Sweep / Staging","Testni hod kazaljki pri uključenju kontakta.",FeatureKind.CODING,FeatureRisk.LOW,listOf("17 - Instruments"),listOf("Podržana instrumentna ploča")),
        f("cluster.lap_timer","Instrumenti","Lap Timer / Oil Temperature","Štoperica i prikaz temperature ulja ako ih instrumenti podržavaju.",FeatureKind.CODING,FeatureRisk.LOW,listOf("17 - Instruments"),listOf("Podržan softver instrumentne ploče")),
        f("cluster.refuel","Instrumenti","Refuel Quantity","Procjena količine goriva koju je moguće natočiti.",FeatureKind.CODING,FeatureRisk.LOW,listOf("17 - Instruments"),listOf("ECU/instrumenti moraju podržavati podatak")),
        f("cluster.layout","Instrumenti","Virtual Cockpit Layout","Dodatni prikazi ili sportski raspored instrumenata.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("17 - Instruments"),listOf("Kompatibilan Virtual Cockpit i dataset")),
        f("cluster.logo","Instrumenti","Start Logo / S / RS","Promjena logotipa samo među varijantama koje postoje u softveru.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("17 - Instruments"),listOf("Podržani logo resursi")),
        f("cluster.boost","Instrumenti","Boost / Power / G-Force","Dodatni prikazi ako ih instrumenti i ECU nude.",FeatureKind.CODING,FeatureRisk.LOW,listOf("17 - Instruments","01 - Engine"),listOf("Podržani podaci i prikaz")),
        f("lighting.scandinavian","Svjetla","Scandinavian DRL","Stražnja pozicijska svjetla zajedno s dnevnim svjetlima.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics"),listOf("Odgovarajuća konfiguracija svjetala i lokalni propisi")),
        f("lighting.drl_menu","Svjetla","DRL MMI Menu","Dodavanje opcije dnevnih svjetala u izbornik ako je podržana.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics","5F - Information Electronics"),listOf("Podržani MMI i BCM dataset")),
        f("lighting.cornering","Svjetla","Cornering Lights","Osvjetljenje zavoja putem odgovarajućih svjetala.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics"),listOf("Kompatibilna svjetla i odgovarajući izlazi")),
        f("lighting.coming_home","Svjetla","Coming / Leaving Home","Podešavanje trajanja i izvora osvjetljenja.",FeatureKind.ADAPTATION,FeatureRisk.LOW,listOf("09 - Central Electrics"),listOf("Podržani BCM kanali")),
        f("lighting.rear_drl","Svjetla","Rear Lights with DRL","Stražnja svjetla aktivna zajedno s prednjim DRL-om.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics"),listOf("Kompatibilna konfiguracija i propisi")),
        f("lighting.comfort_indicators","Svjetla","Comfort Turn Signals","Podešavanje broja treptaja pokazivača smjera.",FeatureKind.ADAPTATION,FeatureRisk.LOW,listOf("09 - Central Electrics"),listOf("Podržan BCM kanal")),
        f("comfort.mirror_fold","Komfor","Mirror Fold on Lock","Sklapanje električno preklopivih retrovizora pri zaključavanju.",FeatureKind.CODING,FeatureRisk.LOW,listOf("09 - Central Electrics","42 - Driver Door","52 - Passenger Door"),listOf("Tvornički elektro-preklopivi retrovizori")),
        f("comfort.mirror_dip","Komfor","Mirror Dip in Reverse","Spuštanje suvozačkog retrovizora u rikvercu.",FeatureKind.CODING,FeatureRisk.LOW,listOf("09 - Central Electrics","52 - Passenger Door"),listOf("Memorija/podržan motor retrovizora")),
        f("comfort.remote_windows","Komfor","Remote Window Control","Komforno otvaranje i zatvaranje prozora ključem.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics"),listOf("Podržani prozorski moduli i daljinski ključ")),
        f("comfort.rain_close","Komfor","Rain Closing","Zatvaranje prozora pri kiši ako senzor i softver podržavaju.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics"),listOf("Senzor kiše i podržan BCM")),
        f("comfort.acoustic_lock","Komfor","Acoustic Lock Confirmation","Zvučna potvrda zaključavanja/otključavanja.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("09 - Central Electrics","46 - Central Convenience"),listOf("Tvornički alarm/sirena i zakonska dopuštenost")),
        f("comfort.auto_lock","Komfor","Auto Lock / Auto Unlock","Podešavanje automatskog zaključavanja i otključavanja.",FeatureKind.ADAPTATION,FeatureRisk.LOW,listOf("09 - Central Electrics","46 - Central Convenience"),listOf("Podržan modul komfora")),
        f("comfort.tailgate","Komfor","Power Tailgate Settings","Postavke električnog prtljažnika i visine otvaranja.",FeatureKind.ADAPTATION,FeatureRisk.MEDIUM,listOf("6D - Trunk Electrics"),listOf("Električni prtljažnik i podržan modul")),
        f("comfort.start_stop_memory","Komfor","Start/Stop Memory","Pamćenje zadnjeg stanja samo ako je tvornički podržano.",FeatureKind.ADAPTATION,FeatureRisk.MEDIUM,listOf("01 - Engine","08 - HVAC"),listOf("Podržana tvornička opcija; bez lažiranja senzora")),
        f("climate.auto_fan","Klima","Fan Speed in AUTO","Prikaz brzine ventilatora u automatskom načinu.",FeatureKind.CODING,FeatureRisk.LOW,listOf("08 - HVAC"),listOf("Podržan Climatronic softver")),
        f("climate.memory","Klima","Climate Memory","Pamćenje zadnjih postavki klimatizacije gdje je podržano.",FeatureKind.ADAPTATION,FeatureRisk.LOW,listOf("08 - HVAC"),listOf("Podržan HVAC kanal")),
        f("infotainment.start_logo","MMI / Infotainment","MMI Start Screen Logo","Promjena početnog logotipa među tvornički dostupnim resursima.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("5F - Information Electronics"),listOf("Kompatibilan infotainment i resursi")),
        f("infotainment.welcome_sound","MMI / Infotainment","Welcome Sound","Zvuk dobrodošlice ako ga infotainment podržava.",FeatureKind.CODING,FeatureRisk.LOW,listOf("5F - Information Electronics"),listOf("Podržan infotainment dataset")),
        f("infotainment.menu","MMI / Infotainment","Additional MMI Menus","Prikaz dodatnih izbornika za tvornički podržane funkcije.",FeatureKind.CODING,FeatureRisk.MEDIUM,listOf("5F - Information Electronics"),listOf("Funkcija mora postojati u softveru i pripadajućem modulu")),
        f("adas.sign_recognition","Asistencije","Traffic Sign Recognition","Prikaz prometnih znakova uz potrebnu kameru i softver.",FeatureKind.RETROFIT,FeatureRisk.HIGH,listOf("A5 - Front Sensor","17 - Instruments","5F - Information Electronics"),listOf("Kamera, licenca/dataset gdje je potreban, kalibracija")),
        f("adas.lane_assist","Asistencije","Lane Assist","Pomoć pri zadržavanju trake uz tvorničku kameru i kalibraciju.",FeatureKind.RETROFIT,FeatureRisk.HIGH,listOf("A5 - Front Sensor","44 - Steering Assist"),listOf("Kamera, kompatibilan servo sustav i kalibracija")),
        f("adas.high_beam","Asistencije","High Beam Assist","Automatsko upravljanje dugim svjetlima.",FeatureKind.RETROFIT,FeatureRisk.HIGH,listOf("A5 - Front Sensor","09 - Central Electrics"),listOf("Kompatibilna kamera i svjetla; kalibracija")),
        f("engine.dpf_live","Motor / DPF","DPF Live Data","Čađa, pepeo, diferencijalni tlak, temperature i status regeneracije ako ECU daje podatke.",FeatureKind.LIVE_DATA,FeatureRisk.LOW,listOf("01 - Engine"),listOf("ECU mora izložiti pojedinačne mjerne vrijednosti")),
        f("engine.dpf_regen","Motor / DPF","DPF Service Regeneration","Servisna regeneracija uz stroge uvjete i nadzor.",FeatureKind.SERVICE,FeatureRisk.HIGH,listOf("01 - Engine"),listOf("Tvornički postupak, temperatura, gorivo, ventilacija i bez aktivnih zabrana")),
        f("engine.egr_live","Motor / EGR","EGR Live Data","Zadana/stvarna vrijednost i odstupanje EGR-a ako je dostupno.",FeatureKind.LIVE_DATA,FeatureRisk.LOW,listOf("01 - Engine"),listOf("Podržani ECU mjerni blokovi/DID-ovi")),
        f("engine.turbo_live","Motor / Turbo","Turbo / Boost Live Data","Zadani i stvarni tlak punjenja te upravljanje aktuatorom ako je dostupno.",FeatureKind.LIVE_DATA,FeatureRisk.LOW,listOf("01 - Engine"),listOf("Podržani senzori i ECU mjerni podaci")),
        f("engine.scr_live","Motor / AdBlue","SCR / AdBlue Live Data","Razina, tlak, temperature, NOx i status doziranja ako ECU daje podatke.",FeatureKind.LIVE_DATA,FeatureRisk.LOW,listOf("01 - Engine"),listOf("SCR/AdBlue sustav i podržani ECU podaci")),
        f("transmission.live","Mjenjač / Pogon","Transmission Live Data","Temperatura, stupanj prijenosa i dostupni adaptacijski podaci.",FeatureKind.LIVE_DATA,FeatureRisk.LOW,listOf("02 - Transmission"),listOf("Identificiran mjenjač i podržani parametri")),
        f("transmission.basic_settings","Mjenjač / Pogon","Transmission Basic Settings","Tvorničke osnovne postavke prema servisnom postupku.",FeatureKind.SERVICE,FeatureRisk.HIGH,listOf("02 - Transmission"),listOf("Točan kod mjenjača, uvjeti i servisna dokumentacija")),
        f("brakes.epb_service","Kočnice / Servis","EPB Brake Pad Service","Servisni način električne parkirne kočnice.",FeatureKind.SERVICE,FeatureRisk.HIGH,listOf("03 - ABS","53 - Parking Brake"),listOf("Točan EPB/ABS modul i tvornički servisni postupak")),
        f("battery.registration","Elektrika / Akumulator","Battery Registration","Registracija zamijenjenog akumulatora i odgovarajućih podataka.",FeatureKind.SERVICE,FeatureRisk.MEDIUM,listOf("19 - CAN Gateway","61 - Battery Regulation"),listOf("Ispravan tip, kapacitet i tehnologija akumulatora")),
        f("service.interval","Servis","Service Interval Reset","Reset servisnog intervala nakon obavljenog servisa.",FeatureKind.SERVICE,FeatureRisk.MEDIUM,listOf("17 - Instruments","SRI"),listOf("Servis mora stvarno biti obavljen")),
        f("steering.calibration","Servis","Steering Angle Calibration","Kalibracija senzora kuta upravljača prema tvorničkom postupku.",FeatureKind.SERVICE,FeatureRisk.HIGH,listOf("03 - ABS","44 - Steering Assist"),listOf("Uvjeti vozila i točan servisni postupak")),
        f("tpms.live","Gume / TPMS","Tlak u gumama (TPMS)","Pokušaj očitanja tlaka, temperature, ID-a senzora i stanja svakog kotača iz TPMS/ABS modula. Kod indirektnog TPMS-a pojedinačni tlakovi možda nisu dostupni.",FeatureKind.LIVE_DATA,FeatureRisk.LOW,listOf("65 - Tire Pressure","03 - ABS Brakes","19 - CAN Gateway"),listOf("Identificiran TPMS sustav; podržani mjerni podaci; senzori i modul moraju izlagati stvarne vrijednosti"))
    )

    fun byCategory(category: String): List<VagFeature> = all.filter { it.category == category }

    private fun f(
        id: String, category: String, name: String, description: String,
        kind: FeatureKind, risk: FeatureRisk, modules: List<String>, prerequisites: List<String>
    ) = VagFeature(id, category, name, description, kind, risk, modules, prerequisites)
}

/** A write must remain blocked until every verification is positively established. */
data class CodingPreflight(
    val moduleIdentified: Boolean,
    val exactFeatureSupported: Boolean,
    val originalValueBackedUp: Boolean,
    val ignitionOn: Boolean,
    val engineRunning: Boolean,
    val batteryVoltage: Double?,
    val diagnosticSessionReady: Boolean,
    val securityAccessGranted: Boolean
)

object CodingSafety {
    fun blockingReasons(check: CodingPreflight): List<String> = buildList {
        if (!check.moduleIdentified) add("Upravljačka jedinica nije pouzdano identificirana.")
        if (!check.exactFeatureSupported) add("Podrška točno ove funkcije nije potvrđena.")
        if (!check.originalValueBackedUp) add("Izvorna vrijednost nije spremljena.")
        if (!check.ignitionOn) add("Kontakt mora biti uključen prema postupku.")
        if (check.engineRunning) add("Motor mora biti ugašen za ovu vrstu kodiranja.")
        if (check.batteryVoltage == null || !check.batteryVoltage.isFinite()) {
            add("Napon akumulatora nije valjano očitan.")
        } else if (check.batteryVoltage < 12.2) {
            add("Napon akumulatora je prenizak za sigurno kodiranje (potrebno najmanje 12,2 V).")
        }
        if (!check.diagnosticSessionReady) add("Dijagnostička sesija nije spremna.")
        if (!check.securityAccessGranted) add("Potrebna sigurnosna autorizacija nije potvrđena.")
    }
}
