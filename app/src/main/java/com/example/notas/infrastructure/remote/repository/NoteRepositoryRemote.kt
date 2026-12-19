package com.example.notas.infrastructure.remote.repository

import com.example.notas.domain.error.NoteException
import com.example.notas.domain.model.Note
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import com.example.notas.infrastructure.remote.mapper.toDomain
import com.example.notas.infrastructure.remote.mapper.toDto
import com.example.notas.infrastructure.remote.service.NoteApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * REPOSITORIO REMOTO (Retrofit)
 *
 * Implementa la MISMA interfaz que InMemoryRepository, pero pide los datos a la API de Render.
 *
 * getNotes() devuelve un Flow<List<Note>> que, si falla, lanza un error del DOMINIO
 * (NoteException). El resto de funciones devuelven BaseResult.Success con el dato o
 * BaseResult.Error con un NoteException. Los detalles de Retrofit y HTTP (IOException,
 * códigos 404, 409...) se quedan aquí dentro: el resto de la app no los ve.
 *
 * OJO: CancellationException se vuelve a lanzar. Es la forma en que Kotlin cancela
 * una corrutina (por ejemplo, al salir de la pantalla a mitad de una petición);
 * si la capturásemos, la corrutina seguiría y devolvería un error que no es real.
 */
// @Singleton: todas las pantallas comparten el mismo repositorio, y con él el aviso
// de cambios "changes" (si cada ViewModel tuviera el suyo, la lista no se enteraría).
@Singleton
class NoteRepositoryRemote @Inject constructor(private val api: NoteApiService) : NoteRepository {

    // Retrofit no avisa cuando cambian los datos del servidor. Por eso guardamos un contador
    // en un StateFlow: cada vez que insertamos o borramos lo incrementamos y, con map,
    // getNotes() vuelve a pedir la lista. El primer valor (0) hace la primera petición.
    private val changes = MutableStateFlow(0)

    override fun getNotes(): Flow<List<Note>> = changes.map { fetchNotes() }

    /** Pide la lista al servidor una vez. Si falla, lanza el error del dominio. */
    private suspend fun fetchNotes(): List<Note> = try {
        api.getNotes().map { it.toDomain() } // cada DTO -> Note
    } catch (e: CancellationException) {
        throw e // la corrutina se ha cancelado: dejamos que se pare
    } catch (e: Exception) {
        throw e.toNoteException() // el ViewModel lo captura con catch
    }

    override suspend fun getNote(id: Int): BaseResult<Note> = try {
        val response = api.getNoteById(id)
        val body = response.body()
        if (response.isSuccessful && body != null) {
            BaseResult.Success(body.toDomain())
        } else {
            BaseResult.Error(response.toNoteException(id))
        }
    } catch (e: CancellationException) {
        throw e // la corrutina se ha cancelado: dejamos que se pare
    } catch (e: Exception) {
        BaseResult.Error(e.toNoteException())
    }

    override suspend fun insert(note: Note): BaseResult<Note> = try {
        val response = api.addNote(note.toDto())
        val body = response.body()
        if (response.isSuccessful && body != null) {
            changes.update { it + 1 } // avisamos: getNotes() volverá a pedir la lista
            BaseResult.Success(body.toDomain()) // la nota tal y como la ha guardado el servidor
        } else {
            BaseResult.Error(response.toNoteException(note.id))
        }
    } catch (e: CancellationException) {
        throw e // la corrutina se ha cancelado: dejamos que se pare
    } catch (e: Exception) {
        BaseResult.Error(e.toNoteException())
    }

    override suspend fun delete(id: Int): BaseResult<Unit> = try {
        val response = api.deleteNote(id)
        if (response.isSuccessful) {
            changes.update { it + 1 } // avisamos: getNotes() volverá a pedir la lista
            BaseResult.Success(Unit) // Unit: no hay ningún dato que devolver, solo "ha ido bien"
        } else {
            BaseResult.Error(response.toNoteException(id)) // 404 -> NotFound
        }
    } catch (e: CancellationException) {
        throw e // la corrutina se ha cancelado: dejamos que se pare
    } catch (e: Exception) {
        BaseResult.Error(e.toNoteException())
    }

    /** Traduce el código HTTP de una respuesta fallida a un error del dominio. */
    private fun Response<*>.toNoteException(id: Int): NoteException = when (code()) {
        404 -> NoteException.NotFound(id)
        409 -> NoteException.Duplicate()
        else -> NoteException.Unknown("Error HTTP ${code()}")
    }

    /** Traduce una excepción de Retrofit/red a un error del dominio. */
    private fun Exception.toNoteException(): NoteException = when (this) {
        is IOException -> NoteException.Network() // sin Internet, timeout...
        else -> NoteException.Unknown(message ?: "Error desconocido")
    }
}
