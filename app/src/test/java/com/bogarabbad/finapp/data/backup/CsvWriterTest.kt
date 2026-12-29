package com.bogarabbad.finapp.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvWriterTest {
    @Test
    fun escape_quotesCommasAndLineBreaks() {
        assertEquals("hola", CsvWriter.escape("hola"))
        assertEquals("\"a,b\"", CsvWriter.escape("a,b"))
        assertEquals("\"dijo \"\"hola\"\"\"", CsvWriter.escape("dijo \"hola\""))
        assertEquals("\"linea\notra\"", CsvWriter.escape("linea\notra"))
    }

    @Test
    fun write_startsWithBomAndKeepsHeaders() {
        val csv = CsvWriter.write(
            headers = listOf("id", "nombre"),
            rows = listOf(listOf(1, "Café, centro")),
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("id,nombre"))
        assertTrue(csv.contains("1,\"Café, centro\""))
    }
}
