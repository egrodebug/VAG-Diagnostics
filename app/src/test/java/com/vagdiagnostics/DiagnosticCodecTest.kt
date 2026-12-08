package com.vagdiagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticCodecTest {
    @Test
    fun decodesMultipleStoredFaultCodesWithoutDroppingLeadingZero() {
        assertEquals(
            listOf("P0133", "P0200"),
            DiagnosticCodec.decodeDtcs("43 01 33 02 00")
        )
    }

    @Test
    fun ignoresZeroPaddingWhenNoFaultsAreStored() {
        assertTrue(DiagnosticCodec.decodeDtcs("43 00 00 00 00").isEmpty())
    }

    @Test
    fun decodesRpmAndVehicleSpeed() {
        assertEquals(1726.0, DiagnosticCodec.decodePid("0C", "41 0C 1A F8")!!, 0.001)
        assertEquals(60.0, DiagnosticCodec.decodePid("0D", "41 0D 3C")!!, 0.001)
    }

    @Test
    fun codingIsBlockedWithoutModuleSupportAndBackup() {
        val reasons = CodingSafety.blockingReasons(
            CodingPreflight(
                moduleIdentified = true,
                exactFeatureSupported = false,
                originalValueBackedUp = false,
                ignitionOn = true,
                engineRunning = false,
                batteryVoltage = 12.6,
                diagnosticSessionReady = true,
                securityAccessGranted = true
            )
        )
        assertEquals(2, reasons.size)
        assertTrue(reasons.any { it.contains("točno ove funkcije", ignoreCase = true) })
        assertTrue(reasons.any { it.contains("Izvorna vrijednost") })
    }

    @Test
    fun everyCatalogueFeatureHasARegisteredRoutine() {
        val missing = VagFeatureCatalog.all.filter {
            VagFunctionRegistry.routine(it.id) == null
        }
        assertTrue("Missing routines: ${missing.map { it.id }}", missing.isEmpty())
    }

    @Test
    fun codingIsBlockedAtLowBatteryVoltage() {
        val reasons = CodingSafety.blockingReasons(
            CodingPreflight(
                moduleIdentified = true,
                exactFeatureSupported = true,
                originalValueBackedUp = true,
                ignitionOn = true,
                engineRunning = false,
                batteryVoltage = 11.3,
                diagnosticSessionReady = true,
                securityAccessGranted = true
            )
        )
        assertTrue(reasons.any { it.contains("prenizak") })
    }
}
