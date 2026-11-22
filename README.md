# NotasSinViewModel

Proyecto de apoyo para la lección **ViewModel y Repositorio**, sección
*"El problema: un composable que lo hace todo"*.

Este proyecto reproduce, tal cual, el ejemplo "malo" de la lección: una pantalla
de notas donde **todo** —el estado de la lista, el texto del campo y la lógica
de validación/añadido— vive dentro de un único composable (`NotesBadScreen`),
sin ViewModel y sin Repositorio.

## Qué comprobar al ejecutarlo

1. Abre la app y añade una nota nueva.
2. Gira el dispositivo/emulador (o activa el modo oscuro, o simplemente cambia
   el tamaño de la ventana). Android recrea la `Activity`.
3. Observa que **la nota que acabas de añadir desaparece** y vuelve a quedar
   solo "Primera nota": el estado no ha sobrevivido porque estaba en el propio
   composable (`remember { mutableStateOf(...) }` dentro de `NotesBadScreen`,
   sin `rememberSaveable` ni ViewModel).
4. Compara con el proyecto `NotasViewModelRepositorio`, donde el estado vive en
   un `ViewModel` (que sí sobrevive a los cambios de configuración) y la lógica
   de negocio está en el `Repository`, no en el composable.

## Partes del proyecto

### Nivel superior

```
.
├── app/                       // Módulo Android: código Kotlin y recursos
├── build.gradle.kts           // Plugins declarados (se aplican en los módulos)
├── settings.gradle.kts        // Nombre del proyecto, repositorios y módulos
├── gradle.properties          // Opciones de Gradle
├── gradle/libs.versions.toml  // Catálogo de versiones y dependencias
├── gradlew / gradlew.bat      // Wrappers de Gradle (Linux/Windows)
├── gradle/wrapper/            // JAR y propiedades del wrapper
├── local.properties           // Ruta al SDK (local, ignorada por Git)
├── .gitignore                 // Excluye build/, .gradle/, .idea/, etc.
└── README.md                  // Estos apuntes
```

### Módulo `app`

```
app/
├── build.gradle.kts           // SDK 35, minSdk 24, Compose, Java 17
├── proguard-rules.pro         // Reglas de ofuscación (release)
└── src/main/
    ├── AndroidManifest.xml    // Declara MainActivity como launcher
    ├── java/com/example/notas/
    │   ├── MainActivity.kt    // ComponentActivity: solo setContent { ... }
    │   └── NotesBadScreen.kt  // NotesBadScreen + NotesBadContent + @Preview
    └── res/values/
        ├── strings.xml        // Textos de la interfaz
        └── themes.xml         // Tema Material (Theme.Notas)
```

### Código de la lección

- `MainActivity.kt`: arranca la app con `MaterialTheme` y muestra
  `NotesBadScreen`. No contiene estado ni lógica.
- `NotesBadScreen.kt`:
  - `NotesBadScreen` (**stateful**): guarda `notes` y `text` con `remember {
    mutableStateOf(...) }` y valida/añade las notas en el propio composable.
    Es justo el problema que se quiere demostrar.
  - `NotesBadContent` (**stateless**): solo dibuja la interfaz; recibe los
    datos y los eventos por parámetros, por eso tiene su `@Preview`.
- `strings.xml`: textos (`app_name`, `warning_rotation`, `new_note`, `add`,
  `no_notes`) centralizados en recursos.

**Sin ViewModel a propósito:** `app/build.gradle.kts` no incluye
`lifecycle-viewmodel-compose`. El estado usa `remember` (ni siquiera
`rememberSaveable`), así que se pierde al recrear la `Activity`.

## Cómo abrirlo

1. Abre Android Studio.
2. "Open" y selecciona esta carpeta.
3. Espera a que sincronice Gradle y ejecuta la app (▶) en un emulador o
   dispositivo (Android 7.0 o superior).
