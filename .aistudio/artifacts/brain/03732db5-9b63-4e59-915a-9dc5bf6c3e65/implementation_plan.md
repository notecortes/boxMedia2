# boxMedia — Centro Multimedia Total

**boxMedia** es una aplicación Android nativa en Jetpack Compose diseñada como el centro de control definitivo para descubrir, rastrear y organizar **películas, series, libros, música y videojuegos** en un solo lugar. Combina búsqueda unificada multiplataforma al estilo JustWatch, listas personalizadas con contexto de recomendación (*quién te lo recomendó y por qué*), notificaciones de estrenos, estadísticas detalladas, recomendaciones personalizadas con IA y doble copia de seguridad (nube con Google + archivo JSON portátil).

---

## Revisión del Usuario y Decisiones Confirmadas

> [!IMPORTANT]
> Todas las decisiones principales quedaron confirmadas en la fase de entrevista. Al aprobar este plan, el primer paso de implementación será activar el flujo de autorización de **Firebase** (Firestore, Autenticación con Google y Firebase AI Logic) antes de generar la aplicación completa.

- **Nombre de la aplicación**: `boxMedia` (identidad sincronizada en launcher y metadatos).
- **Estética visual**: **Cine editorial oscuro con acentos ámbar**, acompañado de un modo claro editorial cálido de alto contraste y selector rápido de tema (Sistema / Oscuro / Claro).
- **Fuentes de catálogo**: **APIs reales abiertas sin clave** (TVMaze, iTunes Search, Open Library, CheapShark y FreeToGame) combinadas con **TMDB opcional** (mediante el panel de Secrets con `TMDB_API_KEY`) para enriquecer disponibilidad de streaming por país (JustWatch/TMDB), estrenos y tráilers oficiales de YouTube.
- **Copia de seguridad y recuperación**: **Sincronización en la nube con Google (Firebase Firestore)** para restauración automática entre dispositivos, más **exportación e importación en archivo JSON** mediante el selector nativo de Android (sin permisos invasivos de almacenamiento).

---

## 1. Visión General y Concepto Central

- **Qué hace**: Unifica el catálogo de 5 mundos culturales (Cine, Series, Libros, Música y Videojuegos) en una experiencia rápida y coherente. Permite consultar en qué plataforma o tienda está disponible cada título, abrir el tráiler o vista previa, guardarlo en favoritos o listas personalizadas, anotar quién lo recomendó y por qué, registrar progreso por formato, recibir alertas de nuevos estrenos y descubrir nuevas joyas con recomendaciones generadas a partir de tus gustos reales.
- **Usuario objetivo**: Aficionados al cine, series, lectura, música y videojuegos cansados de dividir su seguimiento en 4 o 5 apps distintas (JustWatch, Letterboxd, Goodreads, Backloggd, listas sueltas en notas) y que buscan control total de su backlog y privacidad de sus datos.
- **Propuesta de valor (incluyendo funciones más pedidas en redes)**:
  1. **Filtro "Solo mis plataformas"**: Un interruptor instantáneo para mostrar únicamente títulos disponibles en las suscripciones que realmente pagas (Netflix, Prime Video, Disney+, Max, Apple TV+, Filmin, Movistar+, Spotify, Game Pass, PS Plus, Steam, Kindle, etc.).
  2. **Contexto de recomendación real**: Campos dedicados en cada elemento para registrar *Recomendado por* (persona/fuente), *Nota personal*, *Prioridad* (Alta/Media/Baja) y *Estado de ánimo (Mood)*.
  3. **Ruleta Inteligente "¿Qué disfruto hoy?"**: Resuelve la parálisis de decisión eligiendo automáticamente un título de tu lista pendiente filtrado por categoría, tiempo disponible, estado de ánimo o tus plataformas activas.
  4. **Progreso adaptado a cada formato**: Temporada/episodio en series, páginas leídas en libros, horas y plataforma en videojuegos, re-visionados en cine y valoración de 0.5 a 5.0 estrellas.
  5. **Calendario y alertas de estrenos**: Seguimiento de próximos lanzamientos con recordatorios locales nativos de Android.

---

## 2. Experiencia de Usuario y Diseño Visual

### Flujos Principales del Usuario

