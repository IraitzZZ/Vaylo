# Vaylo

**Una app Android en desarrollo para quienes ruedan en grupo.**

Vaylo nace para ayudar a los motoristas a seguir en contacto con su grupo
cuando falta cobertura móvil. El objetivo es que móviles cercanos
puedan comunicarse por voz sin depender de un servidor central propio.

[Estado del proyecto](#estado-del-proyecto) · [Descarga](#descarga) · [Cómo probar la app](#cómo-probar-la-app)

## Descarga

[Descargar Vaylo Pruebas para Android 13 o posterior](https://github.com/IraitzZZ/Vaylo/raw/refs/heads/main/downloads/Vaylo-debug.apk).

Android instala **Vaylo Pruebas** como una app independiente
(`com.vaylo.app.debug`). Puede convivir con una instalación anterior de Vaylo
y guarda sus rutas y los datos del garaje por separado.

## Estado del proyecto

Vaylo está en **fase de prototipo**. El responsable del proyecto probó
manualmente la conexión directa por Wi-Fi Direct y recibió un mensaje de texto
en un segundo móvil Android. Este modo sigue siendo el caso base de Grupo.
La app incluye un recorrido de bienvenida, avisos de carretera, itinerarios locales, garaje y controles de sesión.

Grupo también incluye un modo experimental de texto con Nearby Connections
Cluster. **El responsable del proyecto probó el texto multihop en móviles y
confirmó que los mensajes llegaron a través de otros participantes.** El modo
usa enlaces directos entre vecinos, con anuncio y búsqueda en cada móvil.
Vaylo reenvía cada mensaje a los vecinos conectados
salvo al que lo entregó, con un UUID, un emisor efímero y un máximo de cuatro
saltos. La deduplicación es en memoria por sesión. La app muestra una ruta
indirecta tras observar un mensaje que llegó por varios saltos, sin prometer
entrega, continuidad de la ruta ni reintentos.

El modo malla necesita Google Play Services y permisos adicionales de
Bluetooth. Google documenta el transporte entre vecinos sin conexión a
internet, además de recopilación de métricas de uso y datos de dispositivo
según los ajustes de diagnóstico. En el modo manual, los enlaces se confirman
comparando un código en ambos móviles. Cada retransmisor puede leer el texto. El modo Wi-Fi Direct
usa las API de Android y permanece disponible en dispositivos compatibles.
[Topología Cluster](https://developers.google.com/nearby/connections/strategies) · [Datos de Nearby](https://developers.google.com/nearby/connections/overview#data_collection)

### Crear un grupo o unirse

El responsable del proyecto probó el flujo QR en dos móviles Android.
Tras escanear el código, los móviles se conectaron automáticamente al cabo
de unos segundos en esa prueba.

1. En **Grupo**, pulsa **Crear grupo** y muestra el QR. Debajo aparece también
   el código de ocho caracteres.
2. En otro móvil, pulsa **Unirse a un grupo** y escanea el QR. Si la cámara
   no está disponible, utiliza **Introducir código**.
3. Vaylo busca y conecta automáticamente los móviles cercanos con la misma
   invitación. La lista muestra los vecinos conectados directamente. Cualquier
   participante puede volver a mostrar la invitación.
4. Pulsa **Iniciar voz continua** si quieres hablar con el grupo. La app usa el
   código de la invitación para la sesión de voz. Usa **Silenciar micrófono**
   para dejar de enviar tu voz o **Dejar de oír** para silenciar la recepción.

El QR contiene la versión del formato y el código de invitación. Cada móvil
sigue usando Nearby Cluster y puede comunicarse o retransmitir con otros
vecinos aunque se marche quien creó el grupo. La conexión requiere un vecino
cercano con el mismo código y los permisos de Dispositivos cercanos. Vaylo
comprueba que el vecino conoce la invitación antes de aceptar texto o voz.
Comparte el código con quienes quieras invitar. El código corto no acredita
la identidad de la persona ni proporciona privacidad de extremo a extremo.
El escáner usa [ZXing Android Embedded](https://github.com/journeyapps/zxing-android-embedded)
con licencia Apache 2.0 y procesa el QR en el dispositivo.

**Opciones avanzadas de conexión** conserva la malla manual con comparación
de códigos y el modo Wi-Fi Direct.

### Voz experimental

El APK debug incluye voz continua en **Grupo**, después de conectarse a un grupo.
La compilación del prototipo está verificada. La transmisión de voz entre dos
móviles, el audio multihop y el uso de intercomunicadores siguen pendientes
de prueba física. La retransmisión ya comprobada corresponde al texto.

El modo usa la misma malla local y un servicio de Android en primer plano.
La voz reutiliza el código del grupo por invitación. En el modo manual,
los participantes introducen el mismo código de voz antes de salir.
Los retransmisores pueden escuchar las tramas que reciben. Usa un código nuevo
en cada salida de prueba y evita compartir audio privado.

El formato usa G.711 μ-law a 8 kHz en tramas de 40 ms. Cada trama identifica
sesión, participante, flujo y secuencia. Se limita a cuatro saltos, la app
descarta duplicados y mezcla cada voz al reproducirla. La cola de reproducción
y las transferencias pendientes por vecino están acotadas. El tráfico teórico
es de unos 75 kbit/s por voz y enlace, antes de la sobrecarga de Nearby.
La captura, la reproducción y las radios activas pueden aumentar el consumo.
El alcance, la latencia, el eco y el consumo siguen sin medirse.
[G.711](https://www.itu.int/rec/T-REC-G.711) · [Envío de datos en Nearby](https://developers.google.com/nearby/connections/android/exchange-data)

#### Prueba de voz en dos móviles, pendiente

1. En un lugar seguro y sin conducir, conecta A y B mediante una invitación.
   Apaga los datos móviles, desconecta ambos del router y mantén Wi-Fi y
   Bluetooth activos. Separa a las dos personas lo suficiente para que no se
   oigan directamente, sin perder el enlace.
2. Pulsa **Iniciar voz continua** en los dos móviles, concede el permiso de
   micrófono y espera a que ambos indiquen **Sesión de voz activa**. Revisa
   **Micrófono** y **Salida** para identificar el audio que usa cada móvil.
3. Con los dos controles desactivados, di una frase de A a B y otra de B a A.
   Después, hablad unos segundos a la vez para comprobar el audio simultáneo.
4. En A, activa **Silenciar micrófono**. B debe dejar de oír a A, mientras que
   A debe seguir oyendo a B. Desactiva el control y comprueba que se recupera
   el audio de A en B.
5. En A, activa **Dejar de oír** con el micrófono sin silenciar. A debe dejar
   de oír a B, mientras que B debe seguir oyendo a A. Desactiva el control y
   comprueba que A vuelve a oír a B. Repite ambos controles en B.
6. Pulsa **Terminar voz y desconectar**. Comprueba que cesa el audio y que
   Android deja de mostrar el indicador de micrófono de Vaylo.

La prueba sin intercomunicadores usa el micrófono y el altavoz de cada móvil.
La compatibilidad con intercomunicadores y la voz multihop requieren pruebas
físicas aparte.

### Comprobación de texto en tres móviles

1. Instala el APK debug en A, B y C con Android 13 o posterior y Google Play
   Services compatible. Apaga los datos móviles, desconecta el router y
   mantén encendidos Wi-Fi y Bluetooth.
2. Abre **Grupo → Opciones avanzadas de conexión** e inicia la malla manual
   en los tres.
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
2. Abre **Grupo → Opciones avanzadas de conexión → Volver a Wi-Fi Direct**
   y pulsa **Buscar dispositivos** en ambos. Concede el permiso
   de Dispositivos cercanos. En uno de los móviles, elige el otro y acepta la
   invitación de Android en el receptor si aparece.
3. Espera a que ambos indiquen **Canal de texto conectado**. Envía un mensaje
   distinto en cada sentido y comprueba el texto recibido en el otro móvil.
4. Pulsa **Desconectar** en uno y comprueba el aviso en el otro. Reinicia la
   búsqueda en ambos. Comprueba también **Cancelar** durante la búsqueda.

Wi-Fi Direct utiliza el nombre de dispositivo que muestra Android. El canal
de la aplicación carece de autenticación y cifrado propios.

## Cómo probar la app

Instala la misma compilación en dos móviles Android 13 o posteriores.
Realiza las pruebas en parado. La guía inicial se puede deslizar, avanzar,
retroceder o saltar. Después de pulsar **Empezar** o **Saltar**, cierra y vuelve
a abrir la app. Debe aparecer Grupo. Para volver a verla, usa **Sesión →
Repetir recorrido guiado**. La preferencia queda guardada por instalación.

1. **Grupo**. Conecta los teléfonos por QR o código como se explica arriba.
   Cambia de pestaña y comprueba que se conserva el enlace. El historial
   en memoria muestra hasta 50 mensajes recientes por sesión, incluidos los
   intentos de envío. No hay confirmación de entrega ni reenvío al reconectar.
2. **Carretera**. Elige un peligro e indica el tramo y el sentido. En el otro
   móvil confirma al grupo o esconde el aviso localmente. Comprueba también
   las señales rápidas en Grupo. Los avisos desaparecen de Carretera a los
   30 minutos, al salir del historial o al cerrar la sesión.
3. **Rutas**. Crea un itinerario con un lugar por línea. Compártelo con el
   grupo y guárdalo desde Rutas en el segundo móvil. Las rutas cortas viajan
   como texto (120 caracteres incluidos nombre, prefijo y separadores).
   Marca una llegada y prueba a proponer la parada siguiente. El listado y
   el progreso funcionan sin internet. Abrir la parada en el mapa requiere
   una app externa y puede necesitar conexión.
4. **Garaje**. Añade un vehículo con 500 km y registra un cambio de aceite con
   próxima revisión a los 1000 km. Actualiza el contador a 1000 y comprueba
   que aparece como pendiente. Los recordatorios se muestran dentro de la
   app por fecha o kilómetros. Cierra y vuelve a abrir para verificar que se
   conservan las rutas y el garaje. Estos datos se guardan en el móvil.
5. **Sesión**. Revisa el micrófono, confirma la llegada o pide ayuda con un
   motivo. La ubicación se solicita solo si la añades expresamente. Verifica
   que puedes quitarla antes de enviar o escribir el lugar si deniegas el
   permiso. Las coordenadas viajan como texto visible para el grupo. Cierra
   la sesión para desconectar y limpiar los mensajes de este móvil. Los
   demás pueden conservar sus copias. Vaylo no llama a emergencias.

## Las herramientas de la web en Android

| Apartado | Qué encontrarás |
| --- | --- |
| **Grupo** | Mapa de enlaces directos y retransmisiones observadas, señales al compañero de detrás, canales de voz por código, bandeja de mensajes diferidos, reagrupamiento, malla sin anfitrión, historial de conexión y señales rápidas. |
| **Carretera** | Avisos con caducidad y confirmación, filtros por tramo y sentido, detección de posibles baches, observaciones de viento, lluvia y niebla, muestras de cobertura móvil y avisos sobre el estado de la vía. |
| **Rutas** | Paradas por autonomía, encuentros del grupo, relevo del guía, votación de desvíos, transferencia e importación de itinerarios, diario exportable con fotos y simulación de separación. |
| **Garaje** | Pasaporte de mantenimiento exportable, recordatorios por uso, comparación de consumo, lectura de códigos OBD-II, inventario del grupo y filtro por perfil del vehículo. |
| **Sesión** | Solicitudes de ayuda con ubicación opcional, registro de llegada y control de conexión, permisos e historial. |

Para probar las funciones de grupo, instala esta versión en dos móviles y únelos
con la misma invitación. Comparte un kilómetro de ruta distinto en cada uno y
envía una señal al compañero de detrás. Abre una votación desde **Rutas →
Planificar**, transfiere un itinerario desde **Itinerarios** e interrumpe el
enlace para probar el envío diferido al reencontraros.

El kilómetro de ruta, los tramos y las restricciones se indican manualmente.
Las señales dirigidas se muestran al destinatario en esta versión y viajan
por la malla, donde otros participantes pueden leerlas. Los mensajes pendientes
caducan en 30 minutos y salir del grupo detiene sus envíos. La entrega nunca
está garantizada. Las rutas completas usan Nearby entre vecinos directos o un
archivo JSON de Vaylo. Wi-Fi Direct mantiene el intercambio de rutas breves
como texto. El ensayo trabaja con distancias ficticias.

El móvil debe ofrecer un sensor de aceleración lineal para observar impactos.
La medición de servicio móvil se toma al pulsar el botón, con permiso.
Para OBD-II, empareja en Android un adaptador Bluetooth clásico compatible con
ELM327 y usa **Garaje → Diagnóstico** con el vehículo estacionado. Se consultan
códigos almacenados. Las fotos, el logotipo y Manrope proceden de
`web/assets`. La licencia de la fuente se incluye en el APK.

## Desarrollo

Abre el proyecto en Android Studio con JDK 17 y el SDK de Android 36.
El módulo `app` usa Kotlin y Jetpack Compose con Material 3. El siguiente comando
genera una compilación de depuración desde PowerShell.

```powershell
.\gradlew.bat :app:assembleDebug
```

En Linux o macOS, ejecuta las pruebas de lógica e interfaz (Robolectric),
el análisis de Android y la compilación con:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Para compilar desde la terminal, apunta `JAVA_HOME` a un JDK 17 disponible
o añade su carpeta `bin` al `PATH`. Instala la plataforma Android 36 desde
el gestor de SDK de Android Studio si aún falta.

La licencia del proyecto está pendiente de elección.
