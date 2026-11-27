# 🚀 Hoja de Ruta: Gran actualización de Reccon (v2.0)

Plan para llevar la app al día y publicar una actualización mayor en Google Play.
Estado revisado el **2026-11-24** contra el código de la rama `Develop` y las fuentes oficiales citadas al final.
**Actualizado el 2026-11-27** contra la rama `feat/cafetal-vueltiao-ui`: lo tachado está hecho y verificado en el código; lo que sigue abierto se resume en «Pendientes» al final.
**Objetivo de interfaz:** 100% Jetpack Compose. La interfaz XML (`legacy/`, layouts, adapters) se abandona; solo se toma como referencia de comportamiento y jerarquía (`rules.md`). No se invierte en arreglar pantallas XML.
**Fuera de alcance:** el diseño visual se trata en una fase posterior (ver `2026-08-04-professional-ui.md`).

---

## 0. Bloqueantes para publicar (van primero)

- [x] ~~**targetSdk 34 → 36.**~~ Desde el 31-ago-2026, Google Play exige API 36 para apps nuevas y actualizaciones. *Hecho 2026-11-24 en `app/build.gradle`.*
- [x] ~~**Firma de release real.**~~ `release` ya no se firma con `signingConfigs.debug`; lee la clave de subida desde `keystore.properties` (ignorado por git, formato documentado en `app/build.gradle`). Sin ese archivo la release sale sin firmar. *Hecho 2026-11-24.*
    - [ ] Pendiente del dueño de la cuenta: crear `keystore.properties` apuntando a la **clave de subida actual** de la app publicada (no generar una nueva: Play rechaza actualizaciones firmadas con otra clave).
- [x] ~~**Credencial en el repo.**~~ Se quitó el repositorio Maven de Monedata (usuario/contraseña) de `settings.gradle`. Parece la credencial pública que Monedata entrega a sus publishers, pero sigue en el historial de git. *Hecho 2026-11-24.*
- [x] ~~**Eliminar Monedata SDK**~~ (`io.monedata:android-sdk` 1.7.2) de `app/build.gradle` y del catálogo. No tenía usos en el código. Era un riesgo de política de Play y contradecía el "Datos 100% Privados" de la web. *Hecho 2026-11-24.*
- [ ] **Política de privacidad y formulario Data safety** acordes a AdMob, UMP y Firebase (Crashlytics, Analytics, Messaging).
- [x] ~~**Versión:**~~ `versionCode` 7 → 8, `versionName` "1.3" → "2.0". *Hecho 2026-11-24.*
- [ ] Publicar como AAB por prueba interna → cerrada → producción.
- [x] ~~⚠️ **Regresión funcional en `Develop`:** ninguna pantalla Compose abre las Activities legacy, así que las funciones que solo existen en XML (PDF, jornales, editar/cancelar recolecciones, ayuda) **no son accesibles hoy**. La v2.0 no se publica hasta cerrar la paridad de la sección 4.~~ Todas esas funciones existen ahora en Compose (ver sección 4). *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*

## 1. Toolchain (verificado)

| Herramienta | Versión actual | Estado |
|---|---|---|
| Android Gradle Plugin | 9.2.1 | ✅ Kotlin integrado (built-in Kotlin); no se aplica `kotlin-android` |
| Gradle | 9.6.0 | ✅ |
| Kotlin | 2.4.21 | ✅ |
| KSP | 2.3.9 | ✅ Room y Hilt ya usan KSP (kapt eliminado) |
| Hilt | 2.60.1 | ✅ |
| compileSdk / targetSdk / minSdk | 37 / 36 / 23 | ✅ target subido a 36 (sección 0) |
| Compose BOM | 2026.09.00 | ✅ el más nuevo que conserva minSdk 23 (2026.11.x exige minSdk 24) |
| Navigation Compose | 2.9.8 | ✅ rutas type-safe |
| Room | 2.8.4 | ✅ (ver sección 3) |
| Firebase BOM | 34.15.0 | ✅ |
| Java / JVM target | 17 | ✅ |

- [x] Version Catalog (`gradle/libs.versions.toml`).
- [x] Migración de kapt a KSP.
- [x] ~~**Limpiar restos de kapt:** `kapt.jvm.args` y los `--add-opens` de `gradle.properties`; alias `kotlin-kapt` y `kotlin-android` del catálogo (incompatibles con built-in Kotlin).~~ *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~Mover `hilt-navigation-compose` (versión fija `1.2.0`) al catálogo con `version.ref`.~~ *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**minSdk se mantiene en 23 (Android 6)**: es el mínimo de las librerías AndroidX actuales y conserva los teléfonos viejos del campo.~~ Sigue en 23.
- [x] ~~Verificar builds.~~ Con los cambios de la sección 0, `./gradlew assembleDebug assembleRelease` compila sin errores (2026-11-24, JDK 25): APK debug de 33 MB y release con R8, sin firmar, de 7,4 MB.
- [x] ~~Repetir ambas builds después de cada paso; probar la app en un dispositivo o emulador con Android 16.~~ Build + 165 tests en cada entrega; probada en el emulador `reccon_api36` (Android 16).

