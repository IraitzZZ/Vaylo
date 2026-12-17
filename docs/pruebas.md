# Guía de pruebas

[← Volver a Vaylo](../README.md)

## Cómo probar la app

Instala la misma compilación en dos móviles Android 13 o posteriores.
Realiza las pruebas en parado. La guía inicial se puede deslizar, avanzar,
retroceder o saltar. Después de pulsar **Empezar** o **Saltar**, cierra y vuelve
a abrir la app. Debe aparecer Inicio. El menú superior izquierdo abre las secciones. Para volver a verla, usa **Sesión →
Repetir recorrido guiado**. La preferencia queda guardada por instalación.

En los dos últimos pasos puedes conceder cada permiso y solicitar la exención
de batería. Vuelve a Vaylo tras confirmar y comprueba que aparece **Exención
activa**. Puedes revisar estos pasos en **Perfil → Configurar permisos y batería**.

1. **Grupo**. Conecta los teléfonos por QR o código como se explica arriba.
   Pulsa **Volver al chat** después de gestionar la conexión. Cambia de
   sección y comprueba que se conserva el enlace. El historial
   en memoria muestra hasta 50 mensajes recientes por sesión, incluidos los
   intentos de envío. La entrega no se confirma. La bandeja de salida permite conservar mensajes pendientes para intentar enviarlos al recuperar el enlace del mismo grupo.
2. **Carretera**. Elige un peligro e indica el tramo y el sentido. En el otro
   móvil confirma al grupo o esconde el aviso localmente. Comprueba también
   las señales rápidas en Carretera. Los avisos desaparecen de Carretera a los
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

6. **Perfil**. Toca el avatar, elige una foto y registra una salida con los
   kilómetros recorridos. Al volver a abrir la app, comprueba la foto, el
   contador y la distancia registrada. Añade un vehículo desde Perfil y
   comprueba que aparece en Garaje.

## Pruebas de conexión local

### Prueba de voz en dos móviles, pendiente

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
6. Pulsa **Terminar voz**. Comprueba que cesa el audio y que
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
3. Pulsa **Volver al chat** y envía un texto distinto de A a C y de C a A.
   En **Canales → Mapa de enlaces**, busca el alias de origen, los dos
   saltos y la ruta observada vía B.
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
3. Espera a que ambos indiquen **Canal de texto conectado** y pulsa **Volver
   al chat**. Envía un mensaje distinto en cada sentido y comprueba el texto
   recibido en el otro móvil.
4. En **Gestionar grupo**, pulsa **Desconectar** en uno y comprueba el aviso en el otro. Reinicia la
   búsqueda en ambos. Comprueba también **Cancelar** durante la búsqueda.

Wi-Fi Direct utiliza el nombre de dispositivo que muestra Android. El canal
de la aplicación carece de autenticación y cifrado propios.

## Funciones que requieren preparación

Para probar las funciones de grupo, instala esta versión en dos móviles y únelos
con la misma invitación. Comparte un kilómetro de ruta distinto en cada uno y
envía una señal al compañero de detrás. Abre una votación desde **Rutas →
Herramientas → Planificar**, transfiere un itinerario desde **Itinerarios** e interrumpe el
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
ELM327 y usa **Garaje → Herramientas → Diagnóstico** con el vehículo estacionado. Se consultan
códigos almacenados. Las fotos, el logotipo y Manrope proceden de
`web/assets`. La licencia de la fuente se incluye en el APK.
