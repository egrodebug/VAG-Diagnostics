package com.vagdiagnostics

import java.util.Locale

data class PidValue(
    val pid: String,
    val name: String,
    val value: String,
    val raw: String,
    val available: Boolean
)

object DiagnosticCodec {
    private val pidSpecs = listOf(
        Triple("04", "Opterećenje motora", "%"),
        Triple("05", "Temperatura rashladne tekućine", "°C"),
        Triple("06", "Kratkoročna korekcija goriva", "%"),
        Triple("07", "Dugoročna korekcija goriva", "%"),
        Triple("0A", "Tlak goriva", "kPa"),
        Triple("0B", "Tlak usisne grane", "kPa"),
        Triple("0C", "Broj okretaja motora", "o/min"),
        Triple("0D", "Brzina vozila", "km/h"),
        Triple("0E", "Kut predpaljenja", "°"),
        Triple("0F", "Temperatura usisnog zraka", "°C"),
        Triple("10", "Protok zraka MAF", "g/s"),
        Triple("11", "Položaj zaklopke", "%"),
        Triple("1F", "Vrijeme rada motora", "s"),
        Triple("2C", "Naredba EGR-a", "%"),
        Triple("2D", "Pogreška EGR-a", "%"),
        Triple("33", "Atmosferski tlak", "kPa"),
        Triple("42", "Napon upravljačkog modula", "V"),
        Triple("46", "Vanjska temperatura", "°C"),
        Triple("5C", "Temperatura motora", "°C"),
        Triple("5E", "Potrošnja goriva", "L/h"),
        Triple("2F", "Razina goriva", "%")
    )

    fun supportedPids(client: Elm327Client): Set<String> {
        val supported = linkedSetOf<String>()
        var base = 0x00
        while (base <= 0xC0) {
            val response = client.command("01%02X".format(Locale.US, base))
            val bytes = payload(response, "41%02X".format(Locale.US, base))
            // A missing/short response ends discovery; never guess support.
            if (bytes.size < 4) break

            for (bit in 0 until 32) {
                val pid = base + bit + 1
                if ((bytes[bit / 8] and (1 shl (7 - bit % 8))) != 0 && pid <= 0xC0) {
                    supported.add("%02X".format(Locale.US, pid))
                }
            }

            // The most significant bit of the final bitmap byte announces
            // whether the next 0x20 PID range is supported.
            if ((bytes[3] and 0x01) == 0) break
            base += 0x20
        }
        return supported
    }

    fun readCommonPids(client: Elm327Client): List<PidValue> {
        val supported = supportedPids(client)
        val results = mutableListOf<PidValue>()
        for ((pid, name, unit) in pidSpecs) {
            if (pid !in supported) continue
            val raw = client.command("01$pid")
            val decoded = decodePid(pid, raw)
            results.add(
                PidValue(pid, name, decoded?.let { format(it) + " $unit" } ?: "Nema valjanog odgovora", raw, decoded != null)
            )
        }
        return results
    }

    fun decodePid(pid: String, response: String): Double? {
        val data = payload(response, "41$pid")
        if (data.isEmpty()) return null
        val a = data.getOrNull(0) ?: return null
        val b = data.getOrNull(1) ?: 0
        val c = data.getOrNull(2) ?: 0
        val d = data.getOrNull(3) ?: 0
        return when (pid.uppercase(Locale.US)) {
            "04", "11", "2C", "2F" -> a * 100.0 / 255.0
            "05", "0F", "46", "5C" -> (a - 40).toDouble()
            "06", "07", "2D" -> (a - 128) * 100.0 / 128.0
            "0A" -> (a * 3).toDouble()
            "0B", "33" -> a.toDouble()
            "0C" -> (a * 256.0 + b) / 4.0
            "0D" -> a.toDouble()
            "0E" -> a / 2.0 - 64.0
            "10" -> (a * 256.0 + b) / 100.0
            "1F" -> (a * 256.0 + b).toDouble()
            "42" -> (a * 256.0 + b) / 1000.0
            "5E" -> (a * 256.0 + b) / 20.0
            else -> null
        }
    }

    fun decodeVin(response: String): String? {
        val hex = response.uppercase(Locale.US).replace(Regex("[^0-9A-F]"), "")
        val marker = hex.indexOf("4902")
        if (marker < 0) return null
        val data = hex.substring(marker + 4)
        val bytes = data.chunked(2).mapNotNull { it.takeIf { s -> s.length == 2 }?.toIntOrNull(16) }
        val vin = bytes.mapNotNull { it.takeIf { b -> b in 0x20..0x7E }?.toChar() }.joinToString("")
            .filter { it.isLetterOrDigit() }
        return vin.takeIf { it.length == 17 }
    }

    fun decodeDtcs(response: String): List<String> {
        val result = linkedSetOf<String>()
        val lines = response.uppercase(Locale.US).lines()
        for (line in lines) {
            val clean = line.replace(Regex("[^0-9A-F]"), "")
            val marker = listOf("43", "47", "4A").firstOrNull { clean.contains(it) } ?: continue
            val start = clean.indexOf(marker) + marker.length
            val data = clean.substring(start)
            // DTC payloads are pairs of bytes. Ignore incomplete trailing data
            // and zero padding, but do not drop the first nibble of the first DTC.
            data.chunked(4).forEach { pair ->
                if (pair.length != 4) return@forEach
                val value = pair.toIntOrNull(16) ?: return@forEach
                if (value == 0) return@forEach
                val family = when ((value shr 14) and 0x03) {
                    0 -> "P"
                    1 -> "C"
                    2 -> "B"
                    else -> "U"
                }
                val digit = (value shr 12) and 0x03
                val code = family + digit + "%03X".format(Locale.US, value and 0x0FFF)
                result.add(code)
            }
        }
        return result.toList()
    }

    fun dtcDescription(code: String): String {
        val common = mapOf(
            "P0100" to "Krug mjerača protoka zraka (MAF)",
            "P0101" to "Raspon / performanse MAF senzora",
            "P0102" to "Nizak signal MAF senzora",
            "P0103" to "Visok signal MAF senzora",
            "P0110" to "Krug senzora temperature usisnog zraka",
            "P0115" to "Krug senzora temperature rashladne tekućine",
            "P0120" to "Krug senzora položaja zaklopke",
            "P0299" to "Prenizak tlak prednabijanja",
            "P0401" to "Nedovoljan protok EGR sustava",
            "P0402" to "Prevelik protok EGR sustava",
            "P2002" to "Učinkovitost DPF filtra ispod praga",
            "P2463" to "Prekomjerno nakupljanje čađe u DPF-u",
            "P0300" to "Nasumično / višestruko preskakanje paljenja"
        )
        return common[code] ?: "Opis nije dostupan u ugrađenoj bazi; provjeri tvorničku dokumentaciju za ECU."
    }

    private fun payload(response: String, header: String): List<Int> {
        val target = header.uppercase(Locale.US)
        for (line in response.uppercase(Locale.US).lines()) {
            val clean = line.replace(Regex("[^0-9A-F]"), "")
            val index = clean.indexOf(target)
            if (index < 0) continue
            val data = clean.substring(index + target.length)
            return data.chunked(2)
                .takeWhile { it.length == 2 }
                .mapNotNull { it.toIntOrNull(16) }
        }
        return emptyList()
    }

    private fun format(value: Double): String = String.format(Locale.US, "%.1f", value)
}