## 2. Compatibilidad con Android 15 y 16 (targetSdk 36)

- [x] ~~**Edge-to-edge obligatorio.** Con target 36 no existe opt-out. Las pantallas Compose ya llaman `enableEdgeToEdge()`. Las Activities legacy XML no se arreglan: se abandonan y se reemplazan por Compose (sección 4).~~ `AppActivity` llama `enableEdgeToEdge()` y las pantallas respetan los insets. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [ ] **Orientación en pantallas grandes.** *(Falta: probar rotación y tablet en el emulador; el manifest ya no fija `screenOrientation` y el estado vive en ViewModel / `rememberSaveable`.)* Con target 36, `screenOrientation="portrait"` se ignora en pantallas ≥ 600dp (tablets, plegables, Chromebooks); con target 37 ya no hay opt-out. Las pantallas no deben perder estado al rotar (estado en ViewModel / `rememberSaveable`). El layout adaptable entra en la fase de diseño.
- [x] ~~**Back predictivo.** El manifest ya tiene `enableOnBackInvokedCallback="true"`. Los 6 archivos legacy que sobrescriben `onBackPressed` (deprecado) desaparecen con la migración; en Compose usar `BackHandler` solo donde haga falta.~~ La navegación Compose no necesitó `BackHandler`; los `onBackPressed` quedan solo en `legacy` (se van al borrarlo). *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**Alarmas exactas.** `MainActivity` abre los ajustes de "alarmas exactas" en cada arranque si no hay permiso (Android 14+ lo niega por defecto). Un recordatorio diario no necesita exactitud: usar una alarma inexacta (`setAndAllowWhileIdle`/`setInexactRepeating`) y quitar `SCHEDULE_EXACT_ALARM`.~~ Recordatorio del sábado 8:00 con `setAndAllowWhileIdle`, sin `SCHEDULE_EXACT_ALARM`. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**Almacenamiento.**~~ PDF/Excel se guardan con Storage Access Framework (`CreateDocument`) y se comparten con el `FileProvider`; se quitó `requestLegacyExternalStorage` del manifest (no queda código que use almacenamiento externo). *Hecho 2026-11-26.*
- [ ] **Páginas de 16 KB.** Obligatorio para apps con target ≥ 35 que tengan librerías nativas (fecha oficial: 1-feb-2027). Revisar el AAB con APK Analyzer / Play Console (AdMob, Firebase).
- [x] `POST_NOTIFICATIONS` ya se solicita (Android 13+).

## 3. Librerías

| Hoy | Decisión |
|---|---|
| iTextG 5.5.10 (abandonada, licencia AGPL) | ✅ Informes y comprobantes nuevos usan `PdfDocument` nativo. La dependencia sigue solo por `legacy`: se quita al borrarlo. |
| Room 2.8.4 | Mantener 2.x en esta release. Room 3 (estable desde jul-2026) es prácticamente una librería nueva (otro paquete y API); evaluarla después. |
| Navigation 2.9.8 con rutas `String` | ✅ Hecho: rutas `@Serializable`. Migrar a rutas type-safe (`@Serializable`, Navigation 2.8+); suma el plugin `kotlinx-serialization`. Navigation 3 (estable, 1.2.x) es la alternativa a futuro; con 6 pantallas no compensa ahora. |
| `play-services-ads` 25.4.0 + UMP 4.0.0 | Mantener; verificar el flujo de consentimiento antes de mostrar anuncios. |
| Firebase (Crashlytics, Analytics, Messaging) | Mantener. |
| `appcompat`, `material` (Views), `constraintlayout`, `viewBinding` | Eliminar al terminar de borrar `legacy`. |
| Monedata | Eliminar (sección 0). |
| Excel | ✅ Escritor XLSX propio (sección 6). |
| Tests | Reglas de negocio probadas como funciones puras (165 tests). `kotlinx-coroutines-test` no hizo falta todavía; sumarlo si se prueban ViewModels. |

- [x] ~~**Fechas con `java.time`.** Hoy hay 39 usos de `SimpleDateFormat` y las fechas viajan como `String`. Activar *core library desugaring* (necesario con minSdk 23) y usar `LocalDate`/`DayOfWeek`. El formato `yyyy-MM-dd` guardado en la base **no cambia**.~~ Desugaring activo; 0 `SimpleDateFormat` fuera de `legacy`. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*

