"use strict";

/**
 * Spotify envía por una conexión permanente las órdenes de reproducir una lista, un álbum o una
 * canción. Si se corta, la web prueba tres veces y se rinde hasta que el navegador anuncie que ha
 * vuelto Internet, algo que no ocurre al cambiar de red o al salir del reposo. Desde entonces solo
 * responden pausa, anterior y siguiente. Aquí se vigila esa conexión y, si sigue caída habiendo
 * Internet, se repite el anuncio.
 *
 * Se ejecuta en el contexto de la página y antes que ella, para ver las conexiones que abre.
 */
(() => {
  const CHECK_MS = 10_000;
  // Deja que la web agote antes sus propios intentos.
  const GRACE_MS = 20_000;

  const record = (name, fields) => window.sintonyRecord?.(name, fields);

  let socket = null;
  let lostAt = 0;

  window.WebSocket = new Proxy(window.WebSocket, {
    construct(target, args, newTarget) {
      const created = Reflect.construct(target, args, newTarget);
      if (/^wss:\/\/([^/]+-)?dealer\./.test(created.url)) {
        socket = created;
        created.addEventListener("open", () => record("socket.open"));
        created.addEventListener("close", ({ code, wasClean }) =>
          record("socket.close", { codigo: code, limpio: wasClean }),
        );
      }
      return created;
    },
  });

  function check(grace) {
    const lost = socket && socket.readyState >= WebSocket.CLOSING && navigator.onLine;
    if (!lost) {
      lostAt = 0;
      return;
    }
    const now = Date.now();
    lostAt ||= now;
    if (now - lostAt < grace) return;
    lostAt = now;
    record("socket.announce");
    window.dispatchEvent(new Event("online"));
  }

  setInterval(() => check(GRACE_MS), CHECK_MS);
  // Al volver a la app no se espera: es cuando se va a elegir algo.
  document.addEventListener("visibilitychange", () => {
    if (!document.hidden) check(0);
  });
})();
