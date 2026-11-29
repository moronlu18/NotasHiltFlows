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
 * Todas las funciones devuelven un BaseResult: Success con el dato o Error con un NoteException.
 * Así el ViewModel no necesita try/catch: solo mira qué tipo de resultado ha llegado.
 *
 * FLOWS: getNotes() devuelve un Flow, no una lista. Es un flujo FRÍO: no hace nada hasta que
 * alguien lo recoge con collect(), y a partir de ahí emite una lista nueva cada vez que las
 * notas cambian (al añadir o borrar). Así la pantalla Listar se actualiza sola.
 * El resto son funciones suspend: se piden una vez y devuelven un único resultado.
 * (Flow es de Kotlin, no de Android: el dominio sigue siendo Kotlin puro.)
 */
interface NoteRepository {
    /** Todas las notas. Emite una lista nueva cada vez que cambian. */
    fun getNotes(): Flow<BaseResult<List<Note>>>

    /** La nota con ese id, o Error(NoteException.NotFound) si no existe. */
    suspend fun getNote(id: Int): BaseResult<Note>

    /** Guarda la nota y devuelve la nota guardada. */
    suspend fun insert(note: Note): BaseResult<Note>

    /** Borra la nota con ese id, o Error(NoteException.NotFound) si no existe. */
    suspend fun delete(id: Int): BaseResult<Unit>
}
