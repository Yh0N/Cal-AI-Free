# CalFree

CalFree es una app Android personal para registrar comidas y estimar calorías,
macros y micronutrientes a partir de una foto. Está pensada para un grupo chico
de personas: cada cuenta ve solamente sus propias comidas.

No es un producto comercial ni un reemplazo de un profesional de la salud. Las
estimaciones son aproximadas y sirven como guía.

## Funciones

- Registro e inicio de sesión con Google.
- Plan personalizado con fecha de nacimiento, sexo, altura, peso, actividad y
  objetivo. La edad se calcula sola a partir de la fecha.
- Cálculo de la meta diaria con la fórmula Mifflin-St Jeor.
- Análisis de comidas con una o varias fotos desde cámara o galería.
- Lista editable de alimentos antes de calcular: agregar, corregir cocción y gramos.
- Alta de comida por código de barras usando Open Food Facts.
- Inicio con calorías restantes (en rojo si te pasás), total de la semana,
  anillos de macros y puntaje de salud.
- Historial de comidas con foto, detalle y borrado con confirmación.
- Progreso con historial de peso, racha y resumen de los últimos días.
- Edición del peso y la altura desde **Editar mis datos del plan**.
- Datos separados por cuenta y guardados localmente.
- UI oscura, tipografía Inter e íconos vectoriales, sin emojis.

## Requisitos

- Android 12 o superior (`minSdk 32`).
- Conexión a internet para el análisis con Gemini y la consulta de códigos de barras.
- Para compilar: JDK 17 o superior, Android SDK Platform 35 y Gradle 8.9+.

## Instalar desde un APK

Esta es la forma más simple si ya tenés un APK compilado, por ejemplo
`cal-free.apk`.

1. Pasá el APK al teléfono por cable USB, Google Drive, Telegram o cualquier
   otro medio.
2. Abrilo desde la app de archivos del teléfono.
3. Si Android lo pide, habilitá **Instalar apps desconocidas** para la app de
   archivos o el navegador que estés usando.
4. Tocá **Instalar** y después **Abrir**.

También se puede instalar por ADB con el teléfono conectado y la depuración USB
activada:

```bash
adb install -r cal-free.apk
```

Si ya hay una versión instalada con la misma firma, `-r` la actualiza sin borrar
los datos. Si Android rechaza la instalación por una firma distinta, hay que
desinstalar la versión anterior; eso elimina los datos locales de la app.

## Primeros pasos

1. Abrí CalFree e iniciá sesión con Google.
2. Completá tu plan: sexo, fecha de nacimiento, altura, peso, actividad y
   objetivo.
3. En **Inicio**, tocá el botón **+** para sacar una foto, elegir una imagen o
   escanear un código de barras.
4. Revisá los alimentos y los gramos antes de agregar la comida al día.
5. En **Perfil** podés editar el plan, ver el historial de peso y cambiar los
   colores de los anillos.

## Compilar desde el código

1. Instalá JDK 17 o superior y Android SDK Platform 35.
2. Abrí el proyecto en Android Studio o configurá `local.properties` con la ruta
   del SDK:

   ```properties
   sdk.dir=C:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
   ```

3. Creá tu archivo de secretos:

   ```bash
   cp app/src/main/java/com/jhon1/calfree/Secrets.java.example \
      app/src/main/java/com/jhon1/calfree/Secrets.java
   ```

   En Windows:

   ```powershell
   Copy-Item app\src\main\java\com\jhon1\calfree\Secrets.java.example `
             app\src\main\java\com\jhon1\calfree\Secrets.java
   ```

4. Abrí `Secrets.java` y reemplazá `TU_API_KEY_DE_GEMINI` por tu key de
   [Google AI Studio](https://aistudio.google.com/apikey).

5. Compilá:

   ```bash
   # Linux / macOS
   ./gradlew assembleDebug

   # Windows
   gradlew.bat assembleDebug
   ```

6. El APK queda en:

   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

7. Instalalo en el teléfono:

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## Configuración de Firebase

El repo incluye `app/google-services.json` para el proyecto de Firebase actual.
Si vas a usar tu propio proyecto:

1. Creá un proyecto en [Firebase Console](https://console.firebase.google.com/).
2. Habilitá Authentication con Google.
3. Descargá tu `google-services.json` y reemplazá `app/google-services.json`.
4. Configurá el cliente OAuth de Android con el package `com.jhon1.calfree` y la
   huella SHA-1 de tu firma.
5. Publicá las reglas de Firestore antes de activar la sincronización.

La copia a Firestore es opcional. Hoy la sincronización en la nube está
desactivada porque faltan publicar las reglas del proyecto; el log puede mostrar
`PERMISSION_DENIED`.

## Privacidad y datos

- El perfil, las metas, las comidas y el historial de peso se guardan localmente
  en el teléfono.
- Cada cuenta tiene sus propios datos; la app no mezcla comidas entre cuentas.
- La foto se envía a Gemini para el análisis cuando usás esa función.
- El código de barras se consulta en Open Food Facts.
- No hay analytics ni publicidad.
- `Secrets.java` está en `.gitignore`: la API key nunca debe subirse al repo.
- No distribuyas un APK compilado con tu propia API key.

## Estructura del proyecto

```text
app/src/main/java/com/jhon1/calfree/
├── MainActivity.java           Inicio, comidas, progreso y perfil
├── LoginActivity.java          Cuentas con Google
├── OnboardingActivity.java     Alta y edición del plan
├── WeightHistoryActivity.java  Historial de peso
├── CameraActivity.java         Cámara Camera2
├── BarcodeActivity.java        Lector de códigos de barras
├── RingView.java               Anillos de progreso
├── ai/GeminiClient.java        Prompt, esquema JSON y llamadas a Gemini
├── data/
│   ├── Accounts.java           Cuentas locales
│   ├── Goals.java              Perfil, metas e historial de peso
│   ├── ProductLookup.java      Consulta a Open Food Facts
│   └── Cloud.java              Copia opcional a Firestore
├── model/                      Food e Ingredient
├── ui/BarcodeSheet.java        Hoja de producto y cantidad
└── util/Images.java            Miniaturas, EXIF y foto a base64
```

Ver [ARCHITECTURE.md](ARCHITECTURE.md) para el detalle de capas y el flujo de
una comida.

## Problemas comunes

**`adb devices` muestra `unauthorized`**

Desbloqueá el teléfono y aceptá el cartel **Permitir depuración USB**. Si no
aparece, probá:

```bash
adb kill-server
adb start-server
adb devices
```

**No se puede instalar el APK**

Verificá que la opción **Instalar apps desconocidas** esté habilitada para la
app desde la que abrís el archivo. Si el error es de firma distinta, desinstalá
la versión anterior (se pierden los datos locales).

**La cámara o el código de barras no abren**

Revisá el permiso de cámara en Ajustes de Android. Si el producto no está en
Open Food Facts, la app ofrece cargarlo a mano.

**El análisis de fotos falla**

Revisá la conexión a internet y que `Secrets.java` tenga una API key válida de
Gemini.

## Estado del proyecto

Proyecto personal, sin publicación en Google Play. `main` es la rama estable;
los cambios se desarrollan en ramas `feature/...` y se prueban en un teléfono
antes de integrarse.
