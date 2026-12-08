package com.vagdiagnostics

import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

class Elm327Client(
    private val input: InputStream,
    private val output: OutputStream
) {
    @Synchronized
    fun command(command: String, timeoutMs: Long = 4500): String {
        val normalized = command.trim().uppercase(Locale.US)
        require(normalized.matches(Regex("[0-9A-Z ]{1,32}"))) { "Neispravna ELM naredba" }
        output.write((normalized + "\r").toByteArray(Charsets.US_ASCII))
        output.flush()

        val response = StringBuilder()
        val buffer = ByteArray(256)
        val start = System.currentTimeMillis()
        var lastDataAt = 0L
        while (System.currentTimeMillis() - start < timeoutMs) {
            val available = input.available()
            if (available > 0) {
                val count = input.read(buffer, 0, minOf(buffer.size, available))
                if (count > 0) {
                    response.append(String(buffer, 0, count, Charsets.US_ASCII))
                    lastDataAt = System.currentTimeMillis()
                    if (response.contains(">")) break
                }
            } else {
                if (lastDataAt > 0 && System.currentTimeMillis() - lastDataAt > 250) break
                Thread.sleep(15)
            }
        }
        return response.toString()
            .replace(">", "")
            .replace("\r", "\n")
            .replace(Regex("[\\t ]+"), " ")
            .trim()
    }

    fun initialize(): String {
        val commands = listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATAT2", "ATSP0")
        return commands.joinToString("\n") { cmd -> "$cmd\n${command(cmd, 6500)}" }
    }

    fun adapterVersion() = command("ATI")
    fun protocol() = command("ATDP")
    fun voltage() = command("ATRV")
    fun vin() = command("0902", 12000)
    fun storedFaultCodes() = command("03", 12000)
    fun pendingFaultCodes() = command("07", 12000)
    fun permanentFaultCodes() = command("0A", 12000)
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

    companion object {
        private fun bytes(response: String, header: String): List<Int> {
            val clean = response.uppercase(Locale.US).replace(Regex("[^0-9A-F]"), "")
            val index = clean.indexOf(header)
            if (index < 0) return emptyList()
            return clean.substring(index + header.length).chunked(2)
                .takeWhile { it.length == 2 }.mapNotNull { it.toIntOrNull(16) }
        }

        fun decodeRpm(response: String): Int? {
            val b = bytes(response, "410C")
            return if (b.size < 2) null else (b[0] * 256 + b[1]) / 4
        }
        fun decodeSpeed(response: String) = bytes(response, "410D").firstOrNull()
        fun decodeCoolant(response: String) = bytes(response, "4105").firstOrNull()?.minus(40)
        fun decodePercentage(response: String, header: String): Double? =
            bytes(response, header).firstOrNull()?.let { it * 100.0 / 255.0 }
        fun formatNumber(value: Double) = String.format(Locale.US, "%.1f", value)
    }
}
