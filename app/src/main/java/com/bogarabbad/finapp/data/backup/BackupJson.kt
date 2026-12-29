package com.bogarabbad.finapp.data.backup

import com.bogarabbad.finapp.data.settings.AppSettingsSnapshot
import com.bogarabbad.finapp.data.settings.UiMode

/**
 * Serializa y lee el JSON de respaldo sin dependencias extra.
 * Pensado para round-trip de [BackupSnapshot].
 */
object BackupJson {
    fun encode(snapshot: BackupSnapshot): String {
        val root = linkedMapOf<String, Any?>(
            "format" to BackupTables.FORMAT,
            "formatVersion" to snapshot.formatVersion,
            "schemaVersion" to snapshot.schemaVersion,
            "exportedAt" to snapshot.exportedAt,
            "appVersion" to snapshot.appVersion,
            "settings" to linkedMapOf(
                "uiMode" to snapshot.settings.uiMode.name,
                "dashboardCategoriasExcluidasPersonalizado" to
                    snapshot.settings.dashboardCategoriasExcluidasPersonalizado,
                "dashboardCategoriasExcluidasIds" to
                    snapshot.settings.dashboardCategoriasExcluidasIds.sorted(),
            ),
            "tables" to snapshot.tables.mapValues { (_, rows) ->
                rows.map { row -> LinkedHashMap(row) }
            },
        )
        return JsonCodec.stringify(root, pretty = true)
    }

    fun decode(text: String): BackupSnapshot {
        val root = JsonCodec.parse(text) as? Map<*, *>
            ?: throw BackupException("Este archivo no es un respaldo de FinApp.")
        val format = root["format"] as? String
        if (format != BackupTables.FORMAT) {
            throw BackupException("Este archivo no es un respaldo de FinApp.")
        }
        val formatVersion = asInt(root["formatVersion"])
            ?: throw BackupException("El respaldo está incompleto o dañado.")
        if (formatVersion > BackupTables.FORMAT_VERSION) {
            throw BackupException(
                "Este respaldo es de una versión más nueva de FinApp. Actualiza la app para cargarlo.",
            )
        }
        val schemaVersion = asInt(root["schemaVersion"])
            ?: throw BackupException("El respaldo está incompleto o dañado.")
        val settingsMap = root["settings"] as? Map<*, *> ?: emptyMap<Any, Any>()
        val tablesMap = root["tables"] as? Map<*, *>
            ?: throw BackupException("El respaldo está incompleto o dañado.")

        val tables = LinkedHashMap<String, List<LinkedHashMap<String, Any?>>>()
        tablesMap.forEach { (key, value) ->
            val table = key as? String ?: return@forEach
            val rows = value as? List<*>
                ?: throw BackupException("El respaldo está incompleto o dañado.")
            tables[table] = rows.map { row ->
                val map = row as? Map<*, *>
                    ?: throw BackupException("El respaldo está incompleto o dañado.")
                LinkedHashMap<String, Any?>().also { dest ->
                    map.forEach { (col, cell) ->
                        val name = col as? String ?: return@forEach
                        dest[name] = normalizeCell(cell)
                    }
                }
            }
        }

        val excluded = (settingsMap["dashboardCategoriasExcluidasIds"] as? List<*>)
            .orEmpty()
            .mapNotNull { asLong(it) }
            .toSet()

        return BackupSnapshot(
            formatVersion = formatVersion,
            schemaVersion = schemaVersion,
            exportedAt = root["exportedAt"] as? String ?: "",
            appVersion = root["appVersion"] as? String ?: "",
            settings = AppSettingsSnapshot(
                uiMode = UiMode.fromStorage(settingsMap["uiMode"] as? String),
                dashboardCategoriasExcluidasPersonalizado =
                    settingsMap["dashboardCategoriasExcluidasPersonalizado"] as? Boolean ?: false,
                dashboardCategoriasExcluidasIds = excluded,
            ),
            tables = tables,
        )
    }

