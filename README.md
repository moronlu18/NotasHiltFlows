# NotasHiltFlows

> Proyecto de los apuntes de DEINT ([DEINT Jetpack Compose](https://moronlu18.com/wordpress/courses/deint-jetpack-compose/), moronlu18.com).
> Parte de **NotasViewModelRepositorio** y añade **Hilt**, **Flows** y el paso de parámetros entre
> pantallas con **SavedStateHandle**. La lista de notas es un `Flow<List<Note>>`, como el que devuelve Room:
> el ViewModel la recoge, gestiona los errores con `catch` y la pantalla solo lee `viewModel.uiState`.
> Se usa en las lecciones
> [Inyección de dependencias](https://moronlu18.com/wordpress/courses/deint-jetpack-compose/4347/),
> [Flujos de datos o Flows](https://moronlu18.com/wordpress/courses/deint-jetpack-compose/7542/) y
> [Ciclo de vida ViewModel. SavedStateHandle](https://moronlu18.com/wordpress/courses/deint-jetpack-compose/15662/).

## Qué cambia respecto a NotasViewModelRepositorio

| | NotasViewModelRepositorio | NotasHiltFlows |
|---|---|---|
| Crear dependencias | A mano en `AppContainer` (con factorías) | **Hilt**: módulos en `di/` y `@Inject` |
| Obtener el ViewModel | `viewModel(factory = AppContainer.xxxFactory)` | `hiltViewModel()` |
| Lista de notas | `suspend fun getNotes()`: se pide al entrar en Listar | `fun getNotes(): Flow<List<Note>>`: **se actualiza sola** al añadir o borrar |
| Estado del ViewModel | `var uiState by mutableStateOf(...)` en las tres pantallas | Igual: `mutableStateOf` en las tres. Listar lo rellena recogiendo el `Flow` y gestiona sus errores con `catch` |
| Hilo de trabajo | El de `viewModelScope` (Main) | `Dispatchers.IO`: `flowOn(Dispatchers.IO)` en el Flow de Listar y `withContext(Dispatchers.IO)` en las funciones `suspend` |
| Id del Detalle | Lo lee el NavHost y llama a `loadNote(id)` | Lo lee el ViewModel de su **`SavedStateHandle`** |

## Hilt

- `NotasApplication` lleva `@HiltAndroidApp` y `MainActivity`, `@AndroidEntryPoint`.
- Los ViewModels llevan `@HiltViewModel` y `@Inject constructor(...)`; las pantallas los piden con `hiltViewModel()`.
- Los repositorios llevan `@Inject constructor(...)`. `InMemoryRepository` y `NoteRepositoryRemote` son `@Singleton`
  para que todas las pantallas compartan los mismos datos.
- Módulos en `di/`:

| Módulo | Qué proporciona | Cómo |
|---|---|---|
| `RepositoryModule` | Qué `NoteRepository` usa la app | `@Binds` (cambia `InMemoryRepository` por `NoteRepositoryRoom` o `NoteRepositoryRemote`) |
| `DatabaseModule` | `NoteDatabase` (Room) y `NoteDao` | `@Provides` + `@Singleton` + `@ApplicationContext` |
| `NetworkModule` | OkHttp, Retrofit y `NoteApiService` | `@Provides` + `@Singleton` |
| `DomainModule` | `NoteValidator` | `@Provides` (el dominio no lleva anotaciones de Hilt) |

## Flows

1. **Productor (repositorio)**: `getNotes()` devuelve `Flow<List<Note>>`, igual que el DAO de Room devuelve
   `Flow<List<NoteEntity>>`. Si algo falla, el Flow **lanza** un `NoteException` (error del dominio).
   - Memoria: un `MutableStateFlow` con la lista; `insert` y `delete` lo cambian con `update { }`.
   - Room: el DAO devuelve `Flow<List<NoteEntity>>`; el repositorio lo convierte con `map` y cambia el error de
     SQLite por un `NoteException` con `catch { throw ... }`.
   - Retrofit: un contador en un `StateFlow` que cambia al insertar o borrar; con `map` se vuelve a pedir la lista.
     Si la petición falla, lanza `NoteException.Network`.
2. **ViewModel de Listar**: recoge el Flow y **gestiona los errores**:

```kotlin
var uiState by mutableStateOf(ListNoteUiState(progress = ProgressState.IsLoading))
    private set

viewModelScope.launch {
    repository.getNotes()
        .flowOn(Dispatchers.IO)                  // el trabajo del Flow, fuera del hilo principal
        .catch { e -> uiState = uiState.copy(progress = ProgressState.None, error = e as? NoteException ...) }
        .collect { notes -> uiState = uiState.copy(progress = ProgressState.None, notes = notes, ...) }
}
```

3. **Pantalla Listar**: `val uiState = viewModel.uiState`, igual que Añadir y Detalle. No recoge ningún Flow.

**Las demás funciones** (`getNote`, `insert`, `delete`) son `suspend`, se piden una vez y siguen devolviendo un
`BaseResult`. Añadir solo necesita la lista actual para validar: `repository.getNotes().first()` dentro de un `try/catch`.

**Alternativa profesional.** En proyectos grandes se suele exponer el estado como `StateFlow` y recogerlo en la
pantalla con `collectAsStateWithLifecycle()`, que deja de recoger cuando la app está en segundo plano. Se explica en
la lección *Flujos de datos o Flows*; la librería `lifecycle-runtime-compose` está comentada en `app/build.gradle.kts`.

## SavedStateHandle: pasar el id de Listar a Detalle

1. Listar navega a `detail/3` (`Routes.detailRoute(id)`).
2. Navigation guarda el argumento `id = 3` en el `SavedStateHandle` de la entrada de Detalle.
3. `hiltViewModel()` crea `DetailNoteViewModel` y Hilt le pasa ese `SavedStateHandle` en el constructor:

```kotlin
@HiltViewModel
class DetailNoteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: NoteRepository
) : ViewModel() {
    private val noteId: Int = checkNotNull(savedStateHandle[Routes.ARG_ID])
    init { loadNote(noteId) }
    ...
}
```

Ni el NavHost ni `DetailNoteScreen` tocan el id.

## Qué hace la app

- **Listar** todas las notas (pulsación larga para **borrar**, con diálogo de confirmación). Mientras carga
  muestra «Cargando…» y, si no hay notas, `NoDataScreen`.
- **Detalle** de una nota al pulsarla (solo lectura).
- **Añadir** una nota con el FAB `+`: ID y título obligatorios y sin repetir.

## API en Render (carpeta `api-render`)

API Node/Express que guarda las notas en memoria (empieza con 3 notas de ejemplo).
Está publicada en **https://notas-api-deint.onrender.com/**.

| Método | Ruta          | Descripción                                                         |
|--------|---------------|---------------------------------------------------------------------|
| GET    | `/notes`      | todas las notas                                                     |
| GET    | `/notes/:id`  | una nota (404 si no existe)                                         |
| POST   | `/notes`      | crea una nota `{ "id": 7, "title": "...", "content": "..." }`       |
| PUT    | `/notes/:id`  | modifica una nota                                                   |
| DELETE | `/notes/:id`  | borra una nota                                                      |

En el POST el `id` es opcional: si llega se respeta y, si no, lo asigna el servidor.
Devuelve **409** si el `id` o el título (sin distinguir mayúsculas) ya existen.
La app usa GET, POST y DELETE; PUT queda para ampliar el ejercicio.

Probar en local:

```bash
cd api-render && npm install && npm start   # http://localhost:3000/notes
```

Desplegar en Render:

1. Sube este proyecto a GitHub.
2. En https://dashboard.render.com → **New → Blueprint** → elige el repositorio.
   Render lee `render.yaml` y crea el Web Service gratuito `notas-api-deint`.
   (Alternativa: **New → Web Service**, *Root Directory* `api-render`,
   *Build* `npm install`, *Start* `npm start`.)
3. Copia la URL que te da Render (terminada en `/`) en `BASE_URL` de `di/NetworkModule.kt`.

> El plan gratuito duerme el servicio tras 15 min sin uso: la primera petición
> puede tardar ~50 s (por eso los timeouts de OkHttp son de 60 s). Como los datos
> están en memoria, al reiniciarse vuelven las notas de ejemplo.

## Cómo abrir la app

1. Abre Android Studio → **Open** → selecciona esta carpeta.
2. Espera a que sincronice Gradle y ejecuta la app (▶) en un emulador o
   dispositivo con Android 7.0 (API 24) o superior.
