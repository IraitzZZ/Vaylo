# Vaylo

**Una app Android en desarrollo para quienes ruedan en grupo.**

Vaylo nace para ayudar a los motoristas a seguir en contacto con su grupo
cuando falta cobertura móvil. El objetivo es que móviles cercanos
puedan comunicarse por voz sin depender de un servidor central propio.

[Estado del proyecto](#estado-del-proyecto) · [Descarga](#descarga) · [Funciones previstas](#funciones-previstas)

## Descarga

**La descarga aún no está disponible.** Todavía no hay un APK compilado y
verificado para distribuir.

Cuando haya una versión instalable verificada, el APK se publicará en
[GitHub Releases](https://github.com/IraitzZZ/Vaylo/releases), junto con los
requisitos y las notas de la versión. Podrás descargarlo desde los archivos
adjuntos de la publicación, abrirlo en el móvil y seguir las indicaciones
de Android. El prototipo está pensado para Android 13 o posterior.

## Estado del proyecto

La app está en **fase de prototipo visual**. En el código ya están la
navegación y las pantallas de Grupo, Rutas, Avisos y Moto. Sus contenidos
describen funciones previstas. La comunicación entre móviles, el alcance
en carretera, la compatibilidad con intercomunicadores y la retransmisión
entre móviles siguen pendientes de validación.

## Funciones previstas

| Área | Qué queremos incorporar |
| --- | --- |
| **Grupo** | Voz entre móviles cercanos, estado del grupo, reagrupamiento y solicitudes de ayuda. |
| **Rutas** | Recorridos guardados, descarga para consultarlos sin conexión y ubicación compartida. |
| **Avisos** | Compartir peligros en carretera y consultar incidencias del recorrido. |
| **Moto** | Historial de mantenimiento y recordatorios por fecha o kilometraje. |

## Desarrollo

Abre el proyecto en Android Studio con JDK 17 y el SDK de Android 36.
El módulo `app` usa Kotlin y Jetpack Compose con Material 3. El siguiente comando
genera una compilación de depuración desde PowerShell.

```powershell
.\gradlew.bat :app:assembleDebug
```

La licencia del proyecto está pendiente de elección.