    fun preview(snapshot: BackupSnapshot): BackupPreview {
        return BackupPreview(
            exportedAt = snapshot.exportedAt,
            schemaVersion = snapshot.schemaVersion,
            cuentas = snapshot.tables["CUENTAS"]?.size ?: 0,
            movimientos = snapshot.tables["MOVIMIENTO"]?.size ?: 0,
            notas = snapshot.tables["DIARIO"]?.size ?: 0,
            planeados = snapshot.tables["MOVIMIENTO_PLANEADO"]?.size ?: 0,
        )
    }

    private fun normalizeCell(value: Any?): Any? {
        return when (value) {
            null -> null
            is Boolean -> if (value) 1L else 0L
            is Int -> value.toLong()
            is Long -> value
            is Double -> if (value % 1.0 == 0.0 && value in Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()) {
                value.toLong()
            } else {
                value
            }
            is Float -> normalizeCell(value.toDouble())
            is String -> value
            else -> value.toString()
        }
    }

    private fun asInt(value: Any?): Int? = asLong(value)?.toInt()

    private fun asLong(value: Any?): Long? {
        return when (value) {
            is Int -> value.toLong()
            is Long -> value
            is Double -> value.toLong()
            is String -> value.toLongOrNull()
            else -> null
        }
    }
}

