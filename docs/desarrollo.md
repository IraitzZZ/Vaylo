# Desarrollo de Vaylo

[← Volver a Vaylo](../README.md)

Para compilar, instala **JDK 17** y la **plataforma Android SDK 36**. El módulo `app/` contiene la aplicación en Kotlin con Jetpack Compose y Material 3. La web está en `web/`.

```sh
./gradlew :app:assembleDebug
```

En PowerShell usa `.\gradlew.bat :app:assembleDebug`. El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

El siguiente comando ejecuta las pruebas de lógica e interfaz con Robolectric y el análisis de Android.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug
```

## Licencia y créditos

La licencia del proyecto está pendiente de elección. La tipografía Manrope se distribuye con su [licencia OFL](../app/src/main/assets/manrope-LICENSE.txt). El escáner de códigos QR usa [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded).

La vista de mapa usa [osmdroid 6.1.20](https://github.com/osmdroid/osmdroid) bajo [Apache 2.0](../app/src/main/assets/osmdroid-LICENSE.txt). Los mapas corresponden a [© colaboradores de OpenStreetMap](https://www.openstreetmap.org/copyright) bajo ODbL. La aplicación solicita solo las teselas de la vista, con identificación de cliente y caché privada. Consulta la [política del servicio de mapas](https://operations.osmfoundation.org/policies/tiles/).

Las rutas se obtienen mediante solicitudes manuales al [servidor de demostración de OSRM](https://project-osrm.org/). El servidor puede limitar las solicitudes y carece de disponibilidad garantizada. Para una distribución a gran escala se necesita un servicio propio o contratado y revisar la [política de uso de OSRM](https://github.com/Project-OSRM/osrm-backend/wiki/Api-usage-policy). El perfil driving se aplica a todos los vehículos. Cada cálculo incluye las coordenadas de inicio y destino. La posición GPS se compara con el trazado en el dispositivo. Al salir del primer plano se detiene la escucha de GPS. El resumen local guarda el tipo de vehículo, el nombre opcional, la fecha, la duración y la distancia redondeada.

## Integraciones de 0.6.0

Android Auto usa la biblioteca AndroidX Car App 1.7.0. El servicio de proyección consume la ruta calculada en el teléfono y dibuja el mapa en la superficie del host. El botón **Preparar Android Auto** inicia un servicio de ubicación visible para mantener el GPS con el teléfono bloqueado. Si la ruta no se inicia en el coche en diez minutos, el servicio se detiene. Puedes detenerlo desde su notificación. Para desarrollo, consulta la [guía de Desktop Head Unit](https://developer.android.com/training/cars/testing/dhu).

La integración con OsmAnd utiliza el enlace de navegación de su API pública. Envía el destino a la instalación local de OsmAnd y solicita el perfil de moto o coche. OsmAnd calcula y ejecuta la navegación con su configuración y sus mapas. [API de OsmAnd](https://github.com/osmandapp/OsmAnd/blob/master/OsmAnd/src/net/osmand/plus/helpers/ExternalApiHelper.java).
