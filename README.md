# null-calisthenics

Aplicación Android para rutinas, ejercicios y temporizadores de calistenia (`Calisthenics`).

## Especificaciones

- **Application ID**: `com.nulldnx.calistenia`
- **Versión**: `1.0.0` (`versionCode = 1`)
- **SDK**: `minSdk 21` / `targetSdk 34` / `compileSdk 34`
- **Lenguaje**: Kotlin

## Características

- Catálogo local de ejercicios y rutinas con base de datos SQLite (`CalisteniaDbHelper.kt`).
- Soporte para **biseries, triseries y cuatriseries** con repeticiones por subserie.
- Temporizadores rápidos con retardo de preparación opcional y preservación de estado al recrear la actividad o cambiar de tema.
- Alertas de audio y vibración (`SoundHapticManager.kt`).
- Cambio de tema claro/oscuro (`ThemeUtils.kt`).

## Estructura principal

- `MainActivity.kt`, `CalisteniaDbHelper.kt`, `WorkoutModels.kt`, `Exercise.kt`
- `ExercisesAdapter.kt`, `QuickTimersAdapter.kt`, `SelectableExercisesAdapter.kt`, `WorkoutConfigAdapter.kt`
- `SoundHapticManager.kt`, `ThemeUtils.kt`

## Compilación

```bash
./gradlew assembleDebug
```
