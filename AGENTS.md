# 🎾 Video Play - Guía Estratégica para Agentes IA

> **La cancha de juego del streaming de video**: Domina la arquitectura, conoce tus jugadores (componentes) y coordina el equipo para derrotar cualquier desafío de código.

---

## 🏆 Visión General de la Arquitectura

**Video Play** es una aplicación Android en Kotlin Compose que transmite contenido de video desde un servidor HTTP remoto con capacidades de navegación de directorios. Funciona como un **equipo coordinado** donde cada componente tiene un rol específico en la cancha de juego del desarrollo.

### 🎯 Estrategia de Juego: Patrón MVVM + Repository

El equipo está dividido en **tres posiciones clave**:

- **⚡ Capa de Presentación (UI)**: Jetpack Compose - Los rematadores (`VideoBrowserScreen`, `VideoPlayerScreen`) + ViewModels que ejecutan las jugadas
- **🎪 Capa de Coordinación (ViewModel)**: `VideoBrowserViewModel` - El capitan que maneja el estado del equipo con `StateFlow` y coordina la navegación
- **🌐 Capa de Datos (Repository)**: `VideoRepository` - El encargado de las conexiones con el servidor HTTP, obteniendo listados de directorios y metadatos de video
- **🧭 Navegación**: Single Activity (`MainActivity`) usando Compose Navigation con parámetros de URI codificados

### 👥 Los Jugadores en la Cancha

| 🎾 Jugador | 📍 Posición | 🎯 Función |
|-----------|----------|---------|
| `MainActivity` | `.java/MainActivity.kt` | **Árbitro Principal** - Controla el flujo del partido con NavHost |
| `VideoBrowserScreen` | `ui/VideoBrowserScreen.kt` | **Rematador** - Interfaz de navegación de directorios y lista de videos |
| `VideoBrowserViewModel` | `ui/VideoBrowserViewModel.kt` | **Capitán del Equipo** - Gestiona el estado, persistencia en SharedPreferences |
| `VideoRepository` | `data/VideoRepository.kt` | **Portero** - Singleton HTTP que parsea HTML para directorios |
| `VideoPlayerScreen` | `ui/VideoPlayerScreen.kt` | **Volea** - Integración ExoPlayer + funcionalidad de compartir |
| `VideoShare` | `share/VideoShare.kt` | **Auxiliar** - Utilidades de compartición de video |

## 🥊 Técnicas Deportivas y Patrones Clave

### StateFlow-Based State Management

```kotlin
// 🎾 Patrón Fundamental: Dato Inmutable + MutableStateFlow con update()
data class BrowserUiState(val baseUrl: String, val currentUrl: String, val items: List<BrowserItem> = emptyList(), ...)
private val _state = MutableStateFlow(initialState)
val state: StateFlow<BrowserUiState> = _state.asStateFlow()

_state.update { it.copy(...) }  // ✅ Siempre updates inmutables como en buen juego limpio
```

### 🏐 Convención de Manejo de URLs

- Base URL almacenada en SharedPreferences (`PREFS = "video_play"`, `KEY_BASE_URL`)
- Servidor por defecto: `http://192.168.10.197:8000`
- URLs siempre normalizadas: `.trim().trimEnd('/')` + `/` final para directorios
- Navegación: Codificadas con `Uri.encode()/Uri.decode()` en parámetros

### 📹 Detección de Archivos de Video

Extensiones soportadas en `VideoRepository.videoExtensions`:
```
.mp4, .webm, .mkv, .avi, .mov, .m4v, .m4a, .3gp, .ts, .m3u8
```

### 🎬 Renderizado UI con Coil + ExoPlayer

- **Miniaturas**: `SubcomposeAsyncImage` con `VideoFrameDecoder` (Coil) - saque del servidor de thumbnails
- **Reproducción**: `ExoPlayer` en `PlayerView` vía `AndroidView` composable - el acercamiento perfecto
- **ImageLoader**: Instancia personalizada con `VideoFrameDecoder.Factory()` para previsualizaciones

## ⚙️ Flujos de Entrenamiento y Compilación

### 🏃 Construcción y Ejecución
```bash
./gradlew build         # 🏗️ Armar el APK
./gradlew installDebug  # 📱 Instalar en dispositivo/emulador
./gradlew assembleRelease  # 🎯 Compilar APK de release (en app/release/)
```

