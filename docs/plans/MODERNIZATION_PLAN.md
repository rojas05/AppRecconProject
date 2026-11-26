# 🚀 Hoja de Ruta: Gran actualización de Reccon (v2.0)

Plan para llevar la app al día y publicar una actualización mayor en Google Play.
Estado revisado el **2026-11-24** contra el código de la rama `Develop` y las fuentes oficiales citadas al final.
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
- [ ] ⚠️ **Regresión funcional en `Develop`:** ninguna pantalla Compose abre las Activities legacy, así que las funciones que solo existen en XML (PDF, jornales, editar/cancelar recolecciones, ayuda) **no son accesibles hoy**. La v2.0 no se publica hasta cerrar la paridad de la sección 4.

## 1. Toolchain (verificado)

| Herramienta | Versión actual | Estado |
|---|---|---|
| Android Gradle Plugin | 9.2.1 | ✅ Kotlin integrado (built-in Kotlin); no se aplica `kotlin-android` |
| Gradle | 9.6.0 | ✅ |
| Kotlin | 2.4.0 | ⬆️ subir a 2.4.20 |
| KSP | 2.3.9 | ✅ Room y Hilt ya usan KSP (kapt eliminado) |
| Hilt | 2.60.1 | ✅ |
| compileSdk / targetSdk / minSdk | 37 / 36 / 23 | ✅ target subido a 36 (sección 0) |
| Compose BOM | 2026.06.00 | ⬆️ subir al último estable |
| Navigation Compose | 2.9.8 | ✅ (ver sección 3) |
| Room | 2.8.4 | ✅ (ver sección 3) |
| Firebase BOM | 34.15.0 | ✅ |
| Java / JVM target | 17 | ✅ |

- [x] Version Catalog (`gradle/libs.versions.toml`).
- [x] Migración de kapt a KSP.
- [ ] **Limpiar restos de kapt:** `kapt.jvm.args` y los `--add-opens` de `gradle.properties`; alias `kotlin-kapt` y `kotlin-android` del catálogo (incompatibles con built-in Kotlin).
- [ ] Mover `hilt-navigation-compose` (versión fija `1.2.0`) al catálogo con `version.ref`.
- [ ] **minSdk se mantiene en 23 (Android 6)**: es el mínimo de las librerías AndroidX actuales y conserva los teléfonos viejos del campo.
- [x] ~~Verificar builds.~~ Con los cambios de la sección 0, `./gradlew assembleDebug assembleRelease` compila sin errores (2026-11-24, JDK 25): APK debug de 33 MB y release con R8, sin firmar, de 7,4 MB.
- [ ] Repetir ambas builds después de cada paso; probar la app en un dispositivo o emulador con Android 16.

## 2. Compatibilidad con Android 15 y 16 (targetSdk 36)

- [ ] **Edge-to-edge obligatorio.** Con target 36 no existe opt-out. Las pantallas Compose ya llaman `enableEdgeToEdge()`. Las Activities legacy XML no se arreglan: se abandonan y se reemplazan por Compose (sección 4).
- [ ] **Orientación en pantallas grandes.** Con target 36, `screenOrientation="portrait"` se ignora en pantallas ≥ 600dp (tablets, plegables, Chromebooks); con target 37 ya no hay opt-out. Las pantallas no deben perder estado al rotar (estado en ViewModel / `rememberSaveable`). El layout adaptable entra en la fase de diseño.
- [ ] **Back predictivo.** El manifest ya tiene `enableOnBackInvokedCallback="true"`. Los 6 archivos legacy que sobrescriben `onBackPressed` (deprecado) desaparecen con la migración; en Compose usar `BackHandler` solo donde haga falta.
- [ ] **Alarmas exactas.** `MainActivity` abre los ajustes de "alarmas exactas" en cada arranque si no hay permiso (Android 14+ lo niega por defecto). Un recordatorio diario no necesita exactitud: usar una alarma inexacta (`setAndAllowWhileIdle`/`setInexactRepeating`) y quitar `SCHEDULE_EXACT_ALARM`.
- [x] ~~**Almacenamiento.**~~ PDF/Excel se guardan con Storage Access Framework (`CreateDocument`) y se comparten con el `FileProvider`; se quitó `requestLegacyExternalStorage` del manifest (no queda código que use almacenamiento externo). *Hecho 2026-11-26.*
- [ ] **Páginas de 16 KB.** Obligatorio para apps con target ≥ 35 que tengan librerías nativas (fecha oficial: 1-feb-2027). Revisar el AAB con APK Analyzer / Play Console (AdMob, Firebase).
- [x] `POST_NOTIFICATIONS` ya se solicita (Android 13+).

