# Vaylo

![Vaylo. Un grupo de motoristas en un mirador de montaña.](web/assets/vaylo-compartir-v2.jpg)

**Vaylo es una app Android para organizar salidas en moto y mantener el contacto entre móviles cercanos cuando falta cobertura móvil.** Reúne el grupo, los avisos de carretera, los itinerarios y el mantenimiento de la moto en una sola aplicación.

[**Descargar APK de prueba**](https://github.com/IraitzZZ/Vaylo/raw/refs/heads/main/downloads/Vaylo-debug.apk) · [Web del proyecto](https://iraitzzz.github.io/Vaylo/) · [Reportar un problema](https://github.com/IraitzZZ/Vaylo/issues)

**Versión de prueba 0.2.0** · Android 13 o posterior · Kotlin y Jetpack Compose

## Primeros pasos

1. **Instala el APK** en un móvil con Android 13 o posterior. Aparece como **Vaylo Pruebas**. Si ya tienes instalada esa misma variante, abre el APK para actualizarla.
2. **Crea un grupo** desde **Grupo → Crear grupo**. En el segundo móvil, pulsa **Unirse a un grupo** y escanea el QR o introduce el código de ocho caracteres.
3. **Prueba un mensaje en parado.** Mantén Wi-Fi y Bluetooth activos, concede los permisos de dispositivos cercanos y espera a que el otro móvil aparezca conectado. El modo por QR requiere Servicios de Google Play.

Puedes guardar itinerarios y consultar el garaje desde el primer móvil. Para comprobar los enlaces y los avisos compartidos, usa dos móviles con la misma versión. [Guía de pruebas](docs/pruebas.md)

## Qué puedes hacer

| Apartado | Funciones |
| --- | --- |
| **Grupo** | Crear grupos por QR o código, enviar mensajes, ver los enlaces observados, guardar mensajes pendientes y probar la voz continua. |
| **Carretera** | Compartir avisos que caducan, filtrar por tramo y sentido, registrar cobertura móvil y revisar posibles impactos detectados por el sensor. |
| **Rutas** | Guardar itinerarios, marcar paradas, proponer encuentros, compartir rutas, votar desvíos y exportar un diario de viaje con fotos. |
| **Garaje** | Registrar vehículos, consumos y revisiones, consultar recordatorios, exportar el historial y leer códigos OBD-II con un adaptador compatible. |
| **Sesión** | Revisar permisos y participantes, registrar una llegada, pedir ayuda al grupo con ubicación opcional y borrar los mensajes locales. |

### Imágenes del proyecto

| Grupo | Rutas | Garaje |
| :---: | :---: | :---: |
| <img src="web/assets/roadmap-grupo.webp" alt="Motoristas reunidos durante una salida" width="270"> | <img src="web/assets/roadmap-rutas.webp" alt="Carretera de montaña que inspira la planificación de rutas" width="270"> | <img src="web/assets/roadmap-garaje.webp" alt="Mantenimiento de una moto en el garaje" width="270"> |

La versión 0.2.0 incorpora navegación flotante en vertical y lateral en pantallas anchas, transiciones entre pestañas y apariencia clara u oscura según el sistema.

## Estado y alcance

Vaylo está en **fase de prototipo**. El proyecto ha comprobado en móviles físicos el texto por Wi-Fi Direct, la conexión por invitación QR y la retransmisión de texto entre vecinos de la malla. La voz continua sigue siendo experimental. Quedan por medir su alcance, latencia y consumo, y por comprobar la voz con varios saltos y con intercomunicadores. [Conectividad y detalles técnicos](docs/conectividad.md)

- **Avisos y comunicación.** Los envíos dependen de que haya vecinos conectados. Los participantes que retransmiten pueden acceder al contenido que reciben. Usa Vaylo en parado. Las solicitudes de ayuda se envían al grupo y no contactan con emergencias.
- **Rutas.** Los itinerarios guardados se pueden consultar sin internet. Abrir una parada en el mapa requiere una app externa y puede necesitar conexión. La posición en ruta y las restricciones del vehículo se introducen a mano.
- **OBD-II y sensores.** La lectura de códigos requiere un adaptador Bluetooth clásico compatible con ELM327. La detección de posibles impactos depende del sensor del móvil.

## Desarrollo

Para compilar, instala **JDK 17** y la **plataforma Android SDK 36**. El módulo `app/` contiene la aplicación en Kotlin con Jetpack Compose y Material 3. La web está en `web/`.

```sh
./gradlew :app:assembleDebug
```

En PowerShell usa `.\gradlew.bat :app:assembleDebug`. El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

El siguiente comando ejecuta las pruebas de lógica e interfaz con Robolectric y el análisis de Android.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
```

Para reportar un fallo, incluye la versión de Vaylo, el modelo del móvil, la versión de Android y los pasos para reproducirlo. [Abrir una incidencia](https://github.com/IraitzZZ/Vaylo/issues)

## Licencia y créditos

La licencia del proyecto está pendiente de elección. La tipografía Manrope se distribuye con su [licencia OFL](app/src/main/assets/manrope-LICENSE.txt). El escáner de códigos QR usa [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded).
