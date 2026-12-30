"use strict";

// Reproductor mini y completo, paneles (cola, dispositivos, vista Sonando) y letra.
Sintony.features.push(() => {
  const { page, find, wait, until, layers } = Sintony;
  const PARTS = SELECTORS.playback;

  const PLAYER = "sintony-player";
  const PANEL = "sintony-panel";
  const EXPANDED = "sintony-expanded";
  const LYRICS = "sintony-lyrics";
  // Tamaño de 640 px según el tipo de imagen: portada de álbum y de pódcast.
  const LARGE_COVER = { ab67616d: "0000b273", ab676563: "0000ba8a" };

  const shown = (name) => page.classList.contains(name);

  function buildButton(id, label, close) {
    const button = document.createElement("button");
    button.type = "button";
    button.id = id;
    button.setAttribute("aria-label", label);
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("aria-hidden", "true");
    const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
    path.setAttribute("d", "M5 9l7 7 7-7");
    svg.append(path);
    button.append(svg);
    button.addEventListener("click", close);
    document.body.append(button);
    return button;
  }

  const closeButton = buildButton("sintony-player-close", "Cerrar el reproductor", closePlayer);
  buildButton("sintony-lyrics-close", "Cerrar la letra", leaveLyrics);

  // --- Reproductor completo ---

  function openPlayer() {
    if (shown(PLAYER)) return;
    watchCover();
    page.classList.add(PLAYER);
    layers.open("player", closePlayer);
    closeButton.focus({ preventScroll: true });
  }

  function closePlayer() {
    panelRequest++;
    if (!shown(PLAYER)) return;
    const hadFocus = closeButton === document.activeElement;
    page.classList.remove(PLAYER);
    layers.closed("player");
    if (hadFocus) find(PARTS.coverButton)?.focus({ preventScroll: true });
  }

  function closeAll() {
    hidePanel();
    closePlayer();
  }

  /** La web usa una portada pequeña; la dirección de la grande solo cambia en el tamaño. */
  function updateCover() {
    const source = find(PARTS.coverImage)?.src ?? "";
    const parts = source.match(/^(https:\/\/i\.scdn\.co\/image\/)([0-9a-f]{8})[0-9a-f]{8}([0-9a-f]{24})$/);
    const size = parts && LARGE_COVER[parts[2]];
    if (size) page.style.setProperty("--sin-cover", `url("${parts[1]}${parts[2]}${size}${parts[3]}")`);
    else page.style.removeProperty("--sin-cover");
  }

  const coverObserver = new MutationObserver(updateCover);
  let watchedBar = null;

  /** La web puede sustituir la barra entera: se comprueba cada vez que se abre. */
  function watchCover() {
    const bar = find(SELECTORS.player);
    if (bar && bar !== watchedBar) {
      watchedBar = bar;
      coverObserver.disconnect();
      coverObserver.observe(bar, { subtree: true, childList: true, attributeFilter: ["src"] });
    }
    updateCover();
  }

  // --- Paneles ---

  const panelIsOpen = () => Boolean(find(PARTS.panelHandle));
  /** Solo sirve para saber si ha cambiado: el texto depende del idioma. */
  const panelName = () => (panelIsOpen() ? find(PARTS.panel)?.ariaLabel : null);

  // La web puede tardar en abrir un panel: si entretanto se cierra o se pide otra cosa, ya no vale.
  let panelRequest = 0;

  const panelObserver = new MutationObserver(() => {
    if (!panelIsOpen()) hidePanel();
  });

  /**
   * La web recuerda entre sesiones qué panel estaba abierto. Aquí solo se ve después de pedirlo,
   * y por eso no basta con que ella lo tenga abierto.
   */
  function showPanel() {
    if (shown(PANEL)) return;
    page.classList.add(PANEL);
    layers.open("panel", () => {
      const close = panelCloseButton();
      hidePanel();
      if (panelIsOpen()) close?.click();
    });
    panelObserver.observe(find(PARTS.panelSlot), { childList: true });
    find(PARTS.panel)?.focus({ preventScroll: true });
  }

  function hidePanel() {
    if (!shown(PANEL)) return;
    panelObserver.disconnect();
    page.classList.remove(PANEL);
    layers.closed("panel");
    if (shown(PLAYER)) closeButton.focus({ preventScroll: true });
  }

  function panelCloseButton() {
    const panel = find(PARTS.panel);
    // La vista Sonando no identifica su botón de cierre: es el primero.
    return panel && (find(PARTS.panelClose, panel) ?? find("button", panel));
  }

  /** Sus botones alternan: si el panel pedido ya está abierto sin verse, pulsarlos lo cerraría. */
  async function requestPanel(event, button) {
    const pressed = button.closest(PARTS.cover)
      ? !find(PARTS.pressedOpener)
      : button.ariaPressed === "true";
    if (pressed && panelIsOpen()) {
      stop(event);
      showPanel();
      return;
    }
    const request = ++panelRequest;
    const before = panelName();
    const opened = await until(() => panelIsOpen() && panelName() !== before, 3000);
    if (opened && request === panelRequest) showPanel();
  }

  // --- Vista ampliada de la web ---

  /** Se cierra volviendo atrás: su botón añade otro paso al historial, y luego Atrás no haría nada. */
  async function closeExpanded() {
    const { cinemaState } = history.state?.state ?? {};
    if (cinemaState && cinemaState !== "closed") {
      history.back();
      if (await until(() => !find(PARTS.expanded), 1000)) return;
    }
    find(`${PARTS.expanded} ${PARTS.expandedClose}`)?.click();
    // Si no se deja cerrar, la capa se retira: Atrás no puede quedar inservible.
    await wait(600);
    layers.closed("expanded");
  }

  /** Si la web arranca con ella abierta, se quita; si la abre el usuario, es una capa más. */
  function checkExpanded() {
    const view = find(PARTS.expanded);
    if (view && !navigator.userActivation?.hasBeenActive) {
      find(PARTS.expandedClose, view)?.click();
      return;
    }
    if (Boolean(view) === shown(EXPANDED)) return;
    page.classList.toggle(EXPANDED, Boolean(view));
    if (!view) {
      layers.closed("expanded");
      return;
    }
    layers.open("expanded", closeExpanded);
  }

  // --- Letra y navegación ---

  const isLyrics = (path) => path.replace(/\/$/, "").endsWith("/lyrics");
  let path = location.pathname;
  let lyricsFromPlayer = false;

  function leaveLyrics() {
    if (history.length > 1) history.back();
    else find(SELECTORS.home)?.click();
  }

  function checkRoute(event) {
    if (location.pathname === path) return;
    const leftLyrics = isLyrics(path);
    const leftQueue = path.endsWith("/queue");
    const reopen = leftLyrics && lyricsFromPlayer;
    path = location.pathname;
    lyricsFromPlayer = isLyrics(path) && shown(PLAYER);
    page.classList.toggle(LYRICS, isLyrics(path));
    // La cola también tiene ruta propia, pero se ve en el panel.
    if (!leftQueue && !path.endsWith("/queue")) closeAll();
    const wentBack = event?.type === "popstate" || event?.navigationType === "traverse";
    if (reopen && wentBack) openPlayer();
  }

  // --- Pulsaciones ---

  function stop(event) {
    event.preventDefault();
    event.stopPropagation();
  }

  function onPanelClick(target) {
    if (panelCloseButton()?.contains(target)) {
      hidePanel();
      return;
    }
    const link = target.closest("a[href]");
    if (link && link.target !== "_blank") closeAll();
  }

  function onMiniClick(event, target) {
    if (target.closest(PARTS.signup) || target.closest(SELECTORS.controls)) return;
    const row = target.closest(PARTS.widget) || find(SELECTORS.controls, target) || find(PARTS.widget, target);
    if (row) {
      stop(event);
      // Sin nada en reproducción no hay nada que ampliar.
      if (find(PARTS.widget)) openPlayer();
      return;
    }
    // Queda el aviso de que suena en otro dispositivo, que abre el panel de dispositivos.
    const button = target.closest("button");
    if (button) requestPanel(event, button);
  }

  function onPlayerClick(event, target) {
    if (target.closest(SELECTORS.controls)) return;
    const link = target.closest("a[href]");
    if (link) {
      if (link.target !== "_blank") closePlayer();
      return;
    }
    const button = target.closest("button");
    if (!button) return;
    if (button.matches(PARTS.lyrics)) {
      if (!isLyrics(location.pathname)) return;
      // Ya está debajo; el botón de la web saldría de ella.
      stop(event);
      closePlayer();
      return;
    }
    const isSave = button.closest(PARTS.widget) && !button.closest(PARTS.cover);
    if (!isSave) requestPanel(event, button);
  }

  // En la captura, para llegar antes que la web, que escucha más abajo.
  document.addEventListener("click", (event) => {
    const { target } = event;
    if (!(target instanceof Element) || !shown("sintony")) return;
    const minimize = event.isTrusted && find(`${PARTS.expanded} ${PARTS.expandedClose}`);
    if (minimize && minimize.contains(target)) {
      stop(event);
      closeExpanded();
      return;
    }
    const opener = target.closest(PARTS.pageOpener);
    if (opener) {
      requestPanel(event, opener);
      return;
    }
    if (target.closest(PARTS.panel)) onPanelClick(target);
    else if (!target.closest(SELECTORS.player)) return;
    else if (shown(PLAYER)) onPlayerClick(event, target);
    else onMiniClick(event, target);
  }, true);

  window.addEventListener("popstate", checkRoute);
  if (window.navigation) window.navigation.addEventListener("currententrychange", checkRoute);
  // Sin ese aviso, solo queda mirar poco después de cada pulsación.
  else document.addEventListener("click", () => setTimeout(checkRoute, 500), true);

  page.classList.toggle(LYRICS, isLyrics(path));
  watchCover();
  new MutationObserver(checkExpanded).observe(find(PARTS.layout), { childList: true });
  checkExpanded();
});