## 4. Arquitectura y datos

- [x] Hilt configurado (`DatabaseModule`, `RepositoryModule`, `@AndroidEntryPoint`, `@HiltViewModel`).
- [x] Repositorios y algunos casos de uso (`GetAnalyticsDataUseCase`, `GetCollectorsUseCase`, `GetCollectorsWithTotalUseCase`).
- [x] 5 de 6 ViewModels exponen `StateFlow`; sin `LiveData` en el código.
- [x] ~~**Modelos de dominio y mappers.** Los repositorios y la UI usan directamente las entidades Room del paquete `legacy` (`SettingEntity`, `RecolectoresEntity`).~~ `domain/model` + mappers; la UI no toca entidades Room. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**DAOs con `Flow`.** 0 de 4 DAOs exponen `Flow`; con `suspend` la UI no se actualiza sola tras insertar o editar.~~ Los 4 DAOs exponen `Flow`. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**`collectAsStateWithLifecycle()`** en las pantallas (hoy 0 usos).~~ 13 pantallas. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**Base de datos segura.** Versión actual v2 con `MIGRATION_1_2`. Activar `exportSchema = true` y escribir un test de migración.~~ `exportSchema = true` (`app/schemas`) y `MigrationTest` en androidTest; el esquema sigue en v2 sin cambios. Todo cambio de esquema futuro (adelantos) va con migración v2 → v3 y **sin perder datos** (la rama `Develop-Module-Exel` bajaba a v1 y borraba los jornales).
- [x] ~~**Una sola Activity.** `MainActivity` lanza `ComposeMainActivity` sin `finish()`: al volver atrás queda una pantalla vacía. Unificar en una Activity con la Splash Screen API (`androidx.core:core-splashscreen`) y mover allí permisos y alarma.~~ `AppActivity` con splash, permisos y alarma; `.MainActivity` queda como alias para no romper los accesos directos. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**Paridad funcional legacy → Compose** (comportamiento idéntico, regla de `rules.md`):~~ *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
    - [x] ~~Informes PDF semanal, mensual y anual (`legacy/pdf`).~~ PDF y Excel, con visor dentro de la app.
    - [x] ~~Editar y cancelar recolecciones; actualizar nombre y eliminar recolector.~~
    - [x] ~~Registrar, editar y cancelar jornales.~~
    - [x] ~~Diálogos de bienvenida, asistente, ayuda y apoyo.~~ Bienvenida con precios obligatorios y pantalla Ayuda y soporte.
    - [x] ~~Banner de AdMob.~~ Después del consentimiento (UMP).
    - [x] ~~Notificaciones (alarma diaria y FCM con apertura de URL).~~ El recordatorio abre el calendario Compose; el servicio FCM sigue en `legacy/notification` y se mueve al borrar `legacy`.
- [ ] **Borrar `legacy`**, layouts XML y adapters cuando haya paridad. *(Falta. La paridad ya está: quedan 7 Activities legacy declaradas en el manifest, 83 archivos y 38 layouts que nadie abre. Antes hay que mover `recconApp`, `AlarmNotifications` y `CloudMessagingService` fuera de `legacy`.)* Los 17 `CoroutineScope(Dispatchers.IO).launch` sueltos (sin cancelación) desaparecen con ese código.
- ❌ **Modularización:** no ahora. Un solo módulo alcanza para el tamaño de la app.

## 5. Kotlin moderno para el refactor (Kotlin 2.4)

- [x] ~~**Explicit backing fields (estable en 2.4)** en lugar del par `_uiState` / `uiState` de los ViewModels:~~ Ya no queda ningún par `_uiState`/`uiState`: los ViewModels exponen `combine(...).stateIn(...)`, así que no hizo falta.
    ```kotlin
    val uiState: StateFlow<MainUiState>
        field = MutableStateFlow(MainUiState())
    ```
- [x] ~~**`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`** para exponer los `Flow` de Room como estado.~~ *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**`sealed interface`** para estados de UI y eventos únicos (cargando / contenido / error), y `data object` para casos sin datos.~~ *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- [x] ~~**`java.time` + desugaring** (sección 3) en vez de `SimpleDateFormat` y de comparar nombres de días en español (frágil ante el locale).~~ *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
- ❌ ~~**Context parameters (estables en 2.4):** usar solo si simplifican algo puntual; Hilt ya resuelve la inyección.~~ No hizo falta.
- [x] ~~**Tests** de los cálculos de negocio (totales de kilos, pagos con y sin alimentación) y del test de migración de Room. Hoy solo existen los 2 tests de ejemplo.~~ 165 tests unitarios en 24 archivos + `MigrationTest`. *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*

