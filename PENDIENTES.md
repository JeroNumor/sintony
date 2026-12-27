# Pendientes

## Resuelto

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