internal object JsonCodec {
    fun stringify(value: Any?, pretty: Boolean = false): String {
        val out = StringBuilder()
        write(out, value, pretty, 0)
        return out.toString()
    }

    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWs()
        if (!parser.eof()) {
            throw BackupException("El respaldo está incompleto o dañado.")
        }
        return value
    }

    private fun write(out: StringBuilder, value: Any?, pretty: Boolean, indent: Int) {
        when (value) {
            null -> out.append("null")
            is Boolean -> out.append(value)
            is Int, is Long -> out.append(value.toString())
            is Float -> writeNumber(out, value.toDouble())
            is Double -> writeNumber(out, value)
            is String -> writeString(out, value)
            is Map<*, *> -> writeObject(out, value, pretty, indent)
            is Collection<*> -> writeArray(out, value, pretty, indent)
            is Array<*> -> writeArray(out, value.toList(), pretty, indent)
            else -> writeString(out, value.toString())
        }
    }

    private fun writeNumber(out: StringBuilder, value: Double) {
        if (value.isNaN() || value.isInfinite()) {
            out.append("null")
            return
        }
        if (value % 1.0 == 0.0 && value in Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()) {
            out.append(value.toLong())
        } else {
            out.append(value.toString())
        }
    }

    private fun writeString(out: StringBuilder, value: String) {
        out.append('"')
        value.forEach { ch ->
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (ch.code < 0x20) {
                    out.append("\\u%04x".format(ch.code))
                } else {
                    out.append(ch)
                }
            }
        }
        out.append('"')
    }

    private fun writeObject(out: StringBuilder, value: Map<*, *>, pretty: Boolean, indent: Int) {
        out.append('{')
        val entries = value.entries.toList()
        entries.forEachIndexed { index, entry ->
            if (pretty) {
                out.append('\n')
                out.append("  ".repeat(indent + 1))
            }
            writeString(out, entry.key.toString())
            out.append(if (pretty) ": " else ":")
            write(out, entry.value, pretty, indent + 1)
            if (index < entries.lastIndex) out.append(',')
        }
        if (pretty && entries.isNotEmpty()) {
            out.append('\n')
            out.append("  ".repeat(indent))
        }
        out.append('}')
    }

    private fun writeArray(out: StringBuilder, value: Collection<*>, pretty: Boolean, indent: Int) {
        out.append('[')
        val items = value.toList()
        items.forEachIndexed { index, item ->
            if (pretty) {
                out.append('\n')
                out.append("  ".repeat(indent + 1))
            }
            write(out, item, pretty, indent + 1)
            if (index < items.lastIndex) out.append(',')
        }
        if (pretty && items.isNotEmpty()) {
            out.append('\n')
            out.append("  ".repeat(indent))
        }
        out.append(']')
    }

    private class Parser(private val text: String) {
        private var i = 0

        fun eof(): Boolean = i >= text.length

        fun skipWs() {
            while (i < text.length && text[i].isWhitespace()) i++
        }

        fun parseValue(): Any? {
            skipWs()
            if (eof()) throw BackupException("El respaldo está incompleto o dañado.")
            return when (text[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw BackupException("El respaldo está incompleto o dañado.")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWs()
            val map = linkedMapOf<String, Any?>()
            if (peek('}')) {
                i++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                map[key] = parseValue()
                skipWs()
                when {
                    peek(',') -> i++
                    peek('}') -> {
                        i++
                        return map
                    }
                    else -> throw BackupException("El respaldo está incompleto o dañado.")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWs()
            val list = mutableListOf<Any?>()
            if (peek(']')) {
                i++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWs()
                when {
                    peek(',') -> i++
                    peek(']') -> {
                        i++
                        return list
                    }
                    else -> throw BackupException("El respaldo está incompleto o dañado.")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val out = StringBuilder()
            while (!eof()) {
                val ch = text[i++]
                when (ch) {
                    '"' -> return out.toString()
                    '\\' -> {
                        if (eof()) throw BackupException("El respaldo está incompleto o dañado.")
                        when (val esc = text[i++]) {
                            '"', '\\', '/' -> out.append(esc)
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                if (i + 4 > text.length) {
                                    throw BackupException("El respaldo está incompleto o dañado.")
                                }
                                val hex = text.substring(i, i + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw BackupException("El respaldo está incompleto o dañado.")
                                out.append(code.toChar())
                                i += 4
                            }
                            else -> throw BackupException("El respaldo está incompleto o dañado.")
                        }
                    }
                    else -> out.append(ch)
                }
            }
            throw BackupException("El respaldo está incompleto o dañado.")
        }

        private fun parseNumber(): Number {
            val start = i
            if (peek('-')) i++
            if (eof()) throw BackupException("El respaldo está incompleto o dañado.")
            if (peek('0')) {
                i++
            } else {
                if (text[i] !in '1'..'9') {
                    throw BackupException("El respaldo está incompleto o dañado.")
                }
                while (!eof() && text[i] in '0'..'9') i++
            }
            var isFloat = false
            if (peek('.')) {
                isFloat = true
                i++
                if (eof() || text[i] !in '0'..'9') {
                    throw BackupException("El respaldo está incompleto o dañado.")
                }
                while (!eof() && text[i] in '0'..'9') i++
            }
            if (!eof() && (text[i] == 'e' || text[i] == 'E')) {
                isFloat = true
                i++
                if (!eof() && (text[i] == '+' || text[i] == '-')) i++
                if (eof() || text[i] !in '0'..'9') {
                    throw BackupException("El respaldo está incompleto o dañado.")
                }
                while (!eof() && text[i] in '0'..'9') i++
            }
            val raw = text.substring(start, i)
            return if (isFloat) {
                raw.toDoubleOrNull()
                    ?: throw BackupException("El respaldo está incompleto o dañado.")
            } else {
                raw.toLongOrNull()
                    ?: raw.toDoubleOrNull()
                    ?: throw BackupException("El respaldo está incompleto o dañado.")
            }
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (!text.startsWith(literal, i)) {
                throw BackupException("El respaldo está incompleto o dañado.")
            }
            i += literal.length
            return value
        }

        private fun expect(ch: Char) {
            skipWs()
            if (eof() || text[i] != ch) {
                throw BackupException("El respaldo está incompleto o dañado.")
            }
            i++
        }

        private fun peek(ch: Char): Boolean = !eof() && text[i] == ch
    }
}
