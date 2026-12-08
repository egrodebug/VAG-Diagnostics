package com.vagdiagnostics

/**
 * Executable routing table for every catalogue item.
 *
 * The registry deliberately separates a feature's application-side routine from
 * the vehicle-specific coding bytes. VAG adaptation identifiers and values vary
 * by ECU software/dataset; unknown bytes are never guessed or transmitted.
 */
enum class RoutineMode { READ_LIVE_DATA, CODING, ADAPTATION, SERVICE, RETROFIT }
enum class RoutineReadiness { DISCOVERY_ONLY, VEHICLE_DATA_REQUIRED, BLOCKED_UNSAFE }

data class FeatureRoutine(
    val featureId: String,
    val mode: RoutineMode,
    val targetModules: List<String>,
    val readOnlyFirst: Boolean,
    val requiresExactEcuDataset: Boolean,
    val notes: String
)

data class RoutineAssessment(
    val routine: FeatureRoutine,
    val readiness: RoutineReadiness,
    val message: String
)

object VagFunctionRegistry {
    private val routines: Map<String, FeatureRoutine> = listOf(
        routine("cluster.needle_sweep", RoutineMode.CODING, "17 - Instruments", "Read coding/adaptation first; only use a verified cluster channel."),
        routine("cluster.lap_timer", RoutineMode.CODING, "17 - Instruments", "Check cluster software and oil-temperature source."),
        routine("cluster.refuel", RoutineMode.CODING, "17 - Instruments", "Check supported display and fuel-range data."),
        routine("cluster.layout", RoutineMode.CODING, "17 - Instruments", "Require exact Virtual Cockpit dataset and supported layout."),
        routine("cluster.logo", RoutineMode.CODING, "17 - Instruments", "Only select logo resources already present in the ECU."),
        routine("cluster.boost", RoutineMode.CODING, "17 - Instruments", "Verify live-data source and cluster display capability."),
        routine("lighting.scandinavian", RoutineMode.CODING, "09 - Central Electrics", "Read lamp configuration and legal-market variant first."),
        routine("lighting.drl_menu", RoutineMode.CODING, "09 - Central Electrics", "Check BCM and infotainment menu compatibility."),
        routine("lighting.cornering", RoutineMode.CODING, "09 - Central Electrics", "Verify lamp hardware and output configuration."),
        routine("lighting.coming_home", RoutineMode.ADAPTATION, "09 - Central Electrics", "Discover exact adaptation channels and current values."),
        routine("lighting.rear_drl", RoutineMode.CODING, "09 - Central Electrics", "Verify rear lamp configuration and legal requirements."),
        routine("lighting.comfort_indicators", RoutineMode.ADAPTATION, "09 - Central Electrics", "Read current comfort-indicator adaptation."),
        routine("comfort.mirror_fold", RoutineMode.CODING, "09 - Central Electrics", "Verify folding mirror hardware and door modules."),
        routine("comfort.mirror_dip", RoutineMode.CODING, "52 - Passenger Door", "Verify mirror motor and memory support."),
        routine("comfort.remote_windows", RoutineMode.CODING, "09 - Central Electrics", "Verify remote-control and window module support."),
        routine("comfort.rain_close", RoutineMode.CODING, "09 - Central Electrics", "Verify rain sensor and window module support."),
        routine("comfort.acoustic_lock", RoutineMode.CODING, "09 - Central Electrics", "Verify factory alarm/sounder and legal requirements."),
        routine("comfort.auto_lock", RoutineMode.ADAPTATION, "09 - Central Electrics", "Discover exact locking adaptation channels."),
        routine("comfort.tailgate", RoutineMode.ADAPTATION, "6D - Trunk Electrics", "Verify powered tailgate hardware and exact ECU dataset."),
        routine("comfort.start_stop_memory", RoutineMode.ADAPTATION, "01 - Engine", "Only use a factory-supported memory option; no sensor spoofing."),
        routine("climate.auto_fan", RoutineMode.CODING, "08 - HVAC", "Verify Climatronic software and display capability."),
        routine("climate.memory", RoutineMode.ADAPTATION, "08 - HVAC", "Discover supported climate adaptation channels."),
        routine("infotainment.start_logo", RoutineMode.CODING, "5F - Information Electronics", "Use only installed OEM resources."),
        routine("infotainment.welcome_sound", RoutineMode.CODING, "5F - Information Electronics", "Verify the sound option exists in this infotainment dataset."),
        routine("infotainment.menu", RoutineMode.CODING, "5F - Information Electronics", "Verify menu item dependencies and installed hardware."),
        routine("adas.sign_recognition", RoutineMode.RETROFIT, "A5 - Front Sensor", "Requires camera, calibration and compatible datasets."),
        routine("adas.lane_assist", RoutineMode.RETROFIT, "A5 - Front Sensor", "Requires compatible camera/steering hardware and calibration."),
        routine("adas.high_beam", RoutineMode.RETROFIT, "A5 - Front Sensor", "Requires compatible camera and lighting hardware."),
        routine("engine.dpf_live", RoutineMode.READ_LIVE_DATA, "01 - Engine", "Read only ECU-exposed DPF measuring values; no estimated values."),
        routine("engine.dpf_regen", RoutineMode.SERVICE, "01 - Engine", "Service routine requires exact ECU procedure and live safety monitoring."),
        routine("engine.egr_live", RoutineMode.READ_LIVE_DATA, "01 - Engine", "Read requested/actual EGR values exposed by this ECU."),
        routine("engine.turbo_live", RoutineMode.READ_LIVE_DATA, "01 - Engine", "Read requested/actual boost and actuator data exposed by this ECU."),
        routine("engine.scr_live", RoutineMode.READ_LIVE_DATA, "01 - Engine", "Read SCR/AdBlue/NOx values exposed by this ECU."),
        routine("transmission.live", RoutineMode.READ_LIVE_DATA, "02 - Transmission", "Read only values exposed by the identified gearbox ECU."),
        routine("transmission.basic_settings", RoutineMode.SERVICE, "02 - Transmission", "Requires exact gearbox code and OEM service procedure."),
        routine("brakes.epb_service", RoutineMode.SERVICE, "03 - ABS", "Requires exact EPB procedure and mechanical safety conditions."),
        routine("battery.registration", RoutineMode.SERVICE, "19 - CAN Gateway", "Read battery identity first; write only verified replacement data."),
        routine("service.interval", RoutineMode.SERVICE, "17 - Instruments", "Read current service values; reset only after completed service."),
        routine("steering.calibration", RoutineMode.SERVICE, "03 - ABS", "Requires exact calibration procedure and vehicle conditions."),
        routine("tpms.live", RoutineMode.READ_LIVE_DATA, "65 - Tire Pressure", "Read real per-wheel pressure/temperature/sensor status when exposed; indirect TPMS may not provide individual pressure.")
    ).associateBy { it.featureId }

