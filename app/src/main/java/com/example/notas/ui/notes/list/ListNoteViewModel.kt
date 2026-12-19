package com.example.notas.ui.notes.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notas.domain.error.NoteException
import com.example.notas.domain.model.Note
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import com.example.notas.ui.base.state.ProgressState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * VIEWMODEL DE LA PANTALLA LISTAR
 *
 * Recoge el Flow<List<Note>> del repositorio y lo convierte en un ListNoteUiState.
 * Como el Flow emite una lista nueva cada vez que cambian las notas, la pantalla se
 * actualiza sola al volver de Añadir o al borrar: no hace falta volver a pedir nada.
 *
 * Los ERRORES los gestiona el ViewModel: si el Flow lanza un NoteException, el operador
 * catch lo captura y lo guarda en el estado. La pantalla solo lee uiState.error.
 *
 * ESTADO CON mutableStateOf, igual que en Añadir y Detalle: Compose lo observa
 * directamente y la pantalla no tiene que recoger ningún Flow.
 *
 * @HiltViewModel + @Inject constructor: Hilt sabe crear este ViewModel y le pasa el repositorio.
 */
@HiltViewModel
class ListNoteViewModel @Inject constructor(
    private val repository: NoteRepository
) : ViewModel() {

    // Estado que observa la pantalla. "private set": solo el ViewModel puede cambiarlo.
    // Empieza en "Cargando" hasta que llegue la primera lista.
    var uiState by mutableStateOf(ListNoteUiState(progress = ProgressState.IsLoading))
        private set

    init {
        loadNotes()
    }

    /**
     * Recoge el Flow de notas. El bloque de collect se ejecuta con CADA lista que emita
     * el repositorio (al entrar, al añadir y al borrar).
     */
    private fun loadNotes() {
        // viewModelScope: la corrutina vive lo mismo que el ViewModel y se cancela sola al salir.
        // Se lanza en el hilo principal, porque ahí es donde se cambia uiState (mutableStateOf).
        viewModelScope.launch {
            repository.getNotes()
                // flowOn: el trabajo del Flow (leer de Room, de la red...) se hace en Dispatchers.IO.
                // Afecta a lo que hay ANTES de él; catch y collect siguen en el hilo principal.
                .flowOn(Dispatchers.IO)
                // catch: si el repositorio lanza un error, lo guardamos en el estado.
                // El Flow termina: para volver a intentarlo habría que llamar otra vez a loadNotes().
                .catch { e ->
                    uiState = uiState.copy(
                        progress = ProgressState.None,
                        error = e as? NoteException ?: NoteException.Unknown(e.message ?: "Error desconocido")
                    )
                }
                // collect: consumidor. Recibe directamente la List<Note>
                .collect { notes ->
                    uiState = uiState.copy(
                        progress = ProgressState.None,
                        notes = notes,
                        noData = notes.isEmpty(), // lista vacía -> NoDataScreen
                        error = null
                    )
                }
        }
    }

    /** Pulsación larga: guardamos la nota en el estado y la pantalla muestra el diálogo. */
    fun askDelete(note: Note) {
        uiState = uiState.copy(noteToDelete = note)
    }

    /** El usuario cancela: quitamos la nota del estado y el diálogo desaparece. */
    fun cancelDelete() {
        uiState = uiState.copy(noteToDelete = null)
    }

    /**
     * El usuario confirma: borramos la nota.
     * No hace falta volver a cargar la lista: el Flow de getNotes() emitirá la lista nueva
     * y el collect de loadNotes() actualizará el estado.
     */
    fun confirmDelete() {
        val note = uiState.noteToDelete ?: return
        // Cerramos el diálogo y mostramos "Cargando" mientras se borra
        uiState = uiState.copy(noteToDelete = null, progress = ProgressState.IsLoading, error = null)

        viewModelScope.launch {
            // delete() es suspend y devuelve un BaseResult: se ejecuta en Dispatchers.IO
            val result = withContext(Dispatchers.IO) { repository.delete(note.id) }
            if (result is BaseResult.Error) {
                uiState = uiState.copy(progress = ProgressState.None, error = result.exception)
            }
            // Si ha ido bien no hacemos nada: el Flow traerá la lista sin la nota
        }
    }
}
