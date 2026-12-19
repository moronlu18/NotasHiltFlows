package com.example.notas.domain.repository

import com.example.notas.domain.model.Note
import com.example.notas.domain.result.BaseResult
import kotlinx.coroutines.flow.Flow

/**
 * CONTRATO DEL REPOSITORIO
 *
 * El dominio dice QUÉ necesita, no CÓMO se consigue.
 * Lo implementan InMemoryRepository (memoria), NoteRepositoryRoom (Room)
 * y NoteRepositoryRemote (Retrofit).
 *
 * FLOWS: getNotes() devuelve un Flow<List<Note>>, igual que el DAO de Room devuelve
 * Flow<List<NoteEntity>>. Es un flujo FRÍO: no hace nada hasta que alguien lo recoge con
 * collect(), y a partir de ahí emite una lista nueva cada vez que las notas cambian
 * (al añadir o borrar). Así la pantalla Listar se actualiza sola.
 * Si algo falla, el Flow LANZA un NoteException (error del dominio) y termina:
 * el ViewModel lo captura con el operador catch y lo guarda en su estado.
 *
 * El resto son funciones suspend: se piden una vez y devuelven un BaseResult
 * (Success con el dato o Error con un NoteException).
 * (Flow es de Kotlin, no de Android: el dominio sigue siendo Kotlin puro.)
 */
interface NoteRepository {
    /**
     * Todas las notas. Emite una lista nueva cada vez que cambian.
     * Si falla, el Flow lanza un NoteException.
     */
    fun getNotes(): Flow<List<Note>>

    /** La nota con ese id, o Error(NoteException.NotFound) si no existe. */
    suspend fun getNote(id: Int): BaseResult<Note>

    /** Guarda la nota y devuelve la nota guardada. */
    suspend fun insert(note: Note): BaseResult<Note>

    /** Borra la nota con ese id, o Error(NoteException.NotFound) si no existe. */
    suspend fun delete(id: Int): BaseResult<Unit>
}
