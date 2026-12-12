package com.example.ourdraft.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartSnippetParserTest {

    @Test
    fun parse_multipleNominals_returnsTotal() {
        val text = "Beli kopi Rp 25.000, makan siang 45.000, parkir 5000"
        val result = SmartSnippetParser.parse(text)

        assertEquals(3, result.nominalCount)
        assertEquals(75_000L, result.totalNominal)
        assertEquals("Total: Rp 75.000", result.formattedTotal())
    }

    @Test
    fun parse_singleNominal_returnsNullTotal() {
        val text = "Harga buku Rp 80.000"
        val result = SmartSnippetParser.parse(text)

        assertEquals(1, result.nominalCount)
        assertNull(result.totalNominal)
    }

    @Test
    fun parse_indonesianPhones_normalizesAndExcludesFromNominals() {
        val text = "Hubungi Andi 0812-3456-7890 atau +62 813 9988 7766. Ongkir 15.000 + 10.000"
        val result = SmartSnippetParser.parse(text)

        assertEquals(listOf("6281234567890", "6281399887766"), result.phoneNumbers)
        assertEquals(25_000L, result.totalNominal)
    }

    @Test
    fun formatNominalsToRupiah_formatsPricesAndPreservesPhonesAndYears() {
        val input = "Beli tas 45000 tahun 2026 hubungi 08123456789, sudah Rp 10.000"
        val formatted = SmartSnippetParser.formatNominalsToRupiah(input)

        assertEquals("Beli tas Rp 45.000 tahun 2026 hubungi 08123456789, sudah Rp 10.000", formatted)
    }
}
