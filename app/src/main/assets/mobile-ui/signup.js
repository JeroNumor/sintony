"use strict";

/**
 * Al crear una cuenta, la web no sigue hasta que consigue enviar unas estadísticas. Si el
 * bloqueador las corta, espera para siempre: la cuenta queda creada, pero el botón no deja de
 * girar. Aquí se le contesta que han llegado, aunque no se hayan enviado.
 *
 * Se ejecuta en el contexto de la página y antes que ella, para ver lo que pide.
 */
(() => {
  const STATISTICS = /^https:\/\/[^/]+\.spotify\.com\/gabo-receiver-service\//;
  const REPLY = "{}";

  // Sin conexión el error es real, y la web ya sabe reintentarlo.
  const blocked = (url) => navigator.onLine && STATISTICS.test(url);

  const { fetch } = window;

  window.fetch = async function (input) {
    try {
      return await fetch.apply(this, arguments);
    } catch (error) {
      if (!blocked(input instanceof Request ? input.url : String(input))) throw error;
      return new Response(REPLY, {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }
  };

  // La web también las envía por esta otra vía.
  const { open } = XMLHttpRequest.prototype;

  XMLHttpRequest.prototype.open = function (method, url) {
    if (STATISTICS.test(String(url))) this.addEventListener("error", answer, { once: true });
    return open.apply(this, arguments);
  };

  /** Sustituye el error por una respuesta. El motor avisa después de que ha terminado. */
  function answer(event) {
    if (!navigator.onLine) return;
    event.stopImmediatePropagation();
    const response = this.responseType === "json" ? JSON.parse(REPLY) : REPLY;
    const reply = { status: 200, statusText: "OK", response, responseText: REPLY };
    for (const [name, value] of Object.entries(reply)) {
      Object.defineProperty(this, name, { value, configurable: true });
    }
    this.dispatchEvent(new ProgressEvent("load"));
  }
})();
