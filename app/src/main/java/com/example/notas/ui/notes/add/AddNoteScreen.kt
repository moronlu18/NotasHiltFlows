package com.example.notas.ui.notes.add

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notas.R
import com.example.notas.ui.base.composables.BackTopBar
import com.example.notas.ui.base.composables.NoteForm
import com.example.notas.domain.error.NoteError
import com.example.notas.ui.base.state.ProgressState
import com.example.notas.ui.base.mapper.toStringRes
import com.example.notas.ui.base.screen.LoadingUi

/**
 * PANTALLA AÑADIR (stateful)
 *
 * Lee el estado del AddNoteViewModel y le envía los eventos del usuario.
 *
 * @param onNavigateBack lo pasa el NavHost: vuelve a la pantalla anterior (Listar).
 */
@Composable
fun AddNoteScreen(
    onNavigateBack: () -> Unit,
    // hiltViewModel(): Hilt crea el ViewModel la primera vez (con sus dependencias)
    // y después devuelve siempre el mismo (también al girar el móvil)
    viewModel: AddNoteViewModel = hiltViewModel()
) {
    // Recogemos el StateFlow del ViewModel como estado de Compose
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Cuando el ViewModel indica que la nota se ha guardado, volvemos a Listar.
    // LaunchedEffect se ejecuta cada vez que cambia "saved".
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onNavigateBack()
    }

    // EVENTOS: lo que el usuario escribe va directo a las funciones del ViewModel
    val uiEvents = AddNoteEvents(
        onIdChange = viewModel::onIdChange,
        onTitleChange = viewModel::onTitleChange,
        onContentChange = viewModel::onContentChange
    )

    // ACCIONES: botones Guardar y Volver
    val uiActions = AddNoteActions(
        onSaveClick = viewModel::saveNote,
        onBack = onNavigateBack
    )

    AddNoteContent(
        uiState = uiState,
        uiEvents = uiEvents,
        uiActions = uiActions
    )
}

/**
 * PANTALLA AÑADIR (stateless): barra superior + formulario (o carga mientras se guarda).
 *
 * Solo recibe tres parámetros:
 * - uiState: qué dibujar,
 * - uiEvents: a quién avisar cuando el usuario escribe,
 * - uiActions: qué hacer al pulsar Guardar o Volver.
 */
@Composable
fun AddNoteContent(
    uiState: AddNoteUiState,
    uiEvents: AddNoteEvents,
    uiActions: AddNoteActions
) {
    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.add_title), uiActions.onBack) }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.progress == ProgressState.IsLoading) {
                LoadingUi()
            } else {
                NoteForm(
                    id = uiState.id,
                    title = uiState.title,
                    content = uiState.content,
                    idError = uiState.idError,
                    titleError = uiState.titleError,
                    onIdChange = uiEvents.onIdChange,
                    onTitleChange = uiEvents.onTitleChange,
                    onContentChange = uiEvents.onContentChange,
                    onSaveClick = uiActions.onSaveClick,
                    // Error del repositorio traducido a texto de strings.xml
                    errorMessage = uiState.saveError?.let { stringResource(it.toStringRes()) }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddNoteContentPreview() {
    MaterialTheme {
        AddNoteContent(
            uiState = AddNoteUiState(id = "1", title = "Compra", idError = NoteError.IdDuplicate),
            uiEvents = AddNoteEvents(onIdChange = {}, onTitleChange = {}, onContentChange = {}),
            uiActions = AddNoteActions(onSaveClick = {}, onBack = {})
        )
    }
}
