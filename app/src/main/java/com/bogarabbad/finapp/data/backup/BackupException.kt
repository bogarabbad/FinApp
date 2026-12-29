package com.bogarabbad.finapp.data.backup

/** Error de respaldo con mensaje listo para mostrar en la UI. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)
