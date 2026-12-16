<p align="center">
  <img src="web/assets/vaylo.png" alt="Logo de Vaylo, un casco de moto rojo" width="80">
</p>

<h1 align="center">Vaylo</h1>

<p align="center"><strong>Salid juntos.</strong> <em>Seguid en contacto cuando falle la cobertura.</em></p>

<p align="center">
  <img src="web/assets/roadmap-grupo.webp" alt="Tres motoristas consultan un móvil junto a sus motos en un mirador de montaña" width="800">
</p>

<p align="center">
  <a href="https://github.com/IraitzZZ/Vaylo/raw/refs/heads/main/downloads/Vaylo-debug.apk"><strong>↓ Descargar Vaylo para Android</strong></a>
  ·
  <a href="https://iraitzzz.github.io/Vaylo/">Visitar la web</a>
  <br>
  <em>Versión de prueba 0.2.0 · Android 13 o posterior</em>
</p>

## Una salida con Vaylo

Quedáis para salir, guardáis las paradas y, al llegar al puerto, desaparecen los datos móviles. **Si vuestros móviles siguen conectados entre sí**, podéis seguir enviándoos mensajes con Vaylo.

- **Antes de salir**, guarda la ruta y sus paradas. Podrás volver a consultarlas aunque pierdas internet.
- **En una parada**, avisa de gravilla o niebla, pide al grupo que espere o acordad dónde volver a encontraros.
- **Al volver**, confirma que has llegado y anota el kilometraje o la próxima revisión de tu moto en el garaje.

<p align="center">
  <img src="web/assets/roadmap-rutas.webp" alt="Una carretera entre montañas para salir en moto" width="390">
  <img src="web/assets/roadmap-garaje.webp" alt="Una persona revisa una moto en el garaje" width="390">
</p>

## Cómo llega un mensaje sin datos móviles

*Imagina que Ana y Cris no consiguen conectar sus móviles directamente. Si el de Bruno está conectado a ambos, puede pasar el mensaje de una a otra.*

```mermaid
flowchart LR
    A["Ana · envía el mensaje"] --> B["Bruno · lo reenvía"]
    B --> C["Cris · recibe el mensaje"]
    classDef relay fill:#f34d36,color:#16181d,stroke:#f34d36,font-weight:bold
    class B relay
```

| **2 móviles** | **Hasta 4 saltos** | **30 minutos** |
| :---: | :---: | :---: |
| Mínimo para probar el chat | Límite del recorrido de un mensaje por la malla | Tiempo máximo que Vaylo conserva un mensaje pendiente |

*Un salto es el paso de un móvil a otro. El alcance en carretera aún no se ha medido.* [Cómo funciona la conexión](docs/conectividad.md)

## Para cada parte de la salida

| App | Para qué te puede servir |
| --- | --- |
| **Vaylo** | Enviar mensajes y avisos al grupo entre móviles cercanos, incluso sin datos, y consultar las paradas que ya guardaste. |
| **REVER** | Dibujar una ruta en moto, descubrir recorridos y seguir la navegación. [Web oficial de REVER](https://www.rever.co/) |
| **Waze** | Buscar indicaciones y consultar tráfico e incidencias en tiempo real. [Mapa oficial de Waze](https://www.waze.com/live-map/) |
| **Detecht** | Planificar salidas en moto y usar funciones como la detección de accidentes. [Web oficial de Detecht](https://www.detechtapp.com/) |

*Las funciones descritas proceden de cada proyecto. La tabla compara usos. El alcance y la calidad de conexión requieren pruebas en carretera.*

## Pruébala con alguien

1. **Descarga el archivo en tu móvil y ábrelo** para instalarlo. Android mostrará la app como **Vaylo Pruebas**.
2. **Cread el grupo en una parada.** En un móvil, abre **Grupo → Crear grupo**. En el otro, elige **Unirse a un grupo** y escanea el código QR que aparece en pantalla. También puedes escribir el código de ocho caracteres.
3. **Enviad el primer mensaje.** Encended el Wi-Fi y el Bluetooth, permitid a Vaylo buscar dispositivos cercanos y esperad a que el otro móvil aparezca conectado.

Con un solo móvil puedes guardar rutas y usar el garaje. Para intercambiar mensajes o probar la voz, necesitáis al menos dos móviles con Vaylo.

## ¿Qué pasa si se pierde el enlace?

Si os alejáis y los móviles dejan de estar conectados, los mensajes pueden no llegar. Puedes dejar un mensaje pendiente para que Vaylo intente enviarlo cuando recuperéis la conexión. La voz en grupo todavía está en pruebas. Si necesitas ayuda urgente, contacta con los servicios de emergencia.

¿Algo no funciona como esperabas? Cuéntanos qué estabas haciendo y qué móvil usas. [Avisar de un problema](https://github.com/IraitzZZ/Vaylo/issues)

---

[Guía de pruebas](docs/pruebas.md) · [Cómo funciona la conexión](docs/conectividad.md) · [Guía de desarrollo y créditos](docs/desarrollo.md)
