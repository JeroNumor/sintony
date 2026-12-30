# Pendientes

## Por hacer

- [ ] **Canción parada en 0:00 y reinicio del móvil (0.1.7).** Pasó una vez en un Pixel 8 Pro con un
  adaptador de audio USB. Según el registro del núcleo, dejó de responder el procesador de audio del
  móvil (AoC), Android lo apagó junto con el USB unos 20 segundos después y el núcleo falló
  (`acpm_ipc timeout`). No hay rastro de un error de Sintony, pero no se descarta que su audio lo
  desencadenara. Vigilar si se repite, con el registro activado.
- [ ] **Traducir la barra inferior.** Con Spotify en inglés, sus nombres siguen en español.
- [ ] **Sin comprobar en la adaptación:** contenido con vídeo, reordenar la cola con el dedo, TalkBack,
  idiomas de derecha a izquierda y la vista sin sesión en un móvil (solo en el ordenador).
- [ ] **Personalizar la app:** icono, colores, fondo, transparencia, etc.
- [ ] **Mejorar el aspecto de Ajustes y añadir un botón para volver atrás.** Funciona, pero usa la
  interfaz por defecto.
- [ ] **Temporizador para parar la música.** Con un control deslizante de hasta 2 horas y la opción de
  parar al llegar a la siguiente canción.
- [ ] **Guía de bienvenida.** Un recorrido breve que explique cómo funciona la app cuando se instala
  de cero. Falta definirla.

## Resuelto

- [x] **Toda la interfaz adaptada al móvil (0.2.0).** Menús, ventanas, reproductor, letra, cola y
  páginas, en vertical desde 320 px y en horizontal. Probado en el Pixel 8 Pro.
- [x] **Al volver a la app salía el error de Spotify sin adaptar (0.1.10).** Se recarga sola y, si no
  basta, muestra su propio aviso.
- [x] **Las pulsaciones se detectaban desplazadas.** El margen de las barras del sistema se
  aplicaba a GeckoView; ahora va en un contenedor. Confirmado en el Pixel 8 Pro.

- [x] **La barra de progreso del sistema mostraba posiciones antiguas.** Ahora la calcula
  `PlaybackClock`. Confirmado en el Pixel 8 Pro.
- [x] **«Listas y opciones» no se abría y el panel chocaba con los bordes.** Confirmado.

- [x] **Aleatorio y bucle en los controles del sistema.** Los comunica la extensión `mobile-ui`.
  El aleatorio alterna solo entre normal y desactivado. Confirmado.
- [x] **Adaptación móvil.** Barra propia, biblioteca en mosaico y reproductor en dos filas.
  Confirmado en el Pixel 8 Pro.
- [x] **Sin música justo después de instalar uBlock Origin.** Se abre una sesión nueva al
  terminar. Confirmado con una instalación limpia en el Pixel 8 Pro.
- [x] **Arranque lento.** De unos 7,4 s a 5,9 s en el Pixel 8 Pro: se desactivan los service
  workers y se adelanta el proceso de DRM. El resto es sobre todo la carga del reproductor.
- [x] **Sin conexión se quedaba una pantalla oscura vacía.** Ahora hay un aviso con un botón para
  reintentar. Confirmado en el Pixel 8 Pro.
- [x] **Con un anuncio bloqueado y la pantalla apagada, la lista tardaba en seguir.** El móvil se
  dormía en ese hueco; ahora espera hasta un minuto. Confirmado en el Pixel 8 Pro.
- [x] **Canciones que no pasaban de 0:00.** Si una descarga se queda colgada, se repite.
  Confirmado en el Pixel 8 Pro.
- [x] **Registro de fallos (0.1.8).** Apagado por defecto, sin datos privados, con marcas y opción
  de compartir. Probado en el Pixel 8 Pro; la descarga colgada, solo con pruebas simuladas.
- [x] **El inicio de sesión con Google siempre fallaba.** Uno de sus pasos se abría en el navegador
  y daba un error 400; ahora se queda en la app. Confirmado en el Pixel 8 Pro.
- [x] **No se podía crear una cuenta.** No se abrían las listas desplegables, como el mes de
  nacimiento, y con uBlock Origin el último botón no dejaba de girar. Confirmado con un registro
  completo en el Pixel 8 Pro.