## 6. Paridad con la web ([reccon-web.vercel.app](https://reccon-web.vercel.app/))
- [x] ~~**Exportar reporte a Excel (.xlsx):** la web promete "Reportes en Excel"; hoy la app solo genera PDF. Exponer la exportación desde Compose (`ReportsScreen` y el botón "Exportar" de `AnalyticsScreen`).~~ Se eligió el escritor XLSX liviano propio (`data/export/XlsxWriter.kt`, sin Apache POI, minSdk 23 intacto). *Hecho en `feat/cafetal-vueltiao-ui` (2026-11-27).*
    - **Base existente:** rama `origin/Develop-Module-Exel` (`pdf/ExcelGenerator.kt`, `pdf/ExcelReportUseCase.kt`, `data/dataModel/ExcelCollectorReportData.kt`, query `RecolectoresDao.getWeekExel`). Portar la lógica, **no mergear la rama**: elimina el módulo de jornales (`WorkEntity`, `WorkDao`) y baja la base de datos de v2 a v1, lo que rompe a los usuarios actuales.
    - **Formato a respetar:** hoja "Informe Semanal" con título "REPORTE SEMANAL de {inicio} al {fin}", columnas No., Nombre, Lunes…Sábado, Total KG, Precio por KG, Total a pagar, fila "TOTAL GENERAL" y fila "Procesado en: {fecha}".
    - **Arquitectura:** caso de uso en `domain/usecase`, datos vía repositorio, guardado con Storage Access Framework (`CreateDocument`) y opción de compartir por `FileProvider`.
    - ~~**Decisión pendiente:**~~ **Decidido: escritor propio.** Apache POI 5.x (lo que usa la rama; exige subir `minSdk` de 23 a 26 y suma varios MB al APK) o un escritor XLSX liviano sin dependencias.

- [ ] **Adaptar la web a la identidad de la app** (pedido del usuario, 2026-11-24): la web usa el verde `#2D8B4E` como principal y la app el rojo `#A60E18`. Una vez aprobada la dirección del tablero de identidad (https://claude.ai/artifact/AAXeAg7QQCXUDZ6tLAvj11), alinear colores, tipografía, logo vectorial limpio (el SVG actual pesa 1 MB y tiene el círculo cortado) y favicon. Falta saber dónde está el repo de la web.

## Orden sugerido

1. Sección 0 (bloqueantes) + limpieza de toolchain → release técnica que ya se puede publicar.
2. Sección 2 (comportamientos de Android 16) mientras conviven legacy y Compose.
3. Sección 4 (datos con `Flow`, migraciones seguras, una sola Activity) y la paridad funcional pantalla por pantalla.
4. Secciones 3, 5 y 6 dentro de cada pantalla que se migra.
5. Borrar `legacy` y las dependencias de Views.

## Pendientes (al 2026-11-27)

**Del dueño de la cuenta (para publicar):**
1. `keystore.properties` con la clave de subida actual (sección 0).
2. Política de privacidad y formulario Data safety (sección 0).
3. Publicar el AAB: prueba interna → cerrada → producción (sección 0).
4. Decisiones: botón «Borrar todos los datos», nombre de la finca en los informes, texto «hoy · $ por pagar» del encabezado de Recolección.
5. Abrir un informe Excel en Excel de escritorio para confirmarlo.
6. Ubicación del repo de la web para alinearla con la identidad (sección 6).

**Técnicos:**
7. Borrar `legacy` y las dependencias de Views (sección 4 y 3).
8. Revisar páginas de 16 KB en el AAB antes del 1-feb-2027 (sección 2).
9. Probar rotación, tablet, tema oscuro y apertura de notificaciones en el emulador (sección 2).

## Fuentes (consultadas el 2026-11-24)
- [Target API level requirements — Play Console Help](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Android 16 behavior changes](https://developer.android.com/about/versions/16/behavior-changes-16)
- [Orientation and resizability changes in Android 16](https://android-developers.googleblog.com/2025/01/orientation-and-resizability-changes-in-android-16.html)
- [Support 16 KB page sizes](https://developer.android.com/16kb-page-size)
- [AGP 9.0 release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes) · [Migrate to built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin)
- [What's new in Kotlin 2.4.0](https://kotlinlang.org/docs/whatsnew24.html) · [Kotlin 2.4.20](https://kotlinlang.org/docs/whatsnew2420.html)
- [Navigation 3 releases](https://developer.android.com/jetpack/androidx/releases/navigation3) · [Room 3.0 releases](https://developer.android.com/jetpack/androidx/releases/room3)
- [Compose BOM](https://developer.android.com/develop/ui/compose/bom)