1. **Acceso e Inicio Rápido**:
   - Pantalla de bienvenida editorial con inicio de sesión en un toque con **Google (Credential Manager)** para habilitar sincronización y backup en la nube.
   - Al entrar, la pantalla **Explorar** muestra un gran cartel editorial destacado (*Hero Banner*), barra de búsqueda unificada con pestañas rápidas por formato (*Todo, Cine, Series, Libros, Música, Juegos*), interruptor *"Solo mis plataformas"* y carruseles de tendencias y próximos estrenos.
2. **Ficha Detallada con Portada Grande**:
   - Portada full-bleed de gran tamaño a sangre (*edge-to-edge*) con degradado cinematográfico hacia la superficie oscura/clara, puntuación, año, duración/páginas/plataforma y botón destacado **Ver Tráiler / Avance** (abre el tráiler oficial en YouTube o vista previa disponible).
   - Sección **"Dónde verlo / conseguirlo"** con insignias claras por tipo de acceso (Suscripción, Alquiler, Compra, Gratis / Tienda digital) y acceso directo a la plataforma.
   - Panel de acciones rápidas: Favorito, Estado (*Quiero ver/leer/jugar, En progreso, Completado, Abandonado*), Añadir a listas personalizadas, Alerta de estreno y editor estructurado de **Nota y "Recomendado por"**.
3. **Mi Biblioteca y Listas Personalizadas**:
   - Pestañas para **Pendientes (Watchlist)**, **Favoritos**, **En progreso**, **Completados** y **Listas personalizadas** (creación, edición, color/icono y ordenación por prioridad, fecha o calificación).
   - Acceso directo al botón flotante/acción de **Ruleta "¿Qué toca hoy?"** que sugiere un título de tus pendientes con animación fluida.
4. **Estrenos y Notificaciones**:
   - Feed cronológico de próximos lanzamientos y estrenos recientes con filtro por formato y plataformas.
   - Suscripción individual por título o categoría con envío real de notificaciones locales de Android (solicitando permiso `POST_NOTIFICATIONS` en Android 13+ de forma amable y bajo demanda).
5. **Estadísticas, Recomendaciones IA y Backup**:
   - **Panel de Estadísticas**: Distribución visual por formato multimedia (gráficos nativos en Compose `Canvas`), horas/títulos completados, distribución de valoraciones, plataformas más usadas, estimación del backlog y racha mensual.
   - **Motor de Recomendaciones IA (Firebase AI Logic)**: Analiza tus favoritos, notas y valoraciones para generar recomendaciones cruzadas personalizadas (explicando el porqué de cada sugerencia y permitiendo buscarla o añadirla a pendientes en un toque).
   - **Centro de Backup y Ajustes**: Estado de sincronización en Firestore, botón de **Exportar backup JSON**, **Restaurar desde JSON**, gestor de *Mis plataformas*, país de catálogo (`ES`, `US`, `MX`, etc.) y selector de tema (Oscuro / Claro / Sistema).

### Identidad Visual y Tema

- **Dirección estética**: *Cine editorial oscuro* (inspirado en salas de proyección, revistas de crítica cultural y colecciones de vinilo/edición coleccionista). Superficies profundas con contraste limpio, sin tarjetas grises genéricas ni degradados estridentes.
- **Paleta de colores y modo oscuro / claro**:
  - *Modo Oscuro (Predeterminado)*:
    - Fondo principal (`background`): Obsidiana cinematográfica `#0D0E12`
    - Superficies elevadas (`surfaceContainer` / `surfaceVariant`): Grafito cálido `#161820` y `#20232E`
    - Acento primario (`primary`): Ámbar proyector `#F5A623` (con texto oscuro `#1A1200` para contraste AAA)
    - Acento secundario (`secondary`): Terracota coral suave `#E06D53` para destacados editoriales y alertas
    - Terciario (`tertiary`): Verde salvia `#4CC38A` para etiquetas de disponibilidad incluida en suscripción
    - Texto principal (`onBackground`): Marfil suave `#F4F2EC` y secundario `#A3A7B5`
  - *Modo Claro Editorial*:
    - Fondo principal (`background`): Papel editorial cálido `#F8F6F1`
    - Superficies (`surfaceContainer`): Blanco pergamino `#FFFFFF` y `#EFECE4`
    - Acento primario (`primary`): Ámbar tostado profundo `#B86E00` (alto contraste sobre claro)
    - Texto principal (`onBackground`): Tinta carbón `#15171E`
