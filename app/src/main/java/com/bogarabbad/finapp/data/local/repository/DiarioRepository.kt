package com.bogarabbad.finapp.data.local.repository

import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.dao.DiarioDao
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.model.DiarioEntrada
import com.bogarabbad.finapp.data.local.model.NuevaDiarioEntrada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DiarioRepository(
    private val database: FinAppDatabase,
) {
    private val dao get() = DiarioDao(database.writableDatabase)

    suspend fun listRecientes(limit: Int = 40): List<DiarioEntrada> = withContext(Dispatchers.IO) {
        dao.listRecientes(limit = limit)
    }

    suspend fun registrar(nueva: NuevaDiarioEntrada): Long = withContext(Dispatchers.IO) {
        val texto = nueva.texto.trim()
        require(texto.isNotEmpty()) { "Escribe una nota" }
        dao.insert(
            DiarioEntrada(
                usuarioId = LocalUsuario.ID,
                texto = texto,
            ),
        )
    }

    suspend fun actualizar(id: Long, texto: String) = withContext(Dispatchers.IO) {
        val trimmed = texto.trim()
        require(trimmed.isNotEmpty()) { "Escribe una nota" }
        require(id > 0L) { "Nota no válida" }
        val updated = dao.updateTexto(id, trimmed)
        require(updated > 0) { "No se pudo actualizar la nota" }
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        val deleted = dao.delete(id)
        require(deleted > 0) { "No se pudo eliminar la entrada" }
    }
}
