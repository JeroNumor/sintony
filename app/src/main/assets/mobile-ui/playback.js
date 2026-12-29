"use strict";

/**
 * A veces el motor deja parado un archivo que ya ha descargado: si el decodificador se retrasa,
 * espera 15 segundos a unos datos que no van a llegar, avanza un instante y vuelve a esperar.
 * Pasa sobre todo con archivos muy cortos, y la web no sigue con la lista hasta que terminan.
 * Buscar la posición en la que ya está reinicia el decodificador y la reproducción continúa por
 * donde iba: no se salta, silencia ni acelera nada.
 *
 * Se ejecuta en el contexto de la página porque sus reproductores no están en el documento.
 */
(() => {
  const STALL_MS = 1_000;
  const MAX_DELAY_MS = 12_000;

  const watched = new WeakMap();
  let count = 0;

  /** Anota en el registro lo que hace el reproductor, con números y sin direcciones. */
  function recorder(media) {
    const id = ++count;
    const ms = (seconds) => (Number.isFinite(seconds) ? Math.round(seconds * 1000) : null);
    const record = (name, fields) =>
      window.sintonyRecord?.(`media.${name}`, {
        id,
        posicion_ms: ms(media.currentTime),
        duracion_ms: ms(media.duration),
        datos: media.readyState,
        red: media.networkState,
        ...fields,
      });
    for (const type of ["playing", "pause", "waiting", "stalled", "ended", "emptied"]) {
      media.addEventListener(type, () => record(type));
    }
    media.addEventListener("error", () => record("error", { codigo: media.error?.code }));
    return record;
  }

  function watch(media) {
    if (watched.has(media)) return watched.get(media);
    const record = recorder(media);
    watched.set(media, record);

    let timer = 0;
    let position = 0;
    let resumedAt = -1;
    let delay = STALL_MS;

    const schedule = () => {
      clearTimeout(timer);
      position = media.currentTime;
      timer = setTimeout(check, delay);
    };

    function check() {
      if (media.paused || media.ended) return;
      // Con la red en marcha la espera es legítima. Las canciones llegan por otra vía (MSE) que
      // siempre figura como en marcha, así que nunca se tocan.
      const idle = media.networkState === HTMLMediaElement.NETWORK_IDLE;
      const stuck = idle && !media.seeking && position > 0 && media.currentTime === position;
      if (stuck) {
        // Solo se espacian los intentos si el anterior no sirvió para avanzar.
        delay = position === resumedAt ? Math.min(delay * 2, MAX_DELAY_MS) : STALL_MS;
        resumedAt = position;
        record("restart");
        media.currentTime = position;
      }
      schedule();
    }

    media.addEventListener("waiting", schedule);
    for (const type of ["pause", "ended", "emptied", "error"]) {
      media.addEventListener(type, () => {
        clearTimeout(timer);
        delay = STALL_MS;
        resumedAt = -1;
      });
    }
    return record;
  }

  const { play } = HTMLMediaElement.prototype;
  HTMLMediaElement.prototype.play = function () {
    const record = watch(this);
    record("play");
    const started = play.apply(this, arguments);
    // Solo se observa: la web recibe la misma promesa y decide qué hacer.
    started?.catch(() => record("rejected"));
    return started;
  };
})();