- **Tipografía y jerarquía**:
  - Tipografía descargada e integrada localmente (`res/font/`): **Fraunces** o **Playfair Display** para titulares editoriales y títulos de portadas destacadas, combinada con **Plus Jakarta Sans** para cuerpo, metadatos, chips y navegación, y **JetBrains Mono** para contadores numéricos, puntuaciones y estadísticas.
- **Layout adaptable y ergonomía**:
  - `enableEdgeToEdge()` con manejo estricto de `WindowInsets` (`safeDrawing` y `navigationBars`).
  - Navegación inferior Material 3 (`NavigationBar`) en pantallas compactas y `NavigationRail` en tablets/plegables, con áreas táctiles garantizadas de mínimo `48.dp x 48.dp`.

### Interacción, Feedback y Movimiento

- Transiciones suaves con `spring()` (< 300ms), aparición escalonada de fichas de catálogo, esqueletos de carga (*shimmer*) durante búsquedas de red, estados vacíos ilustrados con guías claras y *Snackbars* con acción de deshacer al archivar o eliminar de listas.

---

## 3. Decisiones Clave de Producto y Compromisos

- **Decisión 1: Arquitectura de Catálogos Híbrida (APIs Abiertas + TMDB Opcional)**
  - *Enfoque elegido*: Integrar directamente APIs reales públicas sin clave para que los 5 formatos funcionen desde el primer segundo (iTunes Search para Cine y Música, TVMaze para Series y plataformas web, Open Library para Libros, CheapShark + FreeToGame para Videojuegos y tiendas) y habilitar la integración completa con **TMDB v3** cuando `TMDB_API_KEY` esté configurada en el panel de Secrets (aportando proveedores de streaming regionales de JustWatch, carteles HD, calendario de estrenos y tráilers oficiales de YouTube).
  - *Por qué*: Garantiza cero datos ficticios, funcionamiento real inmediato sin fricción y máxima fidelidad tipo JustWatch al añadir la clave gratuita de TMDB.
  - *Alternativas descartadas*: Catálogos estáticos simulados (rompen la promesa de búsqueda real) o bloquear la app hasta configurar múltiples claves de pago.

- **Decisión 2: Persistencia Dual (Firebase Firestore + Backup JSON Portátil)**
  - *Enfoque elegido*: **Firebase Firestore** (base de datos nombrada con reglas de seguridad zero-trust por usuario autenticado con Google Sign-In) como fuente de verdad sincronizada y cacheada offline por el SDK de Firestore, complementada con un exportador/importador **JSON versionado** usando Android Storage Access Framework (`CreateDocument` / `OpenDocument`).
  - *Por qué*: Protege el esfuerzo acumulado del usuario ante cambios de teléfono o reinstalaciones y además entrega propiedad real y portátil de sus datos sin pedir permisos amplios de almacenamiento.
  - *Alternativas descartadas*: Solo almacenamiento local (se pierde al cambiar de dispositivo) o permisos `READ/WRITE_EXTERNAL_STORAGE` (incumplen políticas de Google Play).

- **Decisión 3: Recomendaciones Inteligentes con Firebase AI Logic**
  - *Enfoque elegido*: Motor de recomendaciones impulsado por **Firebase AI Logic (`Firebase.ai`)** con `gemini-4-hydrogen` (`ThinkingLevel.LOW`) y conmutación automática a `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`), devolviendo respuestas en JSON estructurado (`responseSchema`) sin requerir clave de API en el cliente.
  - *Por qué*: Permite recomendaciones cruzadas genuinas entre cine, series, libros, música y videojuegos leyendo incluso las notas personales del usuario ("me encantó la atmósfera cyberpunk y lenta").

