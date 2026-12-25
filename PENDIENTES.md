# Pendientes

## Resuelto

- [x] **Las pulsaciones se detectaban desplazadas.** El margen de las barras del sistema se
  aplicaba a GeckoView; ahora va en un contenedor. Confirmado en el Pixel 8 Pro.

- [x] **La barra de progreso del sistema mostraba posiciones antiguas.** Ahora la calcula
  `PlaybackClock`. Confirmado en el Pixel 8 Pro.
- [x] **«Listas y opciones» no se abría y el panel chocaba con los bordes.** Confirmado.

## Por confirmar antes de publicar

- [ ] **Sin música justo después de instalar uBlock Origin.** Ahora se abre una sesión nueva
  al terminar. Es una hipótesis: probar con una instalación limpia (borra el inicio de sesión).

## Por resolver

- [ ] **Aleatorio y bucle en los controles del sistema.** La API multimedia de la web no los
  ofrece. Añadirlos en la fase 4 como acciones propias que pulsen los botones de la página a
  través de la extensión `mobile-ui`.

- [ ] **Arranque lento.** Medir primero cuánto corresponde al motor y cuánto a la web, y
  comparar con una compilación de publicación (ahora se usa la de depuración).
- [ ] Falta el icono de la app.
