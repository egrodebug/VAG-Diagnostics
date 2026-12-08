
package com.vagdiagnostics

import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

class Elm327Client(
    private val input: InputStream,
    private val output: OutputStream
) {

    @Synchronized
    fun command(
        command: String,
        timeoutMs: Long = 4000
    ): String {

        output.write((command.trim() + "\r").toByteArray(Charsets.US_ASCII))
        output.flush()

        val response = StringBuilder()
        val buffer = ByteArray(256)
        val start = System.currentTimeMillis()

        while (System.currentTimeMillis() - start < timeoutMs) {
            val available = input.available()

            if (available > 0) {
                val count = input.read(
                    buffer,
                    0,
                    minOf(buffer.size, available)
                )

                if (count > 0) {
                    response.append(
                        String(buffer, 0, count, Charsets.US_ASCII)
                    )

                    if (response.contains(">")) break
                }
            } else {
                Thread.sleep(20)
            }
        }

        return response.toString()
            .replace(">", "")
            .replace("\r", "\n")
            .trim()
    }

    fun initialize(): String {
        val commands = listOf(
            "ATZ",
            "ATE0",
            "ATL0",
            "ATS0",
            "ATH0",
            "ATSP0"
        )

        val results = StringBuilder()

        for (cmd in commands) {
            results.append("$cmd\n")
            results.append(command(cmd, 6000))
            results.append("\n\n")
        }

        return results.toString()
    }

    fun adapterVersion() = command("ATI")
    fun protocol() = command("ATDP")
    fun voltage() = command("ATRV")

    fun vin() = command("0902", 10000)

    fun storedFaultCodes() = command("03", 10000)
    fun pendingFaultCodes() = command("07", 10000)
    fun permanentFaultCodes() = command("0A", 10000)

    fun supportedPids() = command("0100")

    fun rpm() = command("010C")
    fun speed() = command("010D")
    fun coolantTemperature() = command("0105")
    fun intakeTemperature() = command("010F")
    fun engineLoad() = command("0104")
    fun throttlePosition() = command("0111")
    fun mafAirFlow() = command("0110")
    fun fuelPressure() = command("010A")
    fun readiness() = command("0101")

    fun liveData(): Map<String, String> {
        return linkedMapOf(
            "Engine RPM" to rpm(),
            "Vehicle speed" to speed(),
            "Coolant temperature" to coolantTemperature(),
            "Intake temperature" to intakeTemperature(),
            "Engine load" to engineLoad(),
            "Throttle position" to throttlePosition(),
            "MAF air flow" to mafAirFlow()
        )
    }

    companion object {

        private fun bytes(
            response: String,
            header: String
        ): List<Int> {

            val clean = response
                .uppercase(Locale.US)
                .replace(Regex("[^0-9A-F]"), "")

            val index = clean.indexOf(header)

            if (index < 0) return emptyList()

            val data = clean.substring(index + header.length)

            if (data.length < 2) return emptyList()

            return data.chunked(2)
                .filter { it.length == 2 }
                .mapNotNull { it.toIntOrNull(16) }
        }

        fun decodeRpm(response: String): Int? {
            val b = bytes(response, "410C")
            if (b.size < 2) return null
            return (b[0] * 256 + b[1]) / 4
        }

        fun decodeSpeed(response: String): Int? {
            return bytes(response, "410D").firstOrNull()
        }

        fun decodeCoolant(response: String): Int? {
            return bytes(response, "4105")
                .firstOrNull()?.minus(40)
        }

        fun decodePercentage(
            response: String,
            header: String
        ): Double? {
            return bytes(response, header)
                .firstOrNull()
                ?.let { it * 100.0 / 255.0 }
        }

        fun formatNumber(value: Double): String {
            return String.format(Locale.US, "%.1f", value)
        }
    }
}