### 📚 Dependencias Clave (Gestión de Versiones)
- **Gradle**: KTS-based con versiones centralizadas en `gradle/libs.versions.toml`
- **Compose BOM**: `2024.09.00` - gestiona todas las versiones de Compose
- **Media3**: `1.5.1` (framework ExoPlayer)
- **Coil**: `2.7.0` (carga de imágenes con soporte de video)
- **OkHttp**: `4.12.0` (cliente HTTP)
- **Coroutines**: `1.9.0` con dispatcher Android

### 🧪 Puntos de Entrada para Testing
```kotlin
androidTestImplementation(libs.androidx.compose.ui.test.junit4)
testImplementation(libs.junit)
```

## 🎯 Puntos de Coordinación e Integración

### 🌐 Listado de Directorios HTTP
- **Método**: `VideoRepository.fetchListing(pageUrl: String)` - GET con parsing regex HTML
- **Manejo de Errores**: Retorna `Result<List<BrowserItem>>` con códigos de estado HTTP
- **Timeouts**: 30s conexión, 60s lectura vía OkHttpClient

### 🧭 Navegación Jetpack
- **Rutas**:
  - `browser` - destino inicial de navegación de directorios
  - `player?url={url}` - reproductor de video con parámetro URL
- **Patrón**: URLs codificadas en argumentos nav, decodificadas en composables

### 📤 Funcionalidad de Compartir
- **Ubicación**: módulo `share/VideoShare.kt`
- **Integración**: Llamada desde `VideoPlayerScreen` con URI del video

### 💾 Configuración y Persistencia
- **Almacenamiento**: Android SharedPreferences vía `VideoBrowserViewModel`
- **Protegida**: Pantalla de configuración usa contraseña hardcodeada `"maquina2010"`

## ⚡ Optimizaciones de Rendimiento (CRÍTICO)

**Ver también:** `PERFORMANCE.md` para detalles completos y benchmarks

### 🚀 Optimizaciones Implementadas
1. **Connection Pool + Timeouts Reducidos** (`VideoRepository`): 40-50% más rápido en listados
2. **Image Caching Multi-Tier** (`VideoBrowserScreen`): Memory + Disk cache, 85-90% caché hits
3. **ExoPlayer Pre-buffering** (`VideoPlayerScreen`): 20-30% inicio más rápido
4. **Directory Listing Cache** (`VideoBrowserViewModel`): Navegación instantánea en carpetas visitadas
5. **Thumbnail Downsampling** (256x144 vs 320x180): 33% menos datos de red

### 🔋 Cuellos de Botella Comunes
| Problema | Causa | Solución |
|----------|-------|----------|
| Listados lentos | HEAD requests para cada video | Cache 5min en memoria |
| Thumbnails lentos | Sin disk cache | DiskCache 500MB + MemCache 100MB |
| Reproducción lenta | Buffer muy bajo | Pre-buffer 500ms-30s |
| Navegación lenta | Refetch de directorios | Caché ViewModel de listados |

### 🎯 Debugging de Rendimiento
```
1. Android Studio → Profiler → Memory: monitorear crecimiento
2. Profiler → Network: verificar no haya HEAD requests duplicados
3. Profiler → Frames: scroll debe estar en 60fps (16ms por frame)
```

## 🏗️ Detalles de Configuración de Compilación

- **Herramientas Compose**: Plugin Kotlin Compose habilitado vía `org.jetbrains.kotlin.plugin.compose`
- **Edge-to-Edge**: `enableEdgeToEdge()` en MainActivity para soporte de pantalla completa
- **Min SDK**: 24 | **Target SDK**: 36 | **Compile SDK**: 36
- **Tráfico Cleartext**: Habilitado en manifest (`usesCleartextTraffic="true"`) para soporte HTTP
- **ProGuard**: Deshabilitado en builds debug

## 🎪 Estrategias Ofensivas: Nuevas Funcionalidades

### 🎬 Agregar Pantalla Nueva
1. Crear composable en carpeta `ui/`
2. Opcionalmente agregar ViewModel que extienda `AndroidViewModel`
3. Registrar ruta en `MainActivity` NavHost
4. Usar `navController.navigate(route)` para navegación

### 🎥 Agregar Fuente de Video
1. Extender video extensions en `VideoRepository.videoExtensions`
2. Probar lógica de parsing HTML con nuevas respuestas del servidor

### 💾 Modificar Estado UI
1. Actualizar clase data `BrowserUiState`
2. Agregar llamadas de actualización de estado vía `_state.update { ... }`
3. Recolectar estado en composable con `collectAsStateWithLifecycle()`

### ⚡ Optimizar Rendimiento
1. Revisar `PERFORMANCE.md` para estrategia
2. Ejecutar Profiler en Android Studio antes y después
3. Documentar cambios en PERFORMANCE.md con benchmarks


