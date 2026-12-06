package com.bogarabbad.finapp.data.local.db

import android.database.sqlite.SQLiteDatabase
import java.io.InputStream

/**
 * Ejecuta scripts SQL desde assets (init.sql y migraciones).
 *
 * Separa statements por `;` solo fuera de bloques. Cuenta profundidad con
 * `BEGIN`/`CASE` (abren) y `END` (cierra), para no partir triggers ni
 * expresiones `CASE … END` internas.
 *
 * Ignora comentarios de línea `--`.
 */
object SqlScriptRunner {

    fun execute(db: SQLiteDatabase, inputStream: InputStream) {
        val script = inputStream.bufferedReader().use { it.readText() }
        execute(db, script)
    }

    fun execute(db: SQLiteDatabase, script: String) {
        splitStatements(script).forEach { statement ->
            if (statement.isNotBlank()) {
                db.execSQL(statement)
            }
        }
    }

    internal fun splitStatements(script: String): List<String> {
        val cleaned = stripLineComments(script)
        val statements = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        var i = 0

        while (i < cleaned.length) {
            when {
                matchesKeyword(cleaned, i, "BEGIN") -> {
                    current.append(cleaned, i, i + 5)
                    i += 5
                    depth++
                }
                matchesKeyword(cleaned, i, "CASE") -> {
                    current.append(cleaned, i, i + 4)
                    i += 4
                    depth++
                }
                matchesKeyword(cleaned, i, "END") -> {
                    current.append(cleaned, i, i + 3)
                    i += 3
                    if (depth > 0) depth--
                }
                cleaned[i] == ';' && depth == 0 -> {
                    val statement = current.toString().trim()
                    if (statement.isNotEmpty()) statements.add(statement)
                    current.clear()
                    i++
                }
                else -> {
                    current.append(cleaned[i])
                    i++
                }
            }
        }

        val tail = current.toString().trim()
        if (tail.isNotEmpty()) statements.add(tail)
        return statements
    }

    private fun stripLineComments(script: String): String {
        return script
            .lineSequence()
            .map { line ->
                val commentIndex = line.indexOf("--")
                if (commentIndex >= 0) line.substring(0, commentIndex) else line
            }
            .joinToString("\n")
    }

    private fun matchesKeyword(text: String, index: Int, keyword: String): Boolean {
        if (index + keyword.length > text.length) return false
        if (!text.regionMatches(index, keyword, 0, keyword.length, ignoreCase = true)) return false
        val beforeOk = index == 0 || !text[index - 1].isLetterOrDigit() && text[index - 1] != '_'
        val after = index + keyword.length
        val afterOk = after >= text.length || !text[after].isLetterOrDigit() && text[after] != '_'
        return beforeOk && afterOk
    }
}
