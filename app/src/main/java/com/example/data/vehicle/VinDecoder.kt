package com.example.data.vehicle

import java.util.Locale

data class VinDecodeResult(
    val normalizedVin: String,
    val isValidLength: Boolean,
    val hasValidCharacters: Boolean,
    val isCheckDigitValid: Boolean,
    val expectedCheckDigit: Char?,
    val actualCheckDigit: Char?,
    val wmi: String,
    val manufacturerLabel: String,
    val vds: String,
    val modelYearLabel: String,
    val plantCode: String,
    val serialNumber: String,
    val isBydWmi: Boolean,
    val summaryMessage: String
) {
    val isFullyValid: Boolean
        get() = isValidLength && hasValidCharacters && isCheckDigitValid
}

/**
 * Pure local ISO 3779 VIN validator and basic decoder.
 * Does NOT contact any remote server and does NOT fabricate factory trim or cloud telemetry.
 */
object VinDecoder {
    private val INVALID_VIN_CHARS = setOf('I', 'O', 'Q')

    private val WEIGHTS = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)

    private val TRANSLITERATION: Map<Char, Int> = mapOf(
        'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
        'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9,
        'S' to 2, 'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9
    )

    // Standard ISO 3779 30-year cycle (mapped to modern BYD EV/DM-i era 2010-2030+)
    private val MODEL_YEAR_MAP: Map<Char, Int> = mapOf(
        'A' to 2010, 'B' to 2011, 'C' to 2012, 'D' to 2013, 'E' to 2014,
        'F' to 2015, 'G' to 2016, 'H' to 2017, 'J' to 2018, 'K' to 2019,
        'L' to 2020, 'M' to 2021, 'N' to 2022, 'P' to 2023, 'R' to 2024,
        'S' to 2025, 'T' to 2026, 'V' to 2027, 'W' to 2028, 'X' to 2029,
        'Y' to 2030
    )

    fun normalize(raw: String): String =
        raw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }

    fun decode(raw: String): VinDecodeResult {
        val vin = normalize(raw)
        val validLength = vin.length == 17
        val validChars = vin.all { ch -> (ch in '0'..'9') || (ch in 'A'..'Z' && ch !in INVALID_VIN_CHARS) }

        if (!validLength) {
            return VinDecodeResult(
                normalizedVin = vin,
                isValidLength = false,
                hasValidCharacters = validChars,
                isCheckDigitValid = false,
                expectedCheckDigit = null,
                actualCheckDigit = null,
                wmi = vin.take(3),
                manufacturerLabel = "Eksik (17 karakter gerekli)",
                vds = "",
                modelYearLabel = "-",
                plantCode = "-",
                serialNumber = "-",
                isBydWmi = false,
                summaryMessage = "VIN 17 karakter olmalıdır (${vin.length}/17 girildi)."
            )
        }

        if (!validChars) {
            return VinDecodeResult(
                normalizedVin = vin,
                isValidLength = true,
                hasValidCharacters = false,
                isCheckDigitValid = false,
                expectedCheckDigit = null,
                actualCheckDigit = vin[8],
                wmi = vin.substring(0, 3),
                manufacturerLabel = "Geçersiz karakter",
                vds = vin.substring(3, 8),
                modelYearLabel = "-",
                plantCode = vin[10].toString(),
                serialNumber = vin.substring(11, 17),
                isBydWmi = false,
                summaryMessage = "ISO 3779 gereği VIN içinde I, O ve Q harfleri bulunamaz."
            )
        }

        val expected = computeCheckDigit(vin)
        val actual = vin[8]
        val checkValid = expected == actual

        val wmi = vin.substring(0, 3)
        val isByd = wmi == "LGX" || wmi == "LC0"
        val manufacturer = when (wmi) {
            "LGX" -> "BYD Auto Co., Ltd. (Çin Üretim)"
            "LC0" -> "BYD Auto Industry Co., Ltd. (Çin)"
            else -> "Diğer Üretici ($wmi)"
        }

        val yearCode = vin[9]
        val yearLabel = MODEL_YEAR_MAP[yearCode]?.let { "$it (Kod: $yearCode)" } ?: "Kod: $yearCode"

        val summary = buildString {
            if (checkValid) {
                append("ISO 3779 doğrulama hanesi geçerli ($actual).")
            } else {
                append("Uyarı: 9. hane $actual ancak ISO 3779 hesaplaması $expected veriyor.")
            }
            if (!isByd) {
                append(" Üretici kodu ($wmi) standart BYD kodu (LGX/LC0) değil.")
            }
        }

        return VinDecodeResult(
            normalizedVin = vin,
            isValidLength = true,
            hasValidCharacters = true,
            isCheckDigitValid = checkValid,
            expectedCheckDigit = expected,
            actualCheckDigit = actual,
            wmi = wmi,
            manufacturerLabel = manufacturer,
            vds = vin.substring(3, 8),
            modelYearLabel = yearLabel,
            plantCode = vin[10].toString(),
            serialNumber = vin.substring(11, 17),
            isBydWmi = isByd,
            summaryMessage = summary
        )
    }

    private fun computeCheckDigit(vin: String): Char {
        var sum = 0
        for (i in 0 until 17) {
            val ch = vin[i]
            val value = if (ch in '0'..'9') {
                ch - '0'
            } else {
                TRANSLITERATION[ch] ?: 0
            }
            sum += value * WEIGHTS[i]
        }
        val remainder = sum % 11
        return if (remainder == 10) 'X' else ('0' + remainder)
    }
}