- **Decisión 4: Notificaciones Locales de Estrenos y Cumplimiento Play Policy**
  - *Enfoque elegido*: Alertas locales gestionadas con `NotificationManager` + `AlarmManager`/verificación al iniciar y permiso en tiempo de ejecución `POST_NOTIFICATIONS` (Android 13+), acompañadas de un centro de alertas integrado en la app.
  - *Por qué*: Ofrece notificaciones reales y verificables sin requerir servidor push externo (FCM) y manteniendo cumplimiento estricto de permisos mínimos.

---

## 4. Arquitectura Técnica y Estrategia de Datos *(Referencia Técnica)*

### Diagrama de Arquitectura y Componentes

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                     CAPA DE PRESENTACIÓN (Jetpack Compose)                   │
│  ┌────────────┐ ┌────────────┐ ┌─────────────┐ ┌────────────┐ ┌───────────┐ │
│  │  Explorar  │ │ Biblioteca │ │   Detalle   │ │  Estrenos  │ │ Estadíst. │ │
│  │ y Búsqueda │ │  y Listas  │ │  y Tráiler  │ │  y Alertas │ │ IA/Backup │ │
│  └─────┬──────┘ └─────┬──────┘ └──────┬──────┘ └─────┬──────┘ └─────┬─────┘ │
│        └──────────────┴───────────┬───┴──────────────┴──────────────┘       │
│                    Navigation Compose + Adaptive Chrome                      │
└───────────────────────────────────┼──────────────────────────────────────────┘
                                    ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│                 CAPA DE ESTADO (ViewModels + StateFlow)                      │
│   AuthGate ─▶ ExploreVM │ LibraryVM │ DetailVM │ ReleasesVM │ InsightsVM     │
└───────────┬───────────────────────┬──────────────────────────┬───────────────┘
            ▼                       ▼                          ▼
