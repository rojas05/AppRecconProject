<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_reccon.png" alt="Reccon" width="110">
</p>

<h1 align="center">Reccon</h1>

<p align="center">
  <b>Recolección y contabilidad de café, desde el celular y sin internet.</b>
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.rojasdev.apprecconproject">
    <img src="https://upload.wikimedia.org/wikipedia/commons/7/78/Google_Play_Store_badge_EN.svg" alt="Disponible en Google Play" height="48">
  </a>
</p>

Reccon registra a los recolectores de café, los kilos que recoge cada uno por día y los jornales por actividad,
calcula lo que se debe pagar y genera informes en PDF. Todo queda guardado en el teléfono: funciona en la finca,
sin señal. Nació en el corazón del campo para acercar la tecnología al sector agrario.

## Capturas

<p align="center">
  <img src="docs/screenshots/01-inicio.png" alt="Inicio" width="200">
  &nbsp;
  <img src="docs/screenshots/02-recoleccion.png" alt="Recolección" width="200">
  &nbsp;
  <img src="docs/screenshots/03-agregar-jornal.png" alt="Agregar jornal" width="200">
</p>
<p align="center">
  <img src="docs/screenshots/04-informes.png" alt="Informes" width="200">
  &nbsp;
  <img src="docs/screenshots/05-ajustes.png" alt="Ajustes" width="200">
  &nbsp;
  <img src="docs/screenshots/06-ayuda.png" alt="Ayuda" width="200">
</p>

## Qué hace

| Módulo | Para qué sirve |
| --- | --- |
| **Inicio** | Kilos recolectados hoy, lo pendiente por pagar, precio por kilo vigente y acceso a cada módulo. |
| **Recolección** | Recolectores, kilos por día con o sin alimentación, detalle por persona y pago con comprobante. |
| **Jornales** | Jornales por trabajador y actividad; cada actividad muestra su precio y Reccon calcula el total. |
| **Informes** | Calendario de recolección y jornales, resumen semanal e informes en PDF para compartir. |
| **Ajustes** | Precios por kilo y por jornal con su historial, tema claro u oscuro, ícono de la app y copia de seguridad. |
| **Ayuda** | Soporte por WhatsApp, redes de Reccon y una guía corta de cada módulo. |

Detalles de uso: transiciones suaves entre pantallas (respetan la opción del sistema «Quitar animaciones»), avisos que
se ocultan solos o al deslizarlos hacia un lado, y recordatorio semanal para crear el informe.

## Tecnología

- **Kotlin** y **Jetpack Compose** con Material 3 (la app viene de vistas XML; el paquete `legacy` guarda el
  comportamiento original que la nueva interfaz respeta).
- **Arquitectura limpia** por capas: `domain` (modelos y reglas), `data` (Room, exportación) y `ui` (pantallas y
  ViewModels).
- **Hilt** para inyección de dependencias, **Room** como base de datos local y **Navigation Compose** con rutas tipadas
  (Kotlin Serialization).
- **iText** para los PDF, **Firebase** (Analytics, Crashlytics, Messaging) y **AdMob** con el consentimiento de UMP.
- `minSdk 23` · `targetSdk 36`.

## Compilar

Requiere Android Studio reciente y JDK 17 o superior.

```bash
./gradlew :app:assembleDebug     # APK de depuración
./gradlew :app:testDebugUnitTest # pruebas unitarias
```

## Documentación

- [`docs/producto`](docs/producto/README.md): qué hace Reccon, identidad, diseños y plan.
- [`docs/plans`](docs/plans): planes de la modernización.
