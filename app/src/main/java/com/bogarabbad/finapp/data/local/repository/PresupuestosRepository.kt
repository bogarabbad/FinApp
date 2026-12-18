package com.bogarabbad.finapp.data.local.repository

import com.bogarabbad.finapp.data.local.LocalUsuario
import com.bogarabbad.finapp.data.local.dao.PresupuestoDao
import com.bogarabbad.finapp.data.local.db.FinAppDatabase
import com.bogarabbad.finapp.data.local.model.Presupuesto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PresupuestosRepository(
    private val database: FinAppDatabase,
) {
    private val dao get() = PresupuestoDao(database.writableDatabase)

    suspend fun list(): List<Presupuesto> = withContext(Dispatchers.IO) {
        dao.getAll()
    }

    suspend fun get(id: Long): Presupuesto? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun save(item: Presupuesto) = withContext(Dispatchers.IO) {
        val nombre = item.nombre.trim()
        require(nombre.isNotEmpty()) { "El nombre es obligatorio" }

        val normalized = if (item.id == 0L) {
            item.copy(
                usuarioId = LocalUsuario.ID,
                clave = dao.nextClave(LocalUsuario.ID),
                nombre = nombre,
                descripcion = item.descripcion?.trim()?.ifBlank { null },
            )
        } else {
            val existente = dao.getById(item.id)
                ?: error("No se encontró el presupuesto")
            item.copy(
                usuarioId = LocalUsuario.ID,
                clave = existente.clave,
                nombre = nombre,
                descripcion = item.descripcion?.trim()?.ifBlank { null },
            )
        }
        if (normalized.id == 0L) {
            dao.insert(normalized)
        } else {
            val updated = dao.update(normalized)
            require(updated > 0) { "No se pudo actualizar el presupuesto" }
        }
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        val deleted = dao.delete(id)
        require(deleted > 0) { "No se pudo eliminar el presupuesto" }
    }
}
