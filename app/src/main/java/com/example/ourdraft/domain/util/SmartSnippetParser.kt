package com.example.ourdraft.domain.util

import java.text.NumberFormat
import java.util.Locale

data class SmartSnippetResult(
    val totalNominal: Long? = null,
    val nominalCount: Int = 0,
    val phoneNumbers: List<String> = emptyList()
) {
    fun formattedTotal(): String? {
        val total = totalNominal ?: return null
        val formatter = NumberFormat.getInstance(Locale("in", "ID"))
        return "Total: Rp ${formatter.format(total)}"
    }
}

/**
 * Mengekstrak nominal/harga dan nomor telepon Indonesia (08... / +62...) dari teks catatan.
 */
object SmartSnippetParser {

    private val phoneRegex = Regex("""(?<!\d)(?:\+62|08)[\d\s-]{7,15}\d(?!\d)""")
    private val nominalRegex = Regex("""(?i)(?:rp\.?\s*(\d+(?:\.\d{3})*)|(\d{1,3}(?:\.\d{3})+|\d{4,}))(?!\d)""")

    fun parse(text: String): SmartSnippetResult {
        if (text.isBlank()) return SmartSnippetResult()

        val phones = phoneRegex.findAll(text)
            .mapNotNull { normalizeToWaNumber(it.value) }
            .distinct()
            .toList()

        // Hapus nomor telepon terlebih dahulu agar tidak ikut terdeteksi sebagai nominal harga
        val textWithoutPhones = phoneRegex.replace(text, " ")

        val nominals = nominalRegex.findAll(textWithoutPhones)
            .mapNotNull { match ->
                val rawDigits = (match.groupValues[1].ifEmpty { match.groupValues[2] }).replace(".", "")
                rawDigits.toLongOrNull()?.takeIf { it > 0L }
            }
            .toList()

        val total = if (nominals.size > 1) nominals.sum() else null

        return SmartSnippetResult(
            totalNominal = total,
            nominalCount = nominals.size,
            phoneNumbers = phones
        )
    }

    private fun normalizeToWaNumber(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        val normalized = when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            else -> return null
        }
        return if (normalized.length in 10..15) normalized else null
    }

    /**
     * Mengubah angka nominal polos (min. 4 digit, bukan nomor HP/tahun/sudah berformat Rp)
     * menjadi format "Rp 45.000".
     */
    fun formatNominalsToRupiah(text: String): String {
        val formatter = NumberFormat.getInstance(Locale("in", "ID"))
        val bareNominalRegex = Regex("""(?<!\d)(?<!rp\s)(?<!rp)(?<!\+)(\d{4,})(?!\d)""", RegexOption.IGNORE_CASE)
        return bareNominalRegex.replace(text) { match ->
            val raw = match.groupValues[1]
            // Abaikan nomor HP Indonesia (08...) atau tahun 1900-2099
            if (raw.startsWith("08") || raw.startsWith("62")) return@replace match.value
            val value = raw.toLongOrNull() ?: return@replace match.value
            if (value in 1900L..2099L) return@replace match.value
            "Rp ${formatter.format(value)}"
        }
    }
}
