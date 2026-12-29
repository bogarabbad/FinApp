package com.bogarabbad.finapp.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupArchive {
    fun write(
        output: OutputStream,
        snapshot: BackupSnapshot,
        analytics: Map<String, String>,
        readme: String,
    ) {
        ZipOutputStream(output).use { zip ->
            put(zip, BackupTables.JSON_ENTRY, BackupJson.encode(snapshot))
            put(zip, BackupTables.README_ENTRY, readme)
            analytics.forEach { (name, csv) ->
                put(zip, "${BackupTables.ANALYTICS_DIR}/$name", csv)
            }
        }
    }

    fun readSnapshot(input: InputStream): BackupSnapshot {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) {
            throw BackupException("No se pudo leer el archivo.")
        }
        val json = if (isZip(bytes)) extractJson(bytes) else bytes.toString(Charsets.UTF_8)
        return BackupJson.decode(json)
    }

    fun suggestedFileName(exportedAt: String): String {
        val stamp = exportedAt
            .replace(":", "")
            .replace("-", "")
            .replace("T", "-")
            .take(15)
            .ifBlank { "respaldo" }
        return "FinApp-respaldo-$stamp.zip"
    }

    fun readme(): String {
        return """
            Respaldo de FinApp
            ==================

            Este ZIP sirve para dos cosas:

            1) Restaurar en FinApp
               Abre FinApp, entra a Ajustes y toca Cargar respaldo.
               Elige este archivo. Eso reemplaza los datos de ese dispositivo.

            2) Analítica en la computadora
               Descomprime el ZIP. En la carpeta analitica/ hay archivos CSV
               que puedes abrir en Excel, Google Sheets, Python o R.
               Los CSV usan UTF-8 con BOM para que Excel muestre bien los acentos.

               Archivos:
               - movimientos.csv: kardex (entradas, salidas y transferencias)
               - cuentas.csv: saldos actuales
               - categorias_movimientos.csv
               - categorias_cuentas.csv
               - apartados.csv
               - estatus_apartados.csv
               - bitacora.csv
               - notas.csv
               - agrupaciones.csv
               - agrupacion_miembros.csv
               - presupuestos.csv
               - planeados.csv
               - tablas/*.csv: copia cruda de cada tabla y cada columna,
                 para no perder detalle si el esquema crece.

            respaldo.json es el respaldo completo para recargar en la app.
            Si vas a restaurarlo, déjalo tal cual.
        """.trimIndent() + "\n"
    }

    private fun put(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun isZip(bytes: ByteArray): Boolean {
        return bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
    }

    private fun extractJson(bytes: ByteArray): String {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var fallback: String? = null
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.substringAfterLast('/')
                if (entry.isDirectory) continue
                if (name.equals(BackupTables.JSON_ENTRY, ignoreCase = true) ||
                    name.endsWith(".json", ignoreCase = true)
                ) {
                    val text = zip.readBytes().toString(Charsets.UTF_8)
                    if (name.equals(BackupTables.JSON_ENTRY, ignoreCase = true)) {
                        return text
                    }
                    if (fallback == null) fallback = text
                }
            }
            return fallback
                ?: throw BackupException("Este archivo no es un respaldo de FinApp.")
        }
    }

    fun toBytes(
        snapshot: BackupSnapshot,
        analytics: Map<String, String>,
        readme: String = readme(),
    ): ByteArray {
        val out = ByteArrayOutputStream()
        write(out, snapshot, analytics, readme)
        return out.toByteArray()
    }
}
