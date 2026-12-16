# Conectividad de Vaylo

[← Volver a Vaylo](../README.md)

## Malla local con Nearby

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

## Crear un grupo o unirse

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

## Voz experimental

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

[Guía de pruebas en móviles](pruebas.md)