## 3. Librerías

| Hoy | Decisión |
|---|---|
| iTextG 5.5.10 (abandonada, licencia AGPL) | Reemplazar por `android.graphics.pdf.PdfDocument` nativo: sin dependencia y sin AGPL. |
| Room 2.8.4 | Mantener 2.x en esta release. Room 3 (estable desde jul-2026) es prácticamente una librería nueva (otro paquete y API); evaluarla después. |
| Navigation 2.9.8 con rutas `String` | Migrar a rutas type-safe (`@Serializable`, Navigation 2.8+); suma el plugin `kotlinx-serialization`. Navigation 3 (estable, 1.2.x) es la alternativa a futuro; con 6 pantallas no compensa ahora. |
| `play-services-ads` 25.4.0 + UMP 4.0.0 | Mantener; verificar el flujo de consentimiento antes de mostrar anuncios. |
| Firebase (Crashlytics, Analytics, Messaging) | Mantener. |
| `appcompat`, `material` (Views), `constraintlayout`, `viewBinding` | Eliminar al terminar de borrar `legacy`. |
| Monedata | Eliminar (sección 0). |
| Excel | Ver sección 6. |
| Tests | Agregar `kotlinx-coroutines-test` para probar casos de uso y ViewModels. |

- [ ] **Fechas con `java.time`.** Hoy hay 39 usos de `SimpleDateFormat` y las fechas viajan como `String`. Activar *core library desugaring* (necesario con minSdk 23) y usar `LocalDate`/`DayOfWeek`. El formato `yyyy-MM-dd` guardado en la base **no cambia**.

## 4. Arquitectura y datos

- [x] Hilt configurado (`DatabaseModule`, `RepositoryModule`, `@AndroidEntryPoint`, `@HiltViewModel`).
- [x] Repositorios y algunos casos de uso (`GetAnalyticsDataUseCase`, `GetCollectorsUseCase`, `GetCollectorsWithTotalUseCase`).
- [x] 5 de 6 ViewModels exponen `StateFlow`; sin `LiveData` en el código.
- [ ] **Modelos de dominio y mappers.** Los repositorios y la UI usan directamente las entidades Room del paquete `legacy` (`SettingEntity`, `RecolectoresEntity`).
- [ ] **DAOs con `Flow`.** 0 de 4 DAOs exponen `Flow`; con `suspend` la UI no se actualiza sola tras insertar o editar.
- [ ] **`collectAsStateWithLifecycle()`** en las pantallas (hoy 0 usos).
- [ ] **Base de datos segura.** Versión actual v2 con `MIGRATION_1_2`. Activar `exportSchema = true` y escribir un test de migración. Todo cambio de esquema (adelantos, Excel) va con migración v2 → v3 y **sin perder datos** (la rama `Develop-Module-Exel` bajaba a v1 y borraba los jornales).
- [ ] **Una sola Activity.** `MainActivity` lanza `ComposeMainActivity` sin `finish()`: al volver atrás queda una pantalla vacía. Unificar en una Activity con la Splash Screen API (`androidx.core:core-splashscreen`) y mover allí permisos y alarma.
- [ ] **Paridad funcional legacy → Compose** (comportamiento idéntico, regla de `rules.md`):
    - [ ] Informes PDF semanal, mensual y anual (`legacy/pdf`).
    - [ ] Editar y cancelar recolecciones; actualizar nombre y eliminar recolector.
    - [ ] Registrar, editar y cancelar jornales.
    - [ ] Diálogos de bienvenida, asistente, ayuda y apoyo.
    - [ ] Banner de AdMob.
    - [ ] Notificaciones (alarma diaria y FCM con apertura de URL).
- [ ] **Borrar `legacy`**, layouts XML y adapters cuando haya paridad. Los 17 `CoroutineScope(Dispatchers.IO).launch` sueltos (sin cancelación) desaparecen con ese código.
- ❌ **Modularización:** no ahora. Un solo módulo alcanza para el tamaño de la app.

## 5. Kotlin moderno para el refactor (Kotlin 2.4)

