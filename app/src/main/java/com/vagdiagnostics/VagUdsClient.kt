package com.vagdiagnostics

import java.util.Locale

/**
 * Read-only UDS transport for a conventional 11-bit CAN physical request ID.
 *
 * The ELM327 handles CAN framing/ISO-TP when automatic formatting and flow
 * control are enabled. This class never sends ECU write services.
 */
data class UdsDidValue(val did: String, val valueHex: String, val text: String?)

data class UdsEcuIdentity(
    val requestId: String,
    val responseId: String,
    val vin: String?,
    val ecuName: String?,
    val sparePartNumber: String?,
    val softwareVersion: String?,
    val rawResponses: Map<String, String>
)

class VagUdsClient(private val elm: Elm327Client) {
    fun readEngineIdentity(): UdsEcuIdentity {
        val raw = linkedMapOf<String, String>()
        try {
            // Keep the adapter's detected protocol; only configure CAN display
            // and ISO-TP handling. 7E0 is the standard physical engine request
            // address used by OBD CAN vehicles, not a universal VAG module map.
            elm.command("ATH1")
            elm.command("ATCAF1")
            elm.command("ATCFC1")
            elm.command("ATSH7E0")
            val vin = readDid("F190").also { raw["F190"] = it }
            val part = readDid("F187").also { raw["F187"] = it }
            val software = readDid("F189").also { raw["F189"] = it }
            val ecu = readDid("F197").also { raw["F197"] = it }
            return UdsEcuIdentity(
                requestId = "7E0",
                responseId = "7E8",
                vin = decodeAsciiDid(vin),
                ecuName = decodeAsciiDid(ecu),
                sparePartNumber = decodeAsciiDid(part),
                softwareVersion = decodeAsciiDid(software),
                rawResponses = raw
            )
        } finally {
            // Restore the standard OBD display mode used by the rest of the app.
            runCatching { elm.command("ATH0") }
            runCatching { elm.command("ATSH7DF") }
        }
    }

    /** Reads one UDS DID (service 0x22). No session changes or security unlocks. */
    fun readDid(did: String): String {
        require(did.matches(Regex("[0-9A-Fa-f]{4}"))) { "DID mora imati četiri heksadekadske znamenke." }
        val response = elm.command("22" + did.uppercase(Locale.US), 10000)
        return extractDidPayload(response, did)
    }

    companion object {
        /**
         * Extracts bytes following a positive 0x62 response for the requested DID.
         * Accepts ELM output with or without CAN headers and ISO-TP PCI bytes.
         */
        fun extractDidPayload(response: String, did: String): String {
            val target = "62" + did.uppercase(Locale.US)
            val hex = response.uppercase(Locale.US).replace(Regex("[^0-9A-F]"), "")
            val index = hex.indexOf(target)
            if (index < 0) return ""
            return hex.substring(index + target.length)
                .takeWhile { it in "0123456789ABCDEF" }
                .let { it.substring(0, it.length - it.length % 2) }
        }

        fun decodeAsciiDid(payload: String): String? {
            if (payload.isBlank()) return null
            val bytes = payload.chunked(2).mapNotNull { it.toIntOrNull(16) }
            val value = bytes.map { it.toChar() }.joinToString("").trim('\u0000', ' ', '\r', '\n')
            return value.takeIf { it.isNotBlank() && it.all { c -> c.isLetterOrDigit() || c in " ._-/()" } }
        }
    }
}
