package com.example.notas.infrastructure.memory.repository

import com.example.notas.domain.error.NoteException
import com.example.notas.domain.model.Note
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Singleton
import javax.inject.Inject

/**
 * REPOSITORIO LOCAL (en memoria)
 *
 * Guarda las notas en un MutableStateFlow: un flujo CALIENTE que siempre tiene la lista
 * actual y avisa a quien lo esté recogiendo cada vez que cambia (al insertar o borrar).
 * Igual que el remoto, envuelve cada respuesta en un BaseResult y traduce
 * sus fallos a errores del dominio (NoteException).
 *
 * Cada operación espera SIMULATED_DELAY milisegundos para simular que los datos
 * vienen de un servidor o de una base de datos: así se ve el estado de "Cargando".
 * delay() solo se puede usar dentro de una función suspend, y no bloquea la app.
 *
 * @Singleton: Hilt crea UNA sola instancia para toda la app, así todas las pantallas
 * comparten la misma lista. Sin @Singleton, cada ViewModel tendría su propia lista.
 * @Inject constructor(): le dice a Hilt cómo crear esta clase (no necesita nada).
 */
@Singleton
class InMemoryRepository @Inject constructor() : NoteRepository {

    private companion object {
        const val SIMULATED_DELAY = 2000L // 2 segundos
    }

    // Flujo caliente con la lista actual de notas. Solo el repositorio puede cambiarlo.
    private val notes = MutableStateFlow(
        listOf(
            Note(id = 1, title = "Bienvenida", content = "Esta nota está guardada en memoria"),
            Note(id = 2, title = "Compra", content = "Leche, pan y huevos")
        )
    )

    // flow { }: productor. La primera vez espera 2 s (como un servidor) y después
    // emitAll() reenvía cada lista nueva que publique "notes", envuelta en un BaseResult.
    override fun getNotes(): Flow<BaseResult<List<Note>>> = flow {
        delay(SIMULATED_DELAY)
        emitAll(notes.map { list -> BaseResult.Success(list) })
    }

    override suspend fun getNote(id: Int): BaseResult<Note> {
        delay(SIMULATED_DELAY)
        val note = notes.value.find { it.id == id }
        return if (note != null) {
            BaseResult.Success(note)
        } else {
            BaseResult.Error(NoteException.NotFound(id))
        }
    }

    override suspend fun insert(note: Note): BaseResult<Note> {
        delay(SIMULATED_DELAY)
        // El NoteValidator ya lo comprueba, pero el repositorio también se protege
        val duplicate = notes.value.any {
            it.id == note.id || it.title.equals(note.title, ignoreCase = true)
        }
        if (duplicate) return BaseResult.Error(NoteException.Duplicate())

        // update { }: cambia el valor del StateFlow. Quien esté recogiendo getNotes()
        // recibe automáticamente la lista nueva
        notes.update { list -> list + note }
        return BaseResult.Success(note)
    }

    override suspend fun delete(id: Int): BaseResult<Unit> {
        delay(SIMULATED_DELAY)
        val exists = notes.value.any { it.id == id }
        if (exists) notes.update { list -> list.filterNot { it.id == id } }
        return if (exists) {
            BaseResult.Success(Unit) // Unit: no hay ningún dato que devolver, solo "ha ido bien"
        } else {
            BaseResult.Error(NoteException.NotFound(id))
        }
    }
}
