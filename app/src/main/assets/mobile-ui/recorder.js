"use strict";

/**
 * Recoge los sucesos que anotan los demás archivos de esta carpeta para el registro de fallos.
 * Los guarda hasta saber si está activado: si no lo está, los descarta y deja de recoger.
 * Solo lleva nombres fijos y números, y la app descarta cualquier otra cosa.
 *
 * Se ejecuta en el contexto de la página, que no puede hablar con la app: los pasa mobile.js.
 */
(() => {
  const LIMIT = 50;

  // Nulo mientras no se sabe.
  let enabled = null;
  let waiting = [];

  const send = (event) =>
    window.dispatchEvent(new CustomEvent("sintony:event", { detail: JSON.stringify(event) }));

  Object.defineProperty(window, "sintonyRecord", {
    value(name, fields) {
      if (enabled === false) return;
      const event = { name, at: Date.now(), ...fields };
      if (enabled) send(event);
      else if (waiting.length < LIMIT) waiting.push(event);
    },
  });

  window.addEventListener("sintony:log", ({ detail }) => {
    enabled = detail === "on";
    if (enabled) waiting.forEach(send);
    waiting = [];
  });

  window.addEventListener("online", () => window.sintonyRecord("net.online"));
  window.addEventListener("offline", () => window.sintonyRecord("net.offline"));
})();
