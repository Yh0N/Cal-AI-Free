# Arquitectura de CalFree

App Android nativa (Java, una sola Activity principal) organizada en capas para que la UI
no se mezcle con la red, los datos ni el modelo.

## Estructura

```
com.jhon1.calfree
├── MainActivity.java           UI del inicio (calorías, macros, micros, progreso, perfil)
├── CameraActivity.java         Cámara (Camera2 + TextureView)
├── WeightHistoryActivity.java  Historial de peso
├── LoginActivity.java          Registro / inicio de sesión con Google
├── OnboardingActivity.java     Datos personales y cálculo del plan
├── RingView.java               Vista custom de los anillos
├── Secrets.java                Configuración (API key de Gemini, modelo por defecto)
│
├── ai/
│   └── GeminiClient.java       Prompt, esquema JSON, llamada HTTP con fallback y parseo
│
├── model/
│   ├── Food.java               Resultado del análisis (totales + alimentos)
│   └── Ingredient.java         Un alimento con gramos y calorías
│
├── data/
│   ├── Accounts.java           Cuentas locales y sesión (SharedPreferences)
│   ├── Goals.java              Metas, perfil, peso, check-in y matemática nutricional
│   └── Cloud.java              Espejo opcional en Firestore (tolera fallos)
│
└── util/
    └── Images.java             Miniaturas y foto → base64 con rotación EXIF corregida
```

## Reglas de dependencia

- `model` no depende de nadie (solo Java estándar).
- `ai` depende de `model` y de JSON; nunca de `android.*` ni de la UI.
- `data` depende de `android.content` (prefs) y de JSON; no conoce Activities.
- `util` puede depender de `android.*`, no de la UI ni de datos.
- Las Activities son las únicas que tocan vistas y diálogos; delegan la lógica.

## Flujo de una comida

1. `MainActivity` pide cámara/galería y acumula hasta 3 fotos (`pendingPhotos`).
2. La hoja de fotos permite agregar otra o analizar; cada miniatura se puede quitar.
3. `util.Images.encode()` convierte cada foto a base64 (máx. 1200 px, rotación aplicada).
4. `ai.GeminiClient.analyzePhotos()` llama a Gemini y devuelve un `model.Food`.
5. La hoja de revisión enumera `Food.ingredients` y permite editar descripción/gramos
   y agregar alimentos olvidados.
6. Si la lista no cambió, se reutiliza la estimación de las fotos (sin otra llamada);
   si cambió, `GeminiClient.analyzeFoods()` recalcula solo con texto.
7. `MainActivity.applyFood()` guarda el día en `SharedPreferences` y lo espeja en la nube.

## Datos locales (SharedPreferences `calfree`)

| Clave | Contenido |
|---|---|
| `profile_<uid>` | Sexo, edad, altura, peso, actividad, objetivo |
| `goals_<uid>` | kcal y macros calculados |
| `checkin_<uid>` | Último check-in |
| `weighhist_<uid>` | Historial de peso |
| `log_<uid>_<fecha>` | Comidas del día (JSON) |
| `upd_log_<uid>_<fecha>` | Marca de última subida a la nube |

## Próximos pasos sugeridos (refactor incremental)

1. **`data/DayRepository`**: centralizar `logKey`, carga/guardado del día y el push.
   Hoy `MainActivity` sigue leyendo `prefs` directo en varios lugares.
2. **`ui/PhotoSheet` y `ui/ReviewSheet`**: mover los diálogos fuera de `MainActivity`
   con callbacks (`onAnalyze`, `onCalculate`). Baja ~250 líneas de la Activity.
3. **`ui/HomeView`**: separar el render (hero, anillos, tarjetas) de la Activity.
4. **Tests**: `Goals.compute()` y `GeminiClient.parse()` son puros y fáciles de testear.

## Build

```
JAVA_HOME="C:\Program Files\Java\jdk-21"
ANDROID_HOME="C:\Users\jhon1\AppData\Local\Android\Sdk"
gradle-8.9/bin/gradle.bat -p C:\Users\jhon1\projects\CalFree assembleDebug
```
