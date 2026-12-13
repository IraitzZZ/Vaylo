# Vaylo

Vaylo es una aplicación Android en desarrollo para motoristas. Su prioridad
es facilitar la comunicación de voz en grupo entre móviles cercanos cuando
falta cobertura. En esta fase solo incluye la pantalla inicial.

## Desarrollo

Abre el proyecto en Android Studio con JDK 17 y el SDK de Android 36. La app
requiere Android 13 o posterior. El módulo `app` usa Kotlin y Jetpack Compose
con Material 3. Activity Compose conecta la actividad con la interfaz y la
BOM de Compose mantiene sus bibliotecas alineadas.

La licencia del proyecto está pendiente de elección.

Para compilar la variante de depuración desde PowerShell, ejecuta
`.\gradlew.bat :app:assembleDebug`.
