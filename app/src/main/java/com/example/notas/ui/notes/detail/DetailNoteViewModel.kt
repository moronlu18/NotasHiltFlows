package com.example.notas.ui.notes.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notas.domain.repository.NoteRepository
import com.example.notas.domain.result.BaseResult
import com.example.notas.ui.base.state.ProgressState
import com.example.notas.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * VIEWMODEL DE LA PANTALLA DETALLE
 *
 * Carga la nota cuyo id llega en la ruta "detail/{id}" para mostrarla.
 * Es de SOLO LECTURA: no tiene funciones para modificar la nota.
 *
 * ¿Cómo le llega el id? Con SavedStateHandle:
 * 1. Listar navega a "detail/3".
 * 2. Navigation copia los argumentos de la ruta ({id} = 3) en el SavedStateHandle
 *    de la entrada de navegación de Detalle.
 * 3. hiltViewModel() crea este ViewModel y Hilt le pasa ese SavedStateHandle.
 * Así la pantalla y el NavHost no tienen que leer el id ni llamar a loadNote(id).
 *
 * Además, SavedStateHandle sobrevive a que Android cierre la app en segundo plano:
 * al volver, el ViewModel se recrea y recupera el mismo id.
 *
 * El estado usa mutableStateOf (no un Flow): la nota se pide UNA sola vez con una
 * función suspend, así que no hay ningún flujo de datos que escuchar.
 */
@HiltViewModel
class DetailNoteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: NoteRepository
) : ViewModel() {

    // El id de la nota, leído del SavedStateHandle con el mismo nombre que en la ruta ("id").
    // checkNotNull: si no llegara, sería un error de programación y la app avisa enseguida.
    private val noteId: Int = checkNotNull(savedStateHandle[Routes.ARG_ID])

    // Estado que observa la pantalla. "private set": solo el ViewModel puede cambiarlo
    var uiState by mutableStateOf(DetailNoteUiState(progress = ProgressState.IsLoading))
        private set

    // init: se ejecuta al crear el ViewModel. Ya conocemos el id, así que cargamos la nota.
    // Al girar el móvil NO se vuelve a ejecutar: el ViewModel es el mismo y ya tiene la nota.
    init {
        loadNote(noteId)
    }

    /**
     * Pide al repositorio la nota con ese id y recoge el BaseResult.
     * La corrutina va en el hilo principal (ahí se cambia uiState) y la petición
     * al repositorio en Dispatchers.IO con withContext.
     */
    private fun loadNote(id: Int) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.getNote(id) }
            uiState = when (result) {
                is BaseResult.Success -> uiState.copy(progress = ProgressState.None, note = result.data)
                is BaseResult.Error -> uiState.copy(progress = ProgressState.None, error = result.exception)
            }
        }
    }
}
