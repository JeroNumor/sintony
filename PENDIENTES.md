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

## Por confirmar antes de publicar

- [ ] **Sin música justo después de instalar uBlock Origin.** Ahora se abre una sesión nueva
  al terminar. Es una hipótesis: probar con una instalación limpia (borra el inicio de sesión).

## Por resolver

- [ ] **Arranque lento.** Medir primero cuánto corresponde al motor y cuánto a la web, y
  comparar con una compilación de publicación (ahora se usa la de depuración).
- [ ] Falta el icono de la app.
