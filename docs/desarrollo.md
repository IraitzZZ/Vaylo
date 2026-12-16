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
