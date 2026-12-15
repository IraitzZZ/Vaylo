export const sections = [
  ['Grupo', 'users'], ['Carretera', 'alert'], ['Rutas', 'route'], ['Garaje', 'garage'], ['Sesión', 'shield'],
];

const screens = [
  ['Sotres · 4 participantes', 'Salida del sábado', 'home', 'Abrir grupo', 'Grupo conectado', ['Marta|¿Todo listo?', 'Dani|Nos vemos en el mirador.']],
  ['Comunicación local', 'Invitar al grupo', 'invite', 'Mostrar QR', 'Código y QR listos para compartir', ['4 miembros|3 enlaces cercanos']],
  ['Conexión local', 'Mapa de enlaces', 'network', 'Ver saltos', 'Marta → Dani → Tú', ['3 enlaces directos|Última actividad hace 4 s']],
  ['Posición compartida', 'Vehículo de detrás', 'map', 'Enviar señal a Dani', 'Señal enviada', ['Dani|250 m detrás', 'Mensaje|Vamos a parar']],
  ['Voz experimental', 'Canales de voz', 'voice', 'Entrar en Guías', 'Canal Guías abierto', ['Guías|2 participantes', 'Todo el grupo|4 participantes']],
  ['Mensajes locales', 'Bandeja de salida', 'chat', 'Simular reconexión', 'Mensaje reenviado', ['Tú|Os espero en el cruce.', 'Vaylo|Pendiente de enlace']],
  ['Grupo separado', 'Punto de encuentro', 'map', 'Elegir el mirador', 'Mirador compartido', ['Mirador del Pozo|3,2 km', 'Poncebos|5,8 km']],
  ['Enlace entre vecinos', 'Grupo sin anfitrión', 'network', 'Simular salida de Marta', '3 miembros siguen conectados', ['Marta|Creó la salida', 'Dani, Lucía y tú|Conectados']],
  ['Salida del sábado', 'Historial de enlace', 'chart', 'Ver tramo sin enlace', 'Tielve · 2 min sin enlace', ['Enlace directo|4 cambios', 'Duración de la salida|43 min']],
  ['Señales del grupo', 'Aviso rápido', 'choices', 'Compartir «Combustible»', 'Aviso enviado al grupo', ['Parada|En la próxima zona segura', 'Combustible|Necesito repostar', 'Separación|Voy más atrás']],
  ['Comunidad en ruta', 'Peligros recientes', 'list', 'Confirmar gravilla', 'Confirmado · caduca en 12 min', ['Gravilla en curva|Hoy · hace 3 min', 'Animal en la calzada|Caducado']],
  ['Alertas en tu trayecto', 'Sentido de marcha', 'map', 'Mostrar solo mi sentido', 'Se ocultan 2 avisos del otro sentido', ['Hacia Sotres|2 avisos visibles', 'Hacia Poncebos|2 avisos']],
  ['Detección orientativa', '¿Posible bache?', 'chart', 'Confirmar observación', 'Bache compartido con el grupo', ['Impacto detectado|10:24 · Sotres', 'Pendiente de revisión|Sensor del móvil']],
  ['Observaciones del grupo', 'Clima en ruta', 'weather', 'Compartir niebla', 'Niebla añadida al trayecto', ['Niebla|Observada por Marta', 'Lluvia|Hace 4 minutos']],
  ['Medición con permiso', 'Cobertura móvil', 'map', 'Guardar tramo', 'Tramo guardado en el móvil', ['Poncebos → Tielve|1,8 km sin señal']],
  ['Parte de carretera', 'Estado de la vía', 'choices', 'Marcar obras', 'Obras compartidas · 10:28', ['Obras|Carril estrecho', 'Gravilla|Firme irregular']],
  ['Ruta del sábado · 78 km', 'Paradas por autonomía', 'chart', 'Añadir el próximo repostaje', 'Parada añadida a la ruta', ['Autonomía más baja|42 km', 'Gasolinera en Arenas|En 29 km']],
  ['Ruta de montaña', 'Encuentros en ruta', 'map', 'Añadir Poncebos', 'Poncebos añadido al itinerario', ['Salida|Sotres', 'Encuentro|Poncebos · 11:15']],
  ['Guía actual · Marta', 'Relevo de guía', 'list', 'Pasar la ruta a Lucía', 'Lucía es ahora la guía', ['Lucía|Enlace disponible', 'Dani|Enlace disponible']],
  ['Votación durante la parada', 'Elegir desvío', 'poll', 'Votar por la ruta del valle', 'Valle · 3 de 4 votos', ['Ruta del valle|35 min', 'Puerto de montaña|49 min']],
  ['Archivos de recorrido', 'Compartir ruta', 'file', 'Enviar por enlace local', 'Ruta recibida por Dani', ['Picos-del-sábado.gpx|Archivo guardado · 86 KB']],
  ['Salida del sábado', 'Diario de viaje', 'journal', 'Exportar diario', 'Diario exportado al móvil', ['Sotres|Salida · 09:12', 'Poncebos|Parada · 11:18', 'Mirador|2 fotos seleccionadas']],
  ['Posiciones ficticias', 'Ensayo de viaje', 'network', 'Simular separación', 'Un vehículo sale del alcance estimado', ['4 participantes|Distancia simulada']],
  ['Mi vehículo', 'Mantenimiento', 'list', 'Guardar revisión', 'Revisión guardada', ['Cambio de aceite|24.580 km', 'Filtro de aire|18 noviembre']],
  ['Revisiones por uso', 'Próximo servicio', 'chart', 'Activar recordatorio', 'Recordatorio activo', ['24.580 km|Kilometraje actual', '26.000 km|Próxima revisión']],
  ['Registros manuales', 'Consumo por ruta', 'poll', 'Comparar recorridos', 'Diferencia · 0,4 L / 100 km', ['Ruta del sábado|4,8 L / 100 km', 'Ruta anterior|5,2 L / 100 km']],
  ['Adaptador Bluetooth', 'Diagnóstico OBD-II', 'file', 'Leer código de ejemplo', 'P0130 guardado en el historial', ['Adaptador compatible|Conectado', 'Última lectura|Sin códigos guardados']],
  ['Equipo compartido', 'Inventario del grupo', 'list', 'Ver quién lleva compresor', 'Compresor · lo lleva Lucía', ['Compresor|Lucía', 'Kit de reparación|Marta', 'Llave de 12 mm|Dani']],
  ['Mi vehículo', 'Perfil y restricciones', 'choices', 'Aplicar altura de 2,1 m', 'Se filtra un paso con límite conocido', ['Altura|2,1 m', 'Tipo|Furgoneta']],
  ['Ayuda entre compañeros', 'Pedir ayuda cercana', 'map', 'Compartir con el grupo', 'Ubicación compartida con vecinos', ['Motivo|Pinchazo', 'Ubicación aproximada|Cerca de Tielve']],
  ['Llegada al destino', 'Confirmar llegada', 'chat', 'Registrar llegada', 'Aviso preparado para cuando haya enlace', ['Tú|He llegado al alojamiento.', 'Enlace|No disponible']],
  ['Privacidad local', 'Tu sesión', 'switches', 'Pausar ubicación', 'Ubicación en pausa', ['Ubicación compartida|Activa', 'Micrófono|En pausa', 'Historial local|Disponible']],
  ['Vaylo para Android', 'La ruta sigue.', 'end', 'Ver previsión', 'Habrá más funciones', []],
];

export const scenes = screens.map(([kicker, title, type, action, result, rows]) => ({
  kicker, title, type, action, result, rows: rows.map((row) => row.split('|')),
}));
