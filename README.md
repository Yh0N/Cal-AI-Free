# CalFree

App Android personal para estimar calorías y macros sacándole una foto a la comida
con Gemini. Replica la idea de Cal AI, sin suscripciones y para un grupo chico de
personas: cada cuenta ve solo sus propias comidas.

## Funciones

- Registro con Google y plan personalizado (Mifflin-St Jeor, actividad, objetivo).
- Análisis de comidas con 1 a 3 fotos desde cámara o galería multi-selección.
- Lista editable de alimentos antes de calcular (agregar, corregir cocción, gramos).
- Inicio con calorías restantes, anillos de macros, micronutrientes y puntaje de salud.
- "Subido recientemente" con foto real de la comida y borrado con confirmación.
- Progreso con historial de peso y racha de 7 días.
- Copia opcional a Firestore (desactivada hasta publicar reglas).
- UI oscura, tipografía Inter e íconos vectoriales (sin emojis).

## Estructura

```
app/src/main/java/com/jhon1/calfree
├── MainActivity.java           Inicio, comidas y ajustes
├── CameraActivity.java         Cámara Camera2
├── LoginActivity.java          Cuentas con Google
├── OnboardingActivity.java     Datos personales y plan
├── WeightHistoryActivity.java  Historial de peso
├── RingView.java               Anillos de progreso
├── ai/GeminiClient.java        Prompt, esquema JSON y llamadas a Gemini
├── model/                      Food, Ingredient
├── data/                       Accounts, Goals, Cloud
└── util/Images.java            Miniaturas, rotación EXIF y foto → base64
```

Ver [ARCHITECTURE.md](ARCHITECTURE.md) para el detalle de capas y el flujo de una comida.

## Compilar

Requisitos: JDK 17+ y Android SDK 35.

```bash
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Configurar la API key

El proyecto no incluye la key de Gemini (está fuera del repo por seguridad):

1. Copiá `app/src/main/java/com/jhon1/calfree/Secrets.java.example` a
   `Secrets.java` en la misma carpeta.
2. Reemplazá `TU_API_KEY_DE_GEMINI` por tu key de
   [Google AI Studio](https://aistudio.google.com/apikey).
3. Compilá e instalá.

## Privacidad y estado

- Los datos del día, el perfil y el peso se guardan localmente en `SharedPreferences`.
- La copia a Firestore es opcional y hoy está inactiva: faltan publicar las reglas
  del proyecto `cal-ai-free`, por eso el log muestra `PERMISSION_DENIED`.
- No distribuyas un APK compilado con tu propia key.
