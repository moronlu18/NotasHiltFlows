package com.example.notas.ui.notes.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notas.domain.model.Note
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import com.example.notas.ui.base.state.ProgressState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * VIEWMODEL DE LA PANTALLA LISTAR
 *
 * Recoge el Flow de notas del repositorio y lo convierte en un ListNoteUiState.
 * Como el Flow emite una lista nueva cada vez que cambian las notas, la pantalla se
 * actualiza sola al volver de Añadir o al borrar: no hace falta volver a pedir nada.
 *
 * @HiltViewModel + @Inject constructor: Hilt sabe crear este ViewModel y le pasa el repositorio.
 */
@HiltViewModel
class ListNoteViewModel @Inject constructor(
    private val repository: NoteRepository
) : ViewModel() {

    // ESTADO CON STATEFLOW (flujo caliente): siempre tiene un valor y la pantalla lo recoge
    // con collectAsStateWithLifecycle().
    // - _uiState (privado y mutable): solo el ViewModel lo cambia.
    // - uiState (público y de solo lectura): lo que ve la pantalla.
    private val _uiState = MutableStateFlow(ListNoteUiState(progress = ProgressState.IsLoading))
    val uiState: StateFlow<ListNoteUiState> = _uiState.asStateFlow()

    init {
        // viewModelScope: la corrutina vive lo mismo que el ViewModel y se cancela sola al salir.
        // Dispatchers.IO: el trabajo de leer las notas (Room, red...) se hace en un hilo de
        // entrada/salida, no en el hilo principal que dibuja la interfaz.
        viewModelScope.launch(Dispatchers.IO) {
            // collect: consumidor. Este bloque se ejecuta con CADA lista que emita el repositorio
            repository.getNotes().collect { result ->
                // update { }: cambia el StateFlow a partir del valor actual (como copy)
                _uiState.update { state ->
                    when (result) {
                        is BaseResult.Success -> state.copy(
                            progress = ProgressState.None,
                            notes = result.data,
                            noData = result.data.isEmpty(), // lista vacía -> NoDataScreen
                            error = null
                        )
                        is BaseResult.Error -> state.copy(
                            progress = ProgressState.None,
                            error = result.exception // error del dominio (NoteException)
                        )
                    }
                }
            }
        }
    }

    /** Pulsación larga: guardamos la nota en el estado y la pantalla muestra el diálogo. */
    fun askDelete(note: Note) {
        _uiState.update { it.copy(noteToDelete = note) }
    }

    /** El usuario cancela: quitamos la nota del estado y el diálogo desaparece. */
    fun cancelDelete() {
        _uiState.update { it.copy(noteToDelete = null) }
    }

    /**
     * El usuario confirma: borramos la nota.
     * No hace falta volver a cargar la lista: el Flow de getNotes() emitirá la lista nueva
     * y el collect de init actualizará el estado.
     */
    fun confirmDelete() {
        val note = _uiState.value.noteToDelete ?: return
        // Cerramos el diálogo y mostramos "Cargando" mientras se borra
        _uiState.update { it.copy(noteToDelete = null, progress = ProgressState.IsLoading, error = null) }

        viewModelScope.launch(Dispatchers.IO) {
            val result = repository.delete(note.id)
            if (result is BaseResult.Error) {
                _uiState.update { it.copy(progress = ProgressState.None, error = result.exception) }
            }
        }
    }
}
