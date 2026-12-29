package com.bogarabbad.finapp.data.backup

import com.bogarabbad.finapp.data.settings.AppSettingsSnapshot

data class BackupSnapshot(
    val formatVersion: Int,
    val schemaVersion: Int,
    val exportedAt: String,
    val appVersion: String,
    val settings: AppSettingsSnapshot,
    val tables: LinkedHashMap<String, List<LinkedHashMap<String, Any?>>>,
)

data class BackupPreview(
    val exportedAt: String,
    val schemaVersion: Int,
    val cuentas: Int,
    val movimientos: Int,
    val notas: Int,
    val planeados: Int,
)
