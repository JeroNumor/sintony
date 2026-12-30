"use strict";

(() => {
  const { page, find, wait, until, layers, features } = Sintony;
  const port = browser.runtime.connectNative("sintony");
  // Lo que tarda la web en asentar un cambio de modo, con margen.
  const SETTLE_MS = 1500;
  const log = (text) => port.postMessage({ type: "log", text });
  const record = (name, fields) =>
    port.postMessage({ type: "event", name, at: Date.now(), ...fields });

  // Sucesos de los archivos que se ejecutan en el contexto de la página.
  window.addEventListener("sintony:event", ({ detail }) => {
    if (typeof detail !== "string") return;
    const { name, at, ...fields } = JSON.parse(detail);
    port.postMessage({ ...fields, type: "event", name, at });
  });

  let bar = null;
  let lastState = "";
  let pending = 0;
  let libraryOrigin = null;
  let ownClick = false;
  let turningShuffleOff = false;
  let watchedPlayer = null;
  let failureReported = false;

  const complete = () => SELECTORS.required.every((selector) => find(selector));

  // Iconos propios, dibujados con trazos sobre una cuadrícula de 24.
  const TABS = [
    { id: "home", label: "Inicio", path: "M4 11 12 4l8 7v9H4z M12 20v-6" },
    { id: "search", label: "Buscar", path: "M10.5 4a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13z M15.5 15.5 20 20" },
    { id: "library", label: "Biblioteca", path: "M4 6h16 M4 12h10 M4 18h7 M18 11v8" },
    { id: "settings", label: "Ajustes", path: "M4 8h9 M17 8h3 M15 6v4 M4 16h3 M11 16h9 M9 14v4" },
  ];

  function buildBar() {
    const nav = document.createElement("nav");
    nav.id = "sintony-bar";
    nav.setAttribute("aria-label", "Sintony");
    for (const tab of TABS) {
      const button = document.createElement("button");
      button.type = "button";
      button.dataset.tab = tab.id;
      const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
      svg.setAttribute("viewBox", "0 0 24 24");
      svg.setAttribute("aria-hidden", "true");
      const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
      path.setAttribute("d", tab.path);
      svg.append(path);
      const label = document.createElement("span");
      label.textContent = tab.label;
      button.append(svg, label);
      button.addEventListener("click", () => open(tab.id));
      nav.append(button);
    }
    document.body.append(nav);
    return nav;
  }

  function open(tab) {
    if (tab === "settings") {
      port.postMessage({ type: "settings" });
      return;
    }
    if (tab === "library") {
      setLibrary(!page.classList.contains("sintony-library"));
      return;
    }
    libraryOrigin = null;
    setLibrary(false);
    if (tab === "home") find(SELECTORS.home)?.click();
    if (tab === "search") {
      find(SELECTORS.browse)?.click();
      find(SELECTORS.searchInput)?.focus();
    }
    scheduleSync();
  }

  function setLibrary(visible) {
    page.classList.toggle("sintony-library", visible);
    if (visible) {
      layers.open("library", () => {
        // Con una carpeta abierta, primero se sale de ella.
        const folder = find(SELECTORS.libraryFolderBack);
        if (folder) folder.click();
        else setLibrary(false);
      });
      expandLibrary();
    } else {
      layers.closed("library");
    }
    sync();
  }

  /**
   * La web recuerda si la biblioteca estaba plegada. Hay que esperar a que cargue antes de
   * decidir: su botón alterna, y pulsarlo a destiempo la plegaría. Sin sesión no hay nada que
   * desplegar, y el primer botón de la cabecera es «Crear».
   */
  async function expandLibrary() {
    const library = find(SELECTORS.library);
    const loaded = await until(() => find(SELECTORS.libraryContent, library), 15000);
    if (!loaded || find(SELECTORS.login) || find(SELECTORS.libraryExpanded, library)) return;
    find(SELECTORS.libraryToggle)?.click();
    await until(() => find(SELECTORS.libraryExpanded, library), 2000);
  }

  function shuffleButton() {
    // No tiene identificador propio: es el que precede a «anterior».
    const first = find(`${SELECTORS.controls} button`);
    return first && !first.matches(SELECTORS.previous) ? first : null;
  }

  /**
   * El botón de la web recorre tres estados: desactivado, aleatorio e inteligente. Aquí solo
   * alterna entre los dos primeros.
   */
  async function toggleShuffle() {
    if (turningShuffleOff) return;
    if (!highlighted(shuffleButton())) {
      pressShuffle();
    } else {
      turningShuffleOff = true;
      try {
        await turnShuffleOff();
      } finally {
        turningShuffleOff = false;
      }
    }
    scheduleSync();
  }

  /**
   * Para apagarlo hay que pasar por el modo inteligente. La web descarta la segunda pulsación
   * si llega antes de que el servidor confirme la primera, así que se espera entre ambas y se
   * comprueba que el resultado se mantiene.
   */
  async function turnShuffleOff() {
    sync();
    for (let presses = 0; presses < 4; presses++) {
      const before = shuffleButton()?.ariaLabel;
      pressShuffle();
      await until(() => shuffleButton() && shuffleButton().ariaLabel !== before, 2000);
      await wait(SETTLE_MS);
      if (!shuffleButton() || !highlighted(shuffleButton())) return;
    }
  }

  function pressShuffle() {
    ownClick = true;
    shuffleButton()?.click();
    ownClick = false;
  }

  /** Evita que al tocar el botón se abra el menú que la web muestra al pasar el ratón. */
  function takeOverShuffle() {
    const events = [
      "pointerover", "pointerenter", "pointerdown", "pointerup",
      "mouseover", "mouseenter", "mousemove", "mousedown", "mouseup", "click",
    ];
    for (const type of events) {
      window.addEventListener(type, (event) => {
        const button = shuffleButton();
        if (ownClick || !button || !(event.target instanceof Node)) return;
        if (!button.contains(event.target)) return;
        event.stopImmediatePropagation();
        if (type !== "click") return;
        event.preventDefault();
        toggleShuffle();
      }, true);
    }
  }

  /** La primera vez elige la vista de cuadrícula; después se respeta lo que elija el usuario. */
  async function preferGrid() {
    if (localStorage.getItem("sintony-grid")) return;
    const selector = find(SELECTORS.libraryView);
    if (!selector) return;
    // Usa el menú de la web, pero no debe verse.
    page.classList.add("sintony-quiet");
    try {
      selector.click();
      const views = await until(() => {
        const found = document.querySelectorAll(SELECTORS.libraryViewOptions);
        return found.length ? found : null;
      }, 2000);
      if (!views) return;
      const grid = views[views.length - 1];
      if (grid.getAttribute("aria-checked") !== "true") grid.click();
      localStorage.setItem("sintony-grid", "1");
      await wait(300);
      if (find(SELECTORS.libraryViewOptions)) selector.click();
    } finally {
      page.classList.remove("sintony-quiet");
    }
  }

  /** La web resalta con color los modos activos; los inactivos son grises. */
  function highlighted(button) {
    const channels = getComputedStyle(button).color.match(/[\d.]+/g).slice(0, 3).map(Number);
    return Math.max(...channels) - Math.min(...channels) > 40;
  }

  function repeatMode(button) {
    if (button.getAttribute("aria-checked") === "mixed") return "one";
    return highlighted(button) ? "all" : "off";
  }

  function currentTab() {
    if (page.classList.contains("sintony-library")) return "library";
    // El idioma puede ir delante de la ruta, como en /intl-es/.
    const path = location.pathname.replace(/^\/intl-[a-z-]+/i, "").replace(/\/$/, "");
    if (path === "") return "home";
    return path.startsWith("/search") ? "search" : null;
  }

  /** La web puede sustituir el reproductor entero, y entonces hay que vigilar el nuevo. */
  function watchPlayer() {
    const player = find(SELECTORS.player);
    if (!player || player === watchedPlayer) return;
    watchedPlayer = player;
    playerObserver.disconnect();
    playerObserver.observe(player, {
      subtree: true,
      childList: true,
      attributeFilter: ["aria-checked", "aria-label", "class", "disabled"],
    });
  }

  function sync() {
    // Una orden de la app puede llegar antes que la página.
    if (!bar) return;
    watchPlayer();
    const adapted = complete();
    page.classList.toggle("sintony", adapted);
    if (!adapted) layers.closeAll();
    const tab = currentTab();
    for (const button of bar.children) {
      if (button.dataset.tab === tab) button.setAttribute("aria-current", "page");
      else button.removeAttribute("aria-current");
    }
    const shuffle = shuffleButton();
    const repeat = find(SELECTORS.repeat);
    const state = {
      type: "state",
      layer: layers.list.length > 0,
      shuffle: shuffle && !shuffle.disabled ? !turningShuffleOff && highlighted(shuffle) : null,
      repeat: repeat && !repeat.disabled ? repeatMode(repeat) : null,
    };
    const text = JSON.stringify(state);
    if (text !== lastState) port.postMessage(state);
    lastState = text;
  }

  /** Lee el estado dos veces: el color de los botones puede tardar más que el resto. */
  function scheduleSync() {
    clearTimeout(pending);
    pending = setTimeout(() => {
      sync();
      pending = setTimeout(sync, SETTLE_MS);
    }, 350);
  }

  const playerObserver = new MutationObserver(scheduleSync);

  port.onMessage.addListener(({ command, enabled }) => {
    if (command === "log") {
      const detail = enabled ? "on" : "off";
      window.dispatchEvent(new CustomEvent("sintony:log", { detail }));
      return;
    }
    if (command === "back") layers.back();
    if (command === "shuffle" && shuffleButton()) toggleShuffle();
    if (command === "repeat") find(SELECTORS.repeat)?.click();
    scheduleSync();
  });

  /** Sin límite de tiempo: con mala conexión o la pantalla apagada, la web tarda. */
  function pageReady() {
    return new Promise((done) => {
      if (complete()) {
        done();
        return;
      }
      reportFailure();
      const observer = new MutationObserver(() => {
        reportFailure();
        if (!complete()) return;
        observer.disconnect();
        done();
      });
      observer.observe(document, { childList: true, subtree: true });
    });
  }

  /** Si la web falla, quita el reproductor entero y deja solo su aviso, sin adaptar. */
  function reportFailure() {
    if (failureReported || !find(SELECTORS.failure)) return;
    if (SELECTORS.required.some((selector) => find(selector))) return;
    failureReported = true;
    port.postMessage({ type: "broken" });
  }

  /** También puede fallar ya cargada. Vigilar toda la página saldría caro: basta el primer nivel. */
  function watchFailure() {
    new MutationObserver(reportFailure).observe(find(SELECTORS.main), { childList: true });
    reportFailure();
  }

  async function start() {
    const warning = setTimeout(() => {
      const missing = SELECTORS.required.filter((selector) => !find(selector));
      log(`en espera, falta ${missing.join(" ")}`);
      const primero = SELECTORS.required.indexOf(missing[0]);
      record("ui.missing", { total: missing.length, primero });
    }, 20000);
    await pageReady();
    clearTimeout(warning);
    if (find(SELECTORS.main)) watchFailure();
    bar = buildBar();
    sync();

    // Al elegir algo en la biblioteca, se cierra si la página ha cambiado.
    find(SELECTORS.library).addEventListener("click", async () => {
      const before = location.href;
      await wait(400);
      if (location.href === before) return;
      libraryOrigin = before;
      setLibrary(false);
    });
    takeOverShuffle();
    layers.onChange = sync;
    for (const feature of features) {
      // Cada parte es independiente: si una falla, las demás siguen.
      try {
        feature();
      } catch (error) {
        log(`falla una parte: ${error}`);
        record("ui.part");
      }
    }
    document.addEventListener("click", scheduleSync, true);
    window.addEventListener("popstate", () => {
      // Al volver de una lista abierta desde la biblioteca, se regresa a ella.
      if (libraryOrigin === location.href) setLibrary(true);
      libraryOrigin = null;
      scheduleSync();
    });
    log("aplicada");
    record("ui.applied");
    port.postMessage({ type: "ready" });

    // Al final: puede tardar, y los controles ya deben responder mientras tanto.
    await expandLibrary();
    await preferGrid();
  }

  start();
})();
