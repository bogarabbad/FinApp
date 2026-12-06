package com.bogarabbad.finapp.data.local.db

/**
 * Garantiza que los scripts de migración no destruyan datos de usuario.
 *
 * A partir de [SchemaVersion.PRODUCTION_BASELINE] los dispositivos pueden tener
 * datos productivos. Las migraciones deben ser aditivas y reversibles solo
 * hacia adelante (nunca wipe/recreate).
 *
 * Permitido: ADD COLUMN, CREATE TABLE/INDEX IF NOT EXISTS, seeds idempotentes,
 * DROP/CREATE de VIEW y TRIGGER (sin datos).
 *
 * Prohibido en migraciones: DROP TABLE, DELETE FROM, REPLACE INTO,
 * INSERT OR REPLACE (pueden sobrescribir filas de usuario).
 */
object MigrationSafety {
    private val forbiddenPatterns = listOf(
        ForbiddenPattern(
            Regex("""\bDROP\s+TABLE\b""", RegexOption.IGNORE_CASE),
            "DROP TABLE (borra datos de usuario)",
        ),
        ForbiddenPattern(
            Regex("""\bDELETE\s+FROM\b""", RegexOption.IGNORE_CASE),
            "DELETE FROM (borra filas de usuario)",
        ),
        ForbiddenPattern(
            Regex("""\bREPLACE\s+INTO\b""", RegexOption.IGNORE_CASE),
            "REPLACE INTO (puede sobrescribir filas)",
        ),
        ForbiddenPattern(
            Regex("""\bINSERT\s+OR\s+REPLACE\b""", RegexOption.IGNORE_CASE),
            "INSERT OR REPLACE (puede sobrescribir filas)",
        ),
        ForbiddenPattern(
            Regex("""\bTRUNCATE\b""", RegexOption.IGNORE_CASE),
            "TRUNCATE (borra datos)",
        ),
    )

    /**
     * Valida un script de migración. Lanza si encuentra operaciones destructivas.
     */
    fun assertSafeMigration(script: String, assetPath: String) {
        val violations = findViolations(script)
        if (violations.isNotEmpty()) {
            error(
                "Migración insegura rechazada ($assetPath): " +
                    violations.joinToString("; ") +
                    ". Los datos productivos no deben perderse. Usa cambios aditivos " +
                    "(ADD COLUMN, CREATE TABLE/INDEX IF NOT EXISTS, etc.).",
            )
        }
    }

    fun findViolations(script: String): List<String> {
        val withoutComments = stripLineComments(script)
        return forbiddenPatterns.mapNotNull { pattern ->
            if (pattern.regex.containsMatchIn(withoutComments)) pattern.message else null
        }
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

    private data class ForbiddenPattern(
        val regex: Regex,
        val message: String,
    )
}
