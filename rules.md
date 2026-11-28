# Reglas de Desarrollo del Proyecto

## Principio de Continuidad Legacy
**TODO** cambio o nueva funcionalidad creada con tecnologías modernas (Jetpack Compose, Hilt, Clean Architecture) **DEBE** respetar la esencia de la app original. El paquete `legacy` y sus layouts XML se borraron el 2026-11-28 tras completar la migración; siguen en el historial de git (commit `cfbbaee`, por ejemplo `git show cfbbaee:app/src/main/res/layout/activity_main_module.xml`).

1. **Comportamiento Idéntico:** La lógica de negocio y el flujo de usuario deben ser casi idénticos a la versión original para no confundir a los usuarios acostumbrados.
2. **Interfaz Basada en el Origen:** El diseño en Compose debe basarse fielmente en los layouts XML originales (`activity_main_module.xml`, etc., en el commit `cfbbaee`), mejorando la estética con Material Design 3 pero manteniendo la estructura y jerarquía visual conocida.
3. **Referencia Obligatoria:** Antes de codificar cualquier vista nueva, es obligatorio analizar su contraparte original (paquete `legacy` en el commit `cfbbaee`).
