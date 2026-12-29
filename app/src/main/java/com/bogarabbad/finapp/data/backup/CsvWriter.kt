package com.bogarabbad.finapp.data.backup

/**
 * CSV UTF-8 con BOM para que Excel en Windows respete acentos.
 */
object CsvWriter {
    private const val BOM = "\uFEFF"

    fun write(headers: List<String>, rows: List<List<Any?>>): String {
        val out = StringBuilder()
        out.append(BOM)
        out.append(headers.joinToString(",") { escape(it) })
        out.append("\r\n")
        rows.forEach { row ->
            out.append(row.joinToString(",") { escape(cell(it)) })
            out.append("\r\n")
        }
        return out.toString()
    }

    fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun cell(value: Any?): String {
        return when (value) {
            null -> ""
            is Double -> formatNumber(value)
            is Float -> formatNumber(value.toDouble())
            else -> value.toString()
        }
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0 && value in Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }
}