    fun routine(featureId: String): FeatureRoutine? = routines[featureId]

    fun assess(featureId: String, ecuIdentified: Boolean, exactDatasetKnown: Boolean): RoutineAssessment? {
        val routine = routines[featureId] ?: return null
        val readiness = when {
            routine.mode == RoutineMode.READ_LIVE_DATA && !ecuIdentified ->
                RoutineReadiness.DISCOVERY_ONLY
            !ecuIdentified -> RoutineReadiness.DISCOVERY_ONLY
            routine.requiresExactEcuDataset && !exactDatasetKnown ->
                RoutineReadiness.VEHICLE_DATA_REQUIRED
            else -> RoutineReadiness.VEHICLE_DATA_REQUIRED
        }
        val message = when (readiness) {
            RoutineReadiness.DISCOVERY_ONLY -> "Prvo treba pronaći i identificirati odgovarajući modul. Naredba za promjenu nije poslana."
            RoutineReadiness.VEHICLE_DATA_REQUIRED -> "Rutina postoji, ali treba očitati stvarni ECU/dataset i potvrditi točan kanal ili mjernu vrijednost. Nema izmišljenih naredbi."
            RoutineReadiness.BLOCKED_UNSAFE -> "Postupak je blokiran sigurnosnom provjerom."
        }
        return RoutineAssessment(routine, readiness, message)
    }

    private fun routine(
        id: String,
        mode: RoutineMode,
        module: String,
        notes: String
    ) = FeatureRoutine(
        featureId = id,
        mode = mode,
        targetModules = listOf(module),
        readOnlyFirst = true,
        requiresExactEcuDataset = mode != RoutineMode.READ_LIVE_DATA,
        notes = notes
    )
}