- [ ] **Explicit backing fields (estable en 2.4)** en lugar del par `_uiState` / `uiState` de los ViewModels:
    ```kotlin
    val uiState: StateFlow<MainUiState>
        field = MutableStateFlow(MainUiState())
    ```
- [ ] **`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`** para exponer los `Flow` de Room como estado.
- [ ] **`sealed interface`** para estados de UI y eventos únicos (cargando / contenido / error), y `data object` para casos sin datos.
- [ ] **`java.time` + desugaring** (sección 3) en vez de `SimpleDateFormat` y de comparar nombres de días en español (frágil ante el locale).
- [ ] **Context parameters (estables en 2.4):** usar solo si simplifican algo puntual; Hilt ya resuelve la inyección.
- [ ] **Tests** de los cálculos de negocio (totales de kilos, pagos con y sin alimentación) y del test de migración de Room. Hoy solo existen los 2 tests de ejemplo.

## 6. Paridad con la web ([reccon-web.vercel.app](https://reccon-web.vercel.app/))
- [ ] **Exportar reporte a Excel (.xlsx):** la web promete "Reportes en Excel"; hoy la app solo genera PDF. Exponer la exportación desde Compose (`ReportsScreen` y el botón "Exportar" de `AnalyticsScreen`).
    - **Base existente:** rama `origin/Develop-Module-Exel` (`pdf/ExcelGenerator.kt`, `pdf/ExcelReportUseCase.kt`, `data/dataModel/ExcelCollectorReportData.kt`, query `RecolectoresDao.getWeekExel`). Portar la lógica, **no mergear la rama**: elimina el módulo de jornales (`WorkEntity`, `WorkDao`) y baja la base de datos de v2 a v1, lo que rompe a los usuarios actuales.
    - **Formato a respetar:** hoja "Informe Semanal" con título "REPORTE SEMANAL de {inicio} al {fin}", columnas No., Nombre, Lunes…Sábado, Total KG, Precio por KG, Total a pagar, fila "TOTAL GENERAL" y fila "Procesado en: {fecha}".
    - **Arquitectura:** caso de uso en `domain/usecase`, datos vía repositorio, guardado con Storage Access Framework (`CreateDocument`) y opción de compartir por `FileProvider`.
    - **Decisión pendiente:** Apache POI 5.x (lo que usa la rama; exige subir `minSdk` de 23 a 26 y suma varios MB al APK) o un escritor XLSX liviano sin dependencias.

- [ ] **Adaptar la web a la identidad de la app** (pedido del usuario, 2026-11-24): la web usa el verde `#2D8B4E` como principal y la app el rojo `#A60E18`. Una vez aprobada la dirección del tablero de identidad (https://claude.ai/artifact/AAXeAg7QQCXUDZ6tLAvj11), alinear colores, tipografía, logo vectorial limpio (el SVG actual pesa 1 MB y tiene el círculo cortado) y favicon. Falta saber dónde está el repo de la web.

## Orden sugerido

1. Sección 0 (bloqueantes) + limpieza de toolchain → release técnica que ya se puede publicar.
2. Sección 2 (comportamientos de Android 16) mientras conviven legacy y Compose.
3. Sección 4 (datos con `Flow`, migraciones seguras, una sola Activity) y la paridad funcional pantalla por pantalla.
4. Secciones 3, 5 y 6 dentro de cada pantalla que se migra.
5. Borrar `legacy` y las dependencias de Views.

## Fuentes (consultadas el 2026-11-24)
- [Target API level requirements — Play Console Help](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Android 16 behavior changes](https://developer.android.com/about/versions/16/behavior-changes-16)
- [Orientation and resizability changes in Android 16](https://android-developers.googleblog.com/2025/01/orientation-and-resizability-changes-in-android-16.html)
- [Support 16 KB page sizes](https://developer.android.com/16kb-page-size)
- [AGP 9.0 release notes](https://developer.android.com/build/releases/agp-9-0-0-release-notes) · [Migrate to built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin)
- [What's new in Kotlin 2.4.0](https://kotlinlang.org/docs/whatsnew24.html) · [Kotlin 2.4.20](https://kotlinlang.org/docs/whatsnew2420.html)
- [Navigation 3 releases](https://developer.android.com/jetpack/androidx/releases/navigation3) · [Room 3.0 releases](https://developer.android.com/jetpack/androidx/releases/room3)
- [Compose BOM](https://developer.android.com/develop/ui/compose/bom)
