<p align="center">
  <img src="web/assets/vaylo.png" alt="Logo de Vaylo, un casco de moto rojo" width="80">
</p>

<h1 align="center">Vaylo</h1>

<p align="center"><strong>Salid juntos.</strong> <em>Seguid en contacto cuando falle la cobertura.</em></p>

<p align="center">
  <img src="web/assets/roadmap-grupo.webp" alt="Tres motoristas consultan un móvil junto a sus motos en un mirador de montaña" width="800">
</p>

<p align="center">
  <a href="https://github.com/IraitzZZ/Vaylo/raw/refs/tags/v0.6.0/downloads/Vaylo-debug.apk"><strong>↓ Descargar Vaylo para Android</strong></a>
  ·
  <a href="https://github.com/IraitzZZ/Vaylo/raw/refs/tags/v0.6.6/downloads/Vaylo-Conduccion-0.6.6.apk"><strong>↓ Probar Vaylo Conducción</strong></a>
  ·
  <a href="https://iraitzzz.github.io/Vaylo/#demo">Ver la demo interactiva</a>
  <br>
  <em>Versiones de prueba · Android 13 o posterior</em>
</p>

Vaylo es una app para **viajar en moto, coche o furgoneta**. Guarda el recorrido y las paradas, comparte avisos durante el viaje y envía mensajes al grupo entre móviles cercanos, incluso si os quedáis sin datos.

