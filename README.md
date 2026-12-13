# Vaylo

**Una app Android en desarrollo para quienes ruedan en grupo.**

Vaylo nace para ayudar a los motoristas a seguir en contacto con su grupo
cuando falta cobertura móvil. El objetivo es que móviles cercanos
puedan comunicarse por voz sin depender de un servidor central propio.

[Estado del proyecto](#estado-del-proyecto) · [Descarga](#descarga) · [Funciones previstas](#funciones-previstas)

## Descarga

**La descarga aún no está disponible.** El proyecto todavía no tiene un APK
publicado en GitHub Releases.

Cuando haya una versión instalable verificada, el APK se publicará en
[GitHub Releases](https://github.com/IraitzZZ/Vaylo/releases), junto con los
requisitos y las notas de la versión. Podrás descargarlo desde los archivos
adjuntos de la publicación, abrirlo en el móvil y seguir las indicaciones
de Android. El prototipo está pensado para Android 13 o posterior.

## Estado del proyecto

Vaylo está en **fase de prototipo**. El responsable del proyecto probó
manualmente la conexión directa por Wi-Fi Direct y recibió un mensaje de texto
en un segundo móvil Android. Este modo sigue siendo el caso base de Grupo.
Rutas, Avisos y Moto siguen siendo prototipos visuales.

Grupo también incluye un modo experimental de texto con Nearby Connections
Cluster. **La cadena multihop aún está pendiente de comprobación en tres
móviles físicos.** El modo usa enlaces directos entre vecinos, con anuncio y
búsqueda en cada móvil. Vaylo reenvía cada mensaje a los vecinos conectados
salvo al que lo entregó, con un UUID, un emisor efímero y un máximo de cuatro
saltos. La deduplicación es en memoria por sesión. La app muestra una ruta
indirecta tras observar un mensaje que llegó por varios saltos, sin prometer
entrega, continuidad de la ruta ni reintentos.

El modo malla necesita Google Play Services y permisos adicionales de
Bluetooth. Google documenta el transporte entre vecinos sin conexión a
internet, además de recopilación de métricas de uso y datos de dispositivo
según los ajustes de diagnóstico. Los enlaces se confirman con un código en
ambos móviles. Cada retransmisor puede leer el texto. El modo Wi-Fi Direct
usa las API de Android y permanece disponible en dispositivos compatibles.
[Topología Cluster](https://developers.google.com/nearby/connections/strategies) · [Datos de Nearby](https://developers.google.com/nearby/connections/overview#data_collection)

### Comprobación pendiente en tres móviles

1. Instala el APK debug en A, B y C con Android 13 o posterior y Google Play
   Services compatible. Apaga los datos móviles, desconecta el router y
   mantén encendidos Wi-Fi y Bluetooth.
2. Abre **Grupo → Abrir malla experimental** e inicia la malla en los tres.
   Coloca B entre A y C. Confirma los códigos de A–B y B–C. A y C deben
   estar fuera de alcance directo y cada uno debe mostrar solo a B conectado.
3. Envía un texto distinto de A a C y de C a A. El receptor debe mostrar
   el alias de origen, dos saltos y una ruta observada vía B.
4. Detén la malla de B. Comprueba que se pierde la ruta e intenta enviar
   otro texto. Con los tres enlaces activos en una prueba aparte, comprueba
   que una misma emisión no se repite aunque llegue por varios caminos.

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