┌─────────────────────┐  ┌──────────────────────┐  ┌───────────────────────────┐
│  CatalogRepository  │  │   UserDataRepository │  │ RecommendationAiService   │
│  (Retrofit/OkHttp)  │  │ (Firestore + SAF)    │  │  (Firebase AI Logic)      │
├─────────────────────┤  ├──────────────────────┤  ├───────────────────────────┤
│ • TMDB (opcional)   │  │ • Firestore DB       │  │ • gemini-4-hydrogen (LOW) │
│ • TVMaze (Series)   │  │   /users/{uid}/...   │  │ • fallback 3.5-flash-lite │
│ • iTunes (Cine/Mus) │  │ • Google Sign-In     │  │ • JSON Schema estricto    │
│ • OpenLibrary (Lib) │  │ • Export/Import JSON │  │ • App Check obligatorio   │
│ • CheapShark/FTG    │  │ • DataStore (tema/   │  └───────────────────────────┘
│ • Caché LRU memoria │  │   país/plataformas)  │
└─────────────────────┘  └──────────────────────┘
```

### Modelo de Datos y Estado

- **MediaItem (Catálogo unificado en memoria)**: Identificador compuesto (`tipo:idExterno`), tipo (`MOVIE`, `SERIES`, `BOOK`, `MUSIC`, `GAME`), título, subtítulo/creador (director, autor, artista, estudio), sinopsis, año, puntuación comunitaria, géneros, URL de portada HD y backdrop, URL de tráiler/avance, lista de `PlatformAvailability` (plataforma, tipo: suscripción/alquiler/compra/gratis, precio opcional, enlace) y metadatos específicos por formato (temporadas/episodios, páginas, pistas, plataformas de juego).
- **Colecciones en Firestore (aisladas por `uid` con reglas zero-trust)**:
  - `users/{uid}/libraryItems/{itemId}`: Copia del elemento guardado, favorito, estado (`WANT`, `IN_PROGRESS`, `COMPLETED`, `DROPPED`), calificación (`0.0..5.0`), prioridad (`LOW`, `MEDIUM`, `HIGH`), *recomendadoPor*, *notaPersonal*, etiquetas *mood*, progreso actual/total, contador de repeticiones, lista de IDs de listas personalizadas, bandera de alerta de estreno y marcas de tiempo del servidor (`createdAt`, `updatedAt`).
  - `users/{uid}/customLists/{listId}`: Nombre de la lista, descripción, icono/color, categoría opcional y timestamps del servidor.
  - `users/{uid}/preferences/profile`: Mis plataformas suscritas, región/país de streaming, tema preferido y preferencias de notificación.
- **Preferencias locales (DataStore)**: Tema visual inmediato al arrancar (evitando parpadeo), última región elegida y filtros activos.
- **Snapshot JSON de Backup**: Estructura versionada (`schemaVersion = 1`, `exportedAt`, `libraryItems`, `customLists`, `preferences`) con validación estricta en la importación y opción de fusión sin duplicados.

### Mapeo de Interacciones y Mutaciones de Estado

| Flujo / Componente | Acción del Usuario | Mutación de Estado / Integración |
| :--- | :--- | :--- |
| **Autenticación** | Tocar *Iniciar sesión con Google* | Credential Manager (`GetSignInWithGoogleOption`) → `FirebaseAuth` → desbloqueo con `key(uid)` y suscripción en tiempo real a Firestore. |
| **Búsqueda y Filtros** | Escribir consulta, cambiar categoría o activar *Solo mis plataformas* | Debounce de 350 ms → consultas concurrentes (`async/await`) con caché LRU → filtrado instantáneo por plataformas activas y actualización de `ExploreUiState`. |
| **Detalle y Tráiler** | Tocar *Ver Tráiler* o *Guardar con Nota* | Abre `Intent.ACTION_VIEW` al tráiler de YouTube / vista previa; el diálogo de nota valida longitud y escribe en Firestore (`Result<Unit>` con rollback/error visible). |
| **Progreso y Rating** | Incrementar episodio/página/horas o asignar estrellas | Actualización optimista y escritura parcial en Firestore con `FieldValue.serverTimestamp()`, recalculando automáticamente estadísticas del panel. |
| **Ruleta Inteligente** | Pulsar *¿Qué disfruto hoy?* | Filtra `libraryItems` pendientes según criterios elegidos y ejecuta selección aleatoria ponderada por prioridad con tarjeta de resultado navegable al detalle. |
| **Recomendaciones IA** | Pulsar *Generar recomendaciones* o elegir un *Mood* | Construye perfil resumido de favoritos/notas → `generateContentStream()` con esquema JSON estricto y timeout dividido (25s + 35s) → tarjetas con acción directa de búsqueda/guardado. |
| **Estrenos y Alertas** | Activar campana en un estreno o probar recordatorio | Solicita `POST_NOTIFICATIONS` (API 33+) si aplica, guarda seguimiento en Firestore y programa/dispara notificación local en el canal de estrenos de `boxMedia`. |
| **Backup JSON** | Pulsar *Exportar* o *Importar JSON* | Lanza `CreateDocument` / `OpenDocument` (SAF), serializa/valida JSON con Moshi y sincroniza en lote seguro hacia Firestore informando conteo restaurado. |

### Estrategia de Pruebas Exhaustivas y Rendimiento

Para cumplir el requisito de calidad y rendimiento profesional antes de entregar la aplicación:
1. **Pruebas de Reglas de Seguridad Firestore**: Suite `firestore.test.js` ejecutada contra el emulador local verificando aislamiento estricto por usuario, denegación sin autenticación y validación de esquemas y tipos.
2. **Pruebas Unitarias y de Rendimiento (JVM + Robolectric `@Config(sdk = [36])`)**:
   - **Benchmark de rendimiento en catálogo masivo**: Validación de tiempos de filtrado, ordenación, cálculo de estadísticas y búsqueda sobre colecciones simuladas de **2.000+ elementos multimedia** asegurando respuestas por debajo de los umbrales de fluidez (< 50 ms por operación de cómputo).
   - **Integridad de Backup/Restore JSON**: Round-trip completo de exportación/importación con notas, caracteres especiales, listas y recuperación ante JSON corrupto.
   - **Motor de Ruleta y Estadísticas**: Precisión de distribución por formato, progreso de series/libros/juegos, racha y estimación de backlog.
   - **Pruebas de Flujos Críticos de UI (Compose + Robolectric)**: Navegación entre pantallas, cambio de modo oscuro/claro, creación de listas con notas de recomendación y estabilidad de estados de error/carga.
3. **Verificación de Compilación**: Compilación limpia (`compile_applet`) y verificación de dependencias optimizadas sin librerías sin uso.
