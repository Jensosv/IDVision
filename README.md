# IDVision

Aplicación Android desarrollada con **Jetpack Compose** y **Clean Architecture** para escanear documentos de identidad (parte frontal y reverso) y extraer texto estructurado mediante OCR usando **Azure AI Vision (Image Analysis API)**.

---

## Capturas de pantalla
    
### Flujo principal (Portrait)

<table>
  <tr>
    <td align="center"><b>Escáner</b></td>
    <td align="center"><b>Consejos</b></td>
    <td align="center"><b>Revisión</b></td>
    <td align="center"><b>Datos extraídos</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home_portrait.jpeg" width="200" alt="Escáner Portrait" /></td>
    <td align="center"><img src="docs/screenshots/scan_tips_dialog.jpeg" width="200" alt="Consejos de escaneo" /></td>
    <td align="center"><img src="docs/screenshots/preview_doc_to_scan.jpeg" width="200" alt="Revisión de documento" /></td>
    <td align="center"><img src="docs/screenshots/info_extracted_dialog.jpeg" width="200" alt="Datos extraídos" /></td>
  </tr>
</table>

### Diseño adaptable (Landscape)

<table>
  <tr>
    <td align="center"><b>Escáner Landscape</b></td>
    <td align="center"><b>Revisión Landscape</b></td>
    <td align="center"><b>Resultados Landscape</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home_landscape.jpeg" width="280" alt="Escáner Landscape" /></td>
    <td align="center"><img src="docs/screenshots/preview_doc_to_scan_landscape.jpeg" width="280" alt="Revisión Landscape" /></td>
    <td align="center"><img src="docs/screenshots/info_extracted_landscape_dialog.jpeg" width="280" alt="Resultados Landscape" /></td>
  </tr>
</table>

<details>
<summary><b>Ver más capturas (inicio, permisos y galería)</b></summary>
<br />
<table>
  <tr>
    <td align="center"><b>Inicio</b></td>
    <td align="center"><b>Permiso de cámara</b></td>
    <td align="center"><b>Permiso bloqueado</b></td>
    <td align="center"><b>Galería (Photo Picker)</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/open_idvision.jpeg" width="190" alt="Inicio IDVision" /></td>
    <td align="center"><img src="docs/screenshots/request_camera_permission.jpeg" width="190" alt="Solicitud de permiso de cámara" /></td>
    <td align="center"><img src="docs/screenshots/camera_permission_declined.jpeg" width="190" alt="Permiso de cámara bloqueado" /></td>
    <td align="center"><img src="docs/screenshots/gallery_access.jpeg" width="190" alt="Photo Picker sin permisos" /></td>
  </tr>
</table>
</details>

---

## Características principales

- **Escáner CameraX a pantalla completa:** captura en alta resolución en memoria con `ImageCapture` + `ViewPort`, enfoque táctil (*tap-to-focus*) con indicador visual animado y control de linterna.
- **Encuadre exacto (WYSIWYG):** marco personalizado dibujado en Compose `Canvas` (proporción estándar ISO/IEC 7810 ID-1) que recorta la captura exactamente al área visible dentro del recuadro.
- **Modo Revisión:** permite verificar la foto antes de enviarla al OCR, rotarla 90° fuera del hilo principal o tomar una nueva captura.
- **Importación desde Galería sin permisos:** utiliza el Photo Picker nativo de Android (`PickVisualMedia`), sin solicitar permisos de almacenamiento.
- **Flujo Frontal y Reverso:** escaneo de ambos lados en una sola pantalla reutilizable, cambio de lado en cualquier momento y diálogo de resultados con pestañas, porcentaje de precisión, copiar y compartir.
- **Diseño adaptable:** soporte completo para orientación **Portrait y Landscape**, tema **Claro y Oscuro** (Material 3) e ícono adaptativo 100% vectorial (con soporte para íconos temáticos monocromáticos en Android 13+).
- **Manejo robusto de permisos y errores:** detecta permisos de cámara denegados permanentemente con acceso directo a Ajustes y re-verificación automática al volver (`ON_RESUME`), además de diferenciar entre imagen sin texto legible y errores de red/OCR.

---

## Arquitectura

**IDVision** aplica **Clean Architecture + MVVM (UDF con `StateFlow`)**, manteniendo la capa `domain` 100% en Kotlin puro sin dependencias de Android ni librerías de red:

```text
ui (Jetpack Compose + ViewModel + StateFlow)
  │
  ▼
domain (Kotlin puro: Modelos, Interfaz de Repositorio, Caso de Uso, Excepciones)
  ▲
  │ (Inversión de Dependencias con Hilt @Binds)
data (Retrofit + kotlinx-serialization DTOs, Mappers, Implementación del Repositorio)
```

### Estructura de paquetes

```text
dev.emlabs.idvision
├── domain
│   ├── model        # ScannedDocument, DocumentSide, NoTextDetectedException
│   ├── repository   # OcrRepository (interfaz)
│   └── usecase      # AnalyzeIdDocumentUseCase
├── data
│   ├── remote
│   │   ├── api      # AzureVisionApi (Retrofit)
│   │   └── dto      # DTOs @Serializable (Azure Vision 2024-02-01 + fallback legacy)
│   ├── mapper       # AzureOcrResponseDto -> ScannedDocument
│   └── repository   # OcrRepositoryImpl
├── di               # Módulos Hilt (NetworkModule, RepositoryModule)
└── ui
    ├── theme        # Tema Material 3 Claro y Oscuro
    └── scanner      # ScannerScreen, ScannerViewModel, ImageProcessing y componentes
```

---

## Stack tecnológico

| Categoría | Tecnología |
|---|---|
| Lenguaje | Kotlin |
| Interfaz de usuario | Jetpack Compose, Material 3, Custom Canvas |
| Arquitectura | Clean Architecture, MVVM, Flujo Unidireccional (`StateFlow`) |
| Inyección de dependencias | Hilt (KSP) |
| Red y serialización | Retrofit, OkHttp, `kotlinx.serialization` |
| Cámara | CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) |
| Asincronía | Kotlin Coroutines |
| Servicio OCR | Azure AI Vision Image Analysis API (`2024-02-01`) |
| Pruebas | JUnit 4, `kotlinx-coroutines-test` |

---

## Configuración del proyecto

Las credenciales de Azure AI Vision se leen desde `local.properties` (archivo ignorado por Git) y se exponen mediante `BuildConfig`.

1. Clona el repositorio.
2. Crea un recurso de **Azure AI Vision** (la capa gratuita `F0` sirve para pruebas).
3. Agrega tu endpoint y clave en `local.properties` (puedes guiarte con [`local.properties.example`](local.properties.example)):

```properties
AZURE_VISION_BASE_URL=https://<tu-recurso>.cognitiveservices.azure.com/
AZURE_VISION_API_KEY=<tu-clave-de-suscripcion-azure-vision>
```

4. Sincroniza Gradle y ejecuta la app en un dispositivo físico o emulador.

---

## Ejecutar pruebas unitarias

```bash
./gradlew testDebugUnitTest
```

Las pruebas unitarias cubren `AnalyzeIdDocumentUseCase`, `OcrResponseMapper` (tanto el formato `2024-02-01` con `blocks` como el fallback `2023-02-01-preview` con `pages`) y las transiciones de estado de `ScannerViewModel` (flujo frontal/reverso, detección sin texto y manejo de errores).
