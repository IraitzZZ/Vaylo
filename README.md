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

Vaylo está en **fase de prototipo**. Grupo incluye un prototipo experimental
de conexión Wi-Fi Direct para descubrir dos móviles cercanos y enviar texto
de prueba entre ellos sin internet ni servidor externo. El enlace todavía
está pendiente de validación en dos móviles físicos. Rutas, Avisos y Moto
siguen siendo prototipos visuales. El alcance en carretera, el audio con
intercomunicadores y la retransmisión son trabajos posteriores.

### Comprobación manual en dos móviles

1. Compila e instala la variante de depuración en dos móviles Android 13 o
   posteriores con Wi-Fi Direct. Apaga los datos móviles, desconecta ambos
   del router y mantén el Wi-Fi encendido. Activa también la ubicación
   del sistema para habilitar el descubrimiento.
2. Abre **Grupo** y pulsa **Buscar dispositivos** en ambos. Concede el permiso
   de Dispositivos cercanos. En uno de los móviles, elige el otro y acepta la
   invitación de Android en el receptor si aparece.
3. Espera a que ambos indiquen **Canal de texto conectado**. Envía un mensaje
   distinto en cada sentido y comprueba el texto recibido en el otro móvil.
4. Pulsa **Desconectar** en uno y comprueba el aviso en el otro. Reinicia la
   búsqueda en ambos. Comprueba también **Cancelar** durante la búsqueda.

El prototipo utiliza el nombre de dispositivo que muestra Android y conserva
en memoria el último mensaje recibido. Usa solo texto de prueba. El canal de
la aplicación todavía carece de autenticación y cifrado propios.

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

Para compilar desde la terminal, apunta `JAVA_HOME` a un JDK 17 disponible
o añade su carpeta `bin` al `PATH`. Instala la plataforma Android 36 desde
el gestor de SDK de Android Studio si aún falta.

La licencia del proyecto está pendiente de elección.
