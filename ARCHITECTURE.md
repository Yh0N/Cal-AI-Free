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
├── Secrets.java                Configuración personal (API key, fuera de git)
│
├── ai/
│   └── GeminiClient.java       Prompt, esquema JSON, llamada HTTP con fallback y parseo
│
├── model/
│   ├── Food.java               Resultado del análisis (totales, alimentos y foto)
│   ├── Ingredient.java         Un alimento con gramos y calorías
│   └── HealthScore.java        Puntuación de salud de una comida (0 a 10)
│
├── data/
│   ├── Accounts.java           Cuentas locales y sesión (SharedPreferences)
│   ├── Goals.java              Metas, perfil, peso, check-in y matemática nutricional
│   ├── Cloud.java              Espejo opcional en Firestore (tolera fallos)
│   └── DayRepository.java      Comidas del día: clave, lectura/escritura y push
│
├── ui/
│   ├── PhotoSheet.java         Hoja de 1 a 3 fotos: cámara, galería, X y analizar
│   ├── ReviewSheet.java        Lista editable de alimentos antes de calcular
│   ├── MealSheet.java          Detalle de una comida guardada: macros, salud, ingredientes
│   ├── ProgressRingView.java   Anillo de progreso de la tarjeta "Separando ingredientes…"
│   └── Sheets.java             Estilo común de hojas inferiores y helper de dp
│
└── util/
    └── Images.java             Miniaturas, rotación EXIF, foto → base64 y copia local
```

## Reglas de dependencia

- `model` no depende de nadie (solo Java estándar).
- `ai` depende de `model` y de JSON; nunca de `android.*` ni de la UI.
- `data` depende de `android.content` (prefs) y de JSON; no conoce Activities.
- `ui` depende de `R`, `model` y `util`; recibe callbacks, no conoce `data`.
- `util` puede depender de `android.*`, no de la UI ni de datos.
- Las Activities son las únicas que tocan vistas y diálogos; delegan la lógica.

## Flujo de una comida

1. `MainActivity` pide cámara/galería y se la pasa a `ui.PhotoSheet`.
   La cámara muestra un marco de escaneo y el contador `n/3`.
2. `PhotoSheet` acumula hasta 3 fotos, permite quitarlas con la X, sumar otra
   desde cámara/galería o analizar. Al volver de la cámara muestra
   "Foto tomada. ¿Agregar otra?".
3. Mientras Gemini analiza, "Recientemente registrado" muestra la foto con un anillo
   de progreso (`ui.ProgressRingView`) y el texto "Separando ingredientes…".
4. `util.Images.encode()` convierte cada foto a base64 (máx. 1200 px, rotación aplicada).
5. `ai.GeminiClient.analyzePhotos()` llama a Gemini y devuelve un `model.Food`.
6. `MainActivity` guarda la primera foto en `filesDir/meals/` y la asocia al `Food`.
7. `ui.ReviewSheet` enumera `Food.ingredients` y permite editar descripción/gramos
   y agregar alimentos olvidados.
8. Si la lista no cambió, se reutiliza la estimación de las fotos (sin otra llamada);
   si cambió, `GeminiClient.analyzeFoods()` recalcula solo con texto.
   Si el usuario cancela la revisión (o el recálculo falla), se borra la foto copiada
   para no dejar archivos huérfanos en `filesDir/meals/`.
9. `MainActivity.applyFood()` guarda el día con `data.DayRepository` y lo espeja en la nube.
10. Tocar una comida de "Recientemente registrado" abre `ui.MealSheet` con la foto, la
    porción, los macros, la puntuación de salud (`model.HealthScore`) y los ingredientes.
    "Corregir resultado" vuelve a `ReviewSheet` y reemplaza esa comida en vez de
    agregar una nueva.
## Datos locales (SharedPreferences `calfree`)

| Clave | Contenido |
|---|---|
| `profile_<uid>` | Sexo, fecha de nacimiento, altura, peso, actividad, objetivo |
| `goals_<uid>` | kcal y macros calculados |
| `checkin_<uid>` | Último check-in |
| `weighhist_<uid>` | Historial de peso |
| `log_<uid>_<fecha>` | Comidas del día (JSON) |
| `upd_log_<uid>_<fecha>` | Marca de última subida a la nube |

## Próximos pasos sugeridos

1. **`ui/HomeView`**: separar el render del hero, anillos y tarjetas de `MainActivity`.
2. **Tests**: `Goals.compute()` y `GeminiClient.parse()` son puros y fáciles de testear.
3. **Reglas de Firestore**: publicarlas para activar el espejo en la nube
   (hoy el log muestra `PERMISSION_DENIED` y la app sigue funcionando en local).

## Build

```
JAVA_HOME="C:\Program Files\Java\jdk-21"
ANDROID_HOME="C:\Users\jhon1\AppData\Local\Android\Sdk"
gradle-8.9/bin/gradle.bat -p C:\Users\jhon1\projects\CalFree assembleDebug
```

O con el wrapper incluido en el repo: `gradlew assembleDebug`.
