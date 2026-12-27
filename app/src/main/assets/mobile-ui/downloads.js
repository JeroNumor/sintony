"use strict";

/**
 * La web no pone límite de espera al descargar una canción. Si la descarga se queda colgada, algo
 * más fácil con datos móviles, la canción no pasa de 0:00 y volver a elegirla no sirve, porque
 * sigue esperando a la misma descarga. Aquí se repite si pasa un rato sin recibir nada.
 *
 * Se ejecuta en el contexto de la página y antes que ella, para ver las descargas que pide.
 */
(() => {
  const AUDIO = /^https:\/\/[^/]+\.(spotifycdn\.com|scdn\.co)\/audio\//;
  // Es tiempo sin recibir ningún dato, no el total: una red lenta pero viva no se interrumpe.
  const FIRST_WAIT_MS = 8_000;
  const ATTEMPTS = 4;

  const { fetch } = window;

  async function download(input, init, waitMs) {
    const outer = init?.signal ?? (input instanceof Request ? input.signal : null);
    const controller = new AbortController();
    const cancel = () => controller.abort(outer.reason);
    if (outer?.aborted) cancel();
    outer?.addEventListener("abort", cancel);

    let timer = 0;
    let stalled = false;
    const expectData = () => {
      clearTimeout(timer);
      timer = setTimeout(() => {
        stalled = true;
        controller.abort();
      }, waitMs);
    };

    try {
      expectData();
      const response = await fetch(input, { ...init, signal: controller.signal });
      if (!response.ok || !response.body) return { response };
      const chunks = [];
      const reader = response.body.getReader();
      for (;;) {
        expectData();
        const { done, value } = await reader.read();
        if (done) break;
        chunks.push(value);
      }
      const { status, statusText, headers, url } = response;
      const complete = new Response(new Blob(chunks), { status, statusText, headers });
      Object.defineProperty(complete, "url", { value: url });
      return { response: complete };
    } catch (error) {
      if (stalled && !outer?.aborted) return { error };
      throw error;
    } finally {
      clearTimeout(timer);
      outer?.removeEventListener("abort", cancel);
    }
  }

  async function downloadWithRetries(input, init) {
    let options = init;
    let last;
    for (let attempt = 0; attempt < ATTEMPTS; attempt++) {
      last = await download(input, options, FIRST_WAIT_MS * 2 ** attempt);
      if (last.response) return last.response;
      // Sin caché, para no quedar a la espera de la descarga anterior.
      options = { ...init, cache: "no-store" };
    }
    throw new TypeError("La descarga no responde", { cause: last.error });
  }

  window.fetch = function (input, init) {
    const url = input instanceof Request ? input.url : String(input);
    const method = init?.method ?? (input instanceof Request ? input.method : "GET");
    if (method !== "GET" || !AUDIO.test(url)) return fetch.apply(this, arguments);
    return downloadWithRetries(input, init);
  };
})();