[Ver la app](#así-se-ve-vaylo) · [Comparar apps](#comparativa-de-apps) · [Entender el chat sin datos](#cómo-viaja-un-mensaje-sin-datos) · [Probar Vaylo](#pruébala-con-alguien) · [Preguntas frecuentes](#preguntas-frecuentes)

## Así se ve Vaylo

<p align="center">
  <a href="docs/media/app-grupo.webp"><img src="docs/media/app-grupo.webp" width="220" alt="Grupo con botones para crear un grupo, escanear un QR o introducir un código"></a>
  <a href="docs/media/app-rutas.webp"><img src="docs/media/app-rutas.webp" width="220" alt="Itinerario de ejemplo con Cangas de Onís, Potes y el Mirador del Cable"></a>
  <a href="docs/media/app-garaje.webp"><img src="docs/media/app-garaje.webp" width="220" alt="Garaje con el kilometraje, el historial y un recordatorio de cambio de aceite"></a>
</p>

<p align="center"><em>Capturas de Vaylo Pruebas 0.3.0 con datos de ejemplo. Pulsa una imagen para verla en grande.</em> · <a href="docs/media/app-grupo-oscuro.webp">Ver modo oscuro</a></p>

En móvil, la barra inferior abre **Inicio**, **Mapa**, **Voz** y **Rutas**. En **Más** están **Avisos**, **Garaje**, **Sesión y ayuda** y **Ajustes**. En pantallas anchas, estos destinos aparecen en el menú lateral. Las opciones de cada sección están a la vista debajo del título.

### Actualizaciones de Vaylo Conducción

Desde la versión 0.6.6, Android programa la búsqueda y descarga de nuevas versiones de GitHub también en segundo plano. Con la app abierta y la navegación inactiva, Vaylo comprueba si hay una actualización lista. Cuando el APK está listo, toca **Instalar** y confirma en Android. En la primera actualización, Android puede pedir permiso para instalar aplicaciones desde Vaylo.

### Voz con intercomunicadores

1. Empareja el intercomunicador con el Bluetooth de tu móvil y activa el audio de llamadas.
2. En **Voz**, crea un grupo o escanea el QR de un compañero. Abre **Voz de ruta** y pulsa **Unirse al canal de voz**. Cada motorista entra desde su móvil.
3. En **Voz de ruta** puedes ver quién está en el canal, silenciar el micrófono o el audio y comprobar qué dispositivos usa Android. La voz sigue activa al abrir el mapa de conducción o bloquear la pantalla.

### Navegación GPS y modo conducción

1. En **Inicio** toca el selector de vehículo para cambiar de moto a coche o furgoneta, configurar el aviso personal de velocidad y activar la voz. Repasa la lista de comprobaciones antes de salir.
2. En **Mapa** permite la ubicación precisa. Busca una dirección o coordenadas, o mantén pulsado el mapa de OpenStreetMap. Pulsa **Calcular ruta** y **Ver indicaciones**.
3. Pulsa **Iniciar navegación** o usa **Modo conducción** desde Inicio para un viaje libre. El móvil abre el mapa a pantalla completa en horizontal, con los próximos giros, la llegada estimada y la velocidad GPS. El panel **Grupo de voz** muestra los alias y el estado del micrófono de quienes tienen esta versión y están en tu canal. Toca el panel para gestionar el canal o usa el botón del micrófono para silenciarte. Al pulsar la X, Vaylo guarda la salida en Perfil y abre el resumen de distancia, duración y velocidad media. Desde el resumen puedes compartir una imagen con WhatsApp, Instagram u otra app compatible.
4. En el mapa, el botón **P** guarda la posición de aparcamiento por tipo de vehículo en el teléfono. Toca el buscador para recuperarla o borrarla.

En el modo conducción, abre **Cuadros** para cambiar entre **Ruta**, **Deportivo**, **Seguimiento** y tus cuadros guardados. Crea y ordena hasta seis indicadores por cuadro en **Ajustes → Mis cuadros**. En **Seguimiento** puedes ver el trazado de la salida y las posiciones recientes compartidas por el grupo.

En el **Mapa**, **Compartir posición con el grupo** envía tus coordenadas cada 15 segundos mientras la app está visible, si el grupo sigue conectado y hay GPS. También puedes activarlo desde el panel de conducción. Los compañeros que compartan su posición aparecen con su alias en el mapa. Los miembros del grupo pueden recibir y retransmitir esas coordenadas.

### Android Auto

Con el coche estacionado, calcula una ruta en Vaylo y toca **Usar pantalla del coche**. Abre Vaylo en el coche e inicia la ruta. La plantilla de navegación muestra el mapa, el siguiente giro y la llegada estimada. Los cuadros personalizados se ven en el teléfono. Esta compilación está destinada a pruebas en Desktop Head Unit. La disponibilidad en vehículos de uso normal depende de la distribución y revisión de Android Auto.

Configura el móvil en parado y respeta las señales. La guía es experimental. Todos los modos usan el perfil de coche de OSRM, sin adaptar las restricciones de la ruta a dimensiones o tipo de vehículo. El aviso de velocidad depende del valor que elijas. La voz depende del motor de síntesis de Android. Si sales de la ruta, detente en un lugar seguro antes de recalcular.

El mapa descarga las zonas visibles de OpenStreetMap. El servicio de Android procesa las direcciones introducidas. Al calcular o recalcular se envían origen y destino al servidor público de OSRM. [Detalles y licencias](docs/desarrollo.md).

Toca el avatar de la cabecera para abrir **Perfil**. Allí puedes elegir la foto, añadir vehículos al mismo garaje y registrar salidas con distancia opcional. El perfil muestra las salidas por tipo de vehículo, los kilómetros que has anotado y las rutas guardadas.

La guía inicial permite solicitar acceso a dispositivos cercanos, micrófono, cámara, notificaciones y ubicación. También abre la solicitud de Android para excluir Vaylo de la optimización de batería. Puedes repasar estos ajustes desde **Perfil → Configurar permisos y batería**.

## Una salida con Vaylo

### Antes de salir

En **Rutas → Nueva ruta**, escribe el nombre del itinerario y una parada por línea. Por ejemplo, guarda una vuelta por los Picos con paradas en Cangas de Onís, Potes y el Mirador del Cable. Puedes consultar la lista cuando pierdas internet. Pulsa **Navegar** para buscar la siguiente parada en el mapa de Vaylo.

En **Grupo**, crea la invitación y enseña el QR. Si alguien tiene problemas con la cámara, puede usar el código de ocho caracteres.

### En una parada

Habéis visto gravilla antes del mirador. En **Avisos**, elige *Gravilla*, indica el tramo y el sentido, y pulsa **Compartir aviso** para informar al grupo. También podéis enviar una señal de parada, repostaje o separación.

Si os habéis separado y ya tenéis un itinerario guardado, abre **Voz → Compañeros** para proponer la próxima parada como punto de encuentro.

### Al volver

En **Sesión**, pulsa **Registrar llegada**. En **Garaje**, apunta el kilometraje y la última revisión. Puedes programar el próximo cambio de aceite por fecha o kilómetros y exportar el historial cuando lo necesites.

> **Puedes usar Vaylo con un solo móvil** para guardar rutas y llevar el garaje. El chat y los avisos compartidos requieren que haya compañeros conectados.

## Comparativa de apps

Elige según lo que necesites ese día. Puedes preparar una ruta con **REVER**, consultar el tráfico público en **Waze** y usar **Vaylo** para coordinar a quienes tenéis cerca durante una parada.


<details>
<summary><strong>Ver comparativa en texto y consultar las fuentes</strong></summary>

| Qué necesitas | Vaylo | REVER | Waze | Detecht |
| --- | :---: | :---: | :---: | :---: |
| Enviar mensajes entre móviles cercanos sin datos | ✓ | — | — | — |
| Guardar itinerarios de moto con paradas | ✓ | ✓ | — | ✓ |
| Seguir indicaciones giro a giro | Experimental | ✓ | ✓ | ✓ |
| Consultar tráfico público en directo | — | — | ✓ | — |
| Detectar accidentes automáticamente | — | — | — | ✓ |
| Llevar el historial de mantenimiento | ✓ | — | — | — |

**✓** Función documentada en las fuentes. **—** Función sin comprobar en esta comparación.

- **Vaylo** guarda itinerarios y revisiones en el móvil y usa enlaces locales para compartir mensajes. [Guía de Vaylo](docs/pruebas.md) · [Conexión local](docs/conectividad.md)
- **REVER** documenta la planificación de rutas en moto, los mapas sin conexión y la navegación giro a giro. [Web oficial de REVER](https://www.rever.co/)
- **Waze** publica indicaciones y condiciones del tráfico en tiempo real. [Mapa oficial de Waze](https://www.waze.com/live-map/)
- **Detecht** ofrece un planificador de rutas, navegación y detección automática de accidentes. [Web oficial de Detecht](https://www.detechtapp.com/) · [Planificador de Detecht](https://www.detechtapp.com/tripplanner)

*La tabla recoge funciones documentadas. La disponibilidad puede variar según la versión, el plan o la región. Esta comparación no mide rendimiento, alcance ni fiabilidad.*

</details>

## Cómo viaja un mensaje sin datos

*Ana y Cris han perdido la conexión directa. El móvil de Bruno sigue conectado a los dos y puede hacer llegar el mensaje.*

```mermaid
flowchart LR
    A["Ana · envía el mensaje"] --> B["Bruno · lo reenvía"]
    B --> C["Cris · recibe el mensaje"]
    classDef relay fill:#f34d36,color:#16181d,stroke:#f34d36,font-weight:bold
    class B relay
```

| **2 móviles** | **Hasta 4 saltos** | **30 minutos** |
| :---: | :---: | :---: |
| Mínimo para probar el chat | Límite del recorrido de un mensaje por la malla | Caducidad de un mensaje pendiente |

Cada salto es el paso de un móvil a otro. El límite describe cuántas veces puede pasar el mensaje. La distancia real depende del terreno, de los dispositivos y de cómo se reparta el grupo. El alcance en carretera sigue pendiente de medición. [Detalles de conectividad](docs/conectividad.md)

### Si ya no queda conexión entre los móviles

En **Voz → Pendientes**, escribe el mensaje y pulsa **Dejar pendiente**. Vaylo intenta enviarlo si recuperáis el enlace del mismo grupo antes de que caduque.

![Línea de tiempo del mensaje pendiente. Se guarda en la bandeja, se intenta enviar si vuelve el enlace y caduca a los 30 minutos si sigue pendiente.](docs/media/mensajes-pendientes.webp)

## Pruébala con alguien

1. **Descargad e instalad Vaylo** en dos móviles con Android 13 o posterior. Abrid el archivo descargado para iniciar la instalación. La app aparece como **Vaylo Pruebas**. [Descargar para Android](https://github.com/IraitzZZ/Vaylo/raw/refs/tags/v0.6.0/downloads/Vaylo-debug.apk)
2. **Conectaos en parado.** Encended Wi-Fi y Bluetooth. En un móvil, abre **Grupo → Crear grupo**. En el otro, toca **Escanear código QR** y apunta a la invitación. Conceded los permisos de dispositivos cercanos cuando Android los pida.
3. **Enviad el primer mensaje.** Esperad a que aparezca el compañero conectado. Probad con algo sencillo como *«Nos vemos en el mirador»*.

*Para probarlo sin datos móviles, podéis desactivarlos y mantener el Wi-Fi y el Bluetooth encendidos. La invitación por QR usa Servicios de Google Play.* [Pruebas paso a paso](docs/pruebas.md)

## Preguntas frecuentes

<details>
<summary><strong>¿Qué puedo abrir sin internet?</strong></summary>

Puedes consultar las paradas que ya guardaste y el historial del vehículo. También puedes intercambiar mensajes por la conexión local mientras los móviles sigan enlazados. El GPS y la ruta ya calculada en memoria pueden seguir funcionando sin datos. Buscar direcciones, cargar mapas nuevos y calcular o recalcular rutas requiere internet.

</details>

<details>
<summary><strong>¿Vaylo llama a emergencias si hay un accidente?</strong></summary>

Las solicitudes de ayuda de **Sesión** se envían a los compañeros conectados. Puedes adjuntar tu ubicación si tú decides incluirla. En una emergencia, contacta con los servicios de emergencia.

</details>

<details>
<summary><strong>¿Qué se ha probado en móviles físicos?</strong></summary>

Se ha comprobado el texto entre dos móviles por Wi-Fi Direct, la conexión por invitación QR y la retransmisión de texto a través de otro móvil. La voz en grupo sigue siendo experimental. Quedan por probar la voz con varios saltos, la compatibilidad con intercomunicadores y el alcance en carretera. [Estado de las pruebas](docs/conectividad.md)

</details>

<details>
<summary><strong>¿Dónde están mis rutas y los datos del garaje?</strong></summary>

Se guardan en la instalación de Vaylo Pruebas en tu móvil. Al compartir un itinerario o enviar un aviso, el grupo puede recibir una copia. Los compañeros que retransmiten los mensajes pueden leer el contenido que reciben. [Más sobre la conexión y las invitaciones](docs/conectividad.md)

</details>

---

**¿Qué te gustaría mejorar para tu próxima salida?** Cuéntanos qué probaste, qué pasó y qué móvil usas. [Compartir una idea o avisar de un problema](https://github.com/IraitzZZ/Vaylo/issues)

[Visitar la web](https://iraitzzz.github.io/Vaylo/) · [Guía de pruebas](docs/pruebas.md) · [Guía de desarrollo y créditos](docs/desarrollo.md)
