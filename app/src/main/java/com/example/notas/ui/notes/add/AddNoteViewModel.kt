package com.example.notas.ui.notes.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notas.domain.error.NoteError
import com.example.notas.domain.error.NoteException
import com.example.notas.domain.model.Note
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import com.example.notas.domain.validator.NoteValidator
import com.example.notas.ui.base.state.ProgressState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

/**
 * VIEWMODEL DE LA PANTALLA AÑADIR
 *
 * Guarda lo que escribe el usuario en un AddNoteUiState y, al pulsar Guardar:
 * 1. pide al repositorio las notas que ya existen,
 * 2. usa NoteValidator (dominio) para comprobar que el ID y el título no estén repetidos,
 * 3. si todo es correcto, inserta la nota y pone saved = true.
 *
 * El repositorio devuelve siempre un BaseResult, que se recoge con "when".
 * El ViewModel NO navega: solo cambia el estado. La pantalla ve saved = true y vuelve atrás.
 */
// @HiltViewModel + @Inject constructor: Hilt le pasa el repositorio y el validador.
@HiltViewModel
class AddNoteViewModel @Inject constructor(
    private val repository: NoteRepository,
    private val validator: NoteValidator
) : ViewModel() {

    // Estado con StateFlow: privado y mutable dentro, público y de solo lectura fuera
    private val _uiState = MutableStateFlow(AddNoteUiState())
    val uiState: StateFlow<AddNoteUiState> = _uiState.asStateFlow()

    // Eventos que llegan desde la pantalla cuando el usuario escribe.
    // Al escribir en un campo borramos su error.
    fun onIdChange(newId: String) {
        _uiState.update { it.copy(id = newId, idError = NoteError.None, saveError = null) }
    }

    fun onTitleChange(newTitle: String) {
        _uiState.update { it.copy(title = newTitle, titleError = NoteError.None, saveError = null) }
    }

    fun onContentChange(newContent: String) {
        _uiState.update { it.copy(content = newContent) }
    }

    /** Valida y guarda la nota. Si todo va bien, el estado pasa a saved = true. */
    fun saveNote() {
        // Dispatchers.IO: leer y guardar las notas se hace en un hilo de entrada/salida.
        // _uiState se puede actualizar desde cualquier hilo: StateFlow es seguro.
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(progress = ProgressState.IsLoading, saveError = null) }
            val state = _uiState.value // lo que ha escrito el usuario

            // 1) Notas que ya existen, para buscar duplicados.
            // first(): de todo el Flow solo nos interesa la lista actual (el primer valor).
            val notes = when (val result = repository.getNotes().first()) {
                is BaseResult.Success -> result.data
                is BaseResult.Error -> {
                    showSaveError(result.exception)
                    return@launch // sin la lista no podemos validar
                }
            }

            // 2) Validamos con NoteValidator
            val idError = validator.validateId(state.id, notes)
            val titleError = validator.validateTitle(state.title, notes)

            if (idError.isError() || titleError.isError()) {
                // Hay errores: los guardamos en el estado y NO insertamos
                _uiState.update {
                    it.copy(idError = idError, titleError = titleError, progress = ProgressState.None)
                }
                return@launch
            }

            // 3) Insertamos y recogemos el BaseResult
            val note = Note(
                id = state.id.trim().toInt(), // el validador ya comprobó que es un número
                title = state.title.trim(),
                content = state.content.trim()
            )
            val result = repository.insert(note)
            _uiState.update {
                when (result) {
                    is BaseResult.Success -> it.copy(progress = ProgressState.None, saved = true)
                    is BaseResult.Error -> it.copy(progress = ProgressState.None, saveError = result.exception)
                }
            }
        }
    }

    /** Nos quedamos en la pantalla y guardamos el error del BaseResult.Error. */
    private fun showSaveError(exception: NoteException) {
        _uiState.update { it.copy(progress = ProgressState.None, saveError = exception) }
    }
}
