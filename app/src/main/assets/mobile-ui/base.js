"use strict";

/** Lo que comparten los archivos de la adaptación. */
const Sintony = (() => {
  const page = document.documentElement;
  const find = (selector, from = document) => from.querySelector(selector);
  const wait = (ms) => new Promise((done) => setTimeout(done, ms));

  async function until(check, limit) {
    for (let waited = 0; waited < limit; waited += 100) {
      const result = check();
      if (result) return result;
      await wait(100);
    }
    return null;
  }

  /**
   * Lo que se abre por encima de la página: biblioteca, menús, reproductor completo. El botón
   * Atrás de Android cierra siempre la última capa abierta.
   */
  const layers = {
    list: [],
    /** Lo asigna mobile.js para avisar a la app. */
    onChange: () => {},
    open(name, close) {
      if (this.isOpen(name)) return;
      this.list.push({ name, close });
      this.onChange();
    },
    /** Quien la abrió debe avisar siempre de que se ha cerrado, sea cual sea el motivo. */
    closed(name) {
      if (!this.isOpen(name)) return;
      this.list = this.list.filter((layer) => layer.name !== name);
      this.onChange();
    },
    isOpen(name) {
      return this.list.some((layer) => layer.name === name);
    },
    back() {
      this.list.at(-1)?.close();
    },
    /** Se vacía antes de cerrar: cada cierre vuelve a llamar aquí. */
    closeAll() {
      const open = this.list.reverse();
      this.list = [];
      for (const layer of open) layer.close();
    },
  };

  /** Funciones que se ejecutan cuando la página ya está adaptada. */
  const features = [];

  return { page, find, wait, until, layers, features };
})();
