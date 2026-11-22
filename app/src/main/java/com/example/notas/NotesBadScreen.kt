package com.example.notas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// -----------------------------------------------------------------------------------
// Este es el ejemplo "malo" de la lección "ViewModel y Repositorio":
// un único composable que hace de todo. Es exactamente el código de la sección
// "El problema: un composable que lo hace todo", convertido en un proyecto que
// se puede ejecutar de verdad para comprobar en el emulador el problema que describe:
// si rotas el dispositivo (o Android recrea la Activity), las notas y el texto
// escrito se pierden, porque viven dentro de un composable y no sobreviven
// a la recomposición desde cero.
// -----------------------------------------------------------------------------------

// Composable stateful: crea el estado, contiene la lógica y se lo pasa todo al composable stateless
@Composable
fun NotesBadScreen(modifier: Modifier = Modifier) {
    // Los datos viven dentro del composable
    var notes by remember { mutableStateOf(listOf("Primera nota")) }
    var text by remember { mutableStateOf("") }

    NotesBadContent(
        notes = notes,
        text = text,
        onTextChange = { text = it },
        onAddClick = {
            // La lógica (validar y añadir) también está aquí
            if (text.isNotBlank()) {
                notes = notes + text.trim()
                text = ""
            }
        },
        modifier = modifier
    )
}

// Composable stateless: no guarda nada. Recibe los datos por parámetros y avisa de los eventos con lambdas
@Composable
fun NotesBadContent(
    notes: List<String>,
    text: String,
    onTextChange: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.warning_rotation))
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(stringResource(R.string.new_note)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
        Button(onClick = onAddClick) {
            Text(stringResource(R.string.add))
        }
        if (notes.isEmpty()) {
            Text(stringResource(R.string.no_notes))
        }
        LazyColumn {
            items(notes) { note ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(note, Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NotesBadContentPreview() {
    NotesBadContent(
        notes = listOf("Primera nota", "Comprar leche"),
        text = "",
        onTextChange = {},
        onAddClick = {}
    )
}
