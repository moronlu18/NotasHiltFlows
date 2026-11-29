package com.example.notas.infrastructure.local.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.notas.domain.error.NoteException
import com.example.notas.domain.model.Note
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import com.example.notas.infrastructure.local.dao.NoteDao
import com.example.notas.infrastructure.local.mapper.toDomain
import com.example.notas.infrastructure.local.mapper.toEntity
import com.example.notas.infrastructure.local.entity.NoteEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * REPOSITORIO DE BASE DE DATOS (Room)
 *
 * Implementa la MISMA interfaz que InMemoryRepository (memoria) y NoteRepositoryRemote (Retrofit),
 * pero guarda las notas en la base de datos del móvil: siguen ahí aunque se cierre la app.
 *
 * Recibe el DAO por el constructor (Hilt lo crea en DatabaseModule) y:
 * - convierte NoteEntity <-> Note con el mapper,
 * - devuelve siempre un BaseResult,
 * - traduce los errores de SQLite a errores del dominio (NoteException).
 */
class NoteRepositoryRoom @Inject constructor(private val dao: NoteDao) : NoteRepository {

    // El Flow del DAO se deja pasar, cambiando solo lo que hace falta:
    // - map: cada List<NoteEntity> se convierte en BaseResult con List<Note> (dominio).
    // - catch: si la consulta falla, en lugar de romper la app se emite un BaseResult.Error.
    override fun getNotes(): Flow<BaseResult<List<Note>>> =
        dao.getAll()
            .map { entities -> toResult(entities) }
            .catch { e -> emit(BaseResult.Error(NoteException.Unknown(e.message ?: "Error en la base de datos"))) }

    private fun toResult(entities: List<NoteEntity>): BaseResult<List<Note>> =
        BaseResult.Success(entities.map { it.toDomain() })

    override suspend fun getNote(id: Int): BaseResult<Note> = try {
        val entity = dao.getById(id)
        if (entity != null) {
            BaseResult.Success(entity.toDomain())
        } else {
            BaseResult.Error(NoteException.NotFound(id))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        BaseResult.Error(NoteException.Unknown(e.message ?: "Error en la base de datos"))
    }

    override suspend fun insert(note: Note): BaseResult<Note> = try {
        dao.insert(note.toEntity())
        BaseResult.Success(note)
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteConstraintException) {
        // La clave primaria (id) o el índice único (title) ya existen
        BaseResult.Error(NoteException.Duplicate())
    } catch (e: Exception) {
        BaseResult.Error(NoteException.Unknown(e.message ?: "Error en la base de datos"))
    }

    override suspend fun delete(id: Int): BaseResult<Unit> = try {
        val deletedRows = dao.deleteById(id)
        if (deletedRows > 0) {
            BaseResult.Success(Unit) // Unit: no hay ningún dato que devolver, solo "ha ido bien"
        } else {
            BaseResult.Error(NoteException.NotFound(id))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        BaseResult.Error(NoteException.Unknown(e.message ?: "Error en la base de datos"))
    }
}
