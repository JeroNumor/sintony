"use strict";

// Menús, submenús y ventanas: fondo, fila para volver y cierre con Atrás.
Sintony.features.push(() => {
  const { page, find, until, layers } = Sintony;
  // Un toque llega como puntero y, algo después, como ratón: ese eco puede caer en lo recién abierto.
  const ECHO_MS = 700;
  const LEAVE_MS = 350;
  const CLOSE_MS = 400;

  const closing = new WeakSet();
  // Lo que no se ha dejado cerrar: se ignora, para no dejar Atrás inservible.
  const stuck = new WeakSet();

  /* ---------- Cierre ---------- */

  /** Prueba los pasos en orden hasta que el elemento desaparece. */
  async function close(element, isOpen, steps, refresh) {
    if (closing.has(element)) return;
    closing.add(element);
    for (const step of steps) {
      if (!isOpen()) break;
      try {
        step();
      } catch {
        continue;
      }
      await until(() => !isOpen(), CLOSE_MS);
    }
    closing.delete(element);
    if (isOpen()) stuck.add(element);
    refresh();
  }

  function pressEscape(target) {
    const options = {
      key: "Escape", code: "Escape", keyCode: 27, bubbles: true, cancelable: true, composed: true,
    };
    target.dispatchEvent(new KeyboardEvent("keydown", options));
    target.dispatchEvent(new KeyboardEvent("keyup", options));
  }

  /** El toque fuera que la web espera para cerrar un menú, sobre el fondo y no sobre la página. */
  function pressOutside() {
    const options = { bubbles: true, cancelable: true, composed: true };
    const pointer = { ...options, pointerType: "touch", isPrimary: true };
    scrim.dispatchEvent(new PointerEvent("pointerdown", pointer));
    scrim.dispatchEvent(new Event("touchstart", options));
    scrim.dispatchEvent(new PointerEvent("pointerup", pointer));
    scrim.dispatchEvent(new Event("touchend", options));
    for (const type of ["mousedown", "mouseup", "click"]) {
      scrim.dispatchEvent(new MouseEvent(type, options));
    }
  }

  /* ---------- Menús ---------- */

  const scrim = document.createElement("div");
  scrim.id = "sintony-scrim";
  scrim.hidden = true;
  scrim.setAttribute("aria-hidden", "true");
  document.body.append(scrim);

  const backButton = buildBackButton();
  let menuRoot = null;
  let watched = [];
  // El menú abierto y, detrás, sus submenús.
  let levels = [];
  let openedAt = 0;
  let pressed = false;
  let leaving = 0;

  function buildBackButton() {
    const button = document.createElement("button");
    button.id = "sintony-menu-back";
    button.type = "button";
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("aria-hidden", "true");
    const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
    path.setAttribute("d", "M15 5l-7 7 7 7");
    svg.append(path);
    button.append(svg, document.createElement("span"));
    return button;
  }

  function currentLevels(root) {
    if (!root) return [];
    const menu = find(SELECTORS.menu, root);
    const submenus = root.querySelectorAll(SELECTORS.submenu);
    return [menu, ...submenus].filter((element) => !stuck.has(element));
  }

  function closeLevel(index) {
    const element = levels[index];
    if (!element) return;
    const isOpen = () => element.isConnected;
    const list = find(SELECTORS.menuList, element) ?? element;
    const steps = index > 0
      ? [
          () => pressEscape(list),
          () => find(SELECTORS.submenuDismiss, element)?.click(),
        ]
      : [
          pressOutside,
          () => pressEscape(list),
          () => find(SELECTORS.menuOpener)?.click(),
        ];
    close(element, isOpen, steps, refreshMenus);
  }

  /** El contenido puede llegar después que el contenedor: se vigilan todos, que son uno o dos. */
  function watchTippys() {
    const tippys = [...document.querySelectorAll(SELECTORS.tippyRoot)];
    if (tippys.length === watched.length && tippys.every((tippy, i) => tippy === watched[i])) return;
    watched = tippys;
    submenuObserver.disconnect();
    for (const tippy of tippys) submenuObserver.observe(tippy, { childList: true, subtree: true });
  }

  function refreshMenus() {
    const roots = document.querySelectorAll(SELECTORS.menuRoot);
    const root = roots[roots.length - 1] ?? null;
    menuRoot = root;

    const before = levels;
    levels = currentLevels(root);
    if (levels.at(-1) !== before.at(-1)) {
      openedAt = performance.now();
      pressed = false;
    }
    for (let i = before.length - 1; i >= levels.length; i--) layers.closed(`menu-${i}`);
    levels.forEach((_, i) => layers.open(`menu-${i}`, () => closeLevel(i)));

    showBackButton(root);
    showScrim(before.length > 0);
    updateKeyboard();
  }

  function showBackButton(root) {
    if (levels.length < 2) {
      if (backButton.isConnected) backButton.remove();
      return;
    }
    // Va en la raíz del menú, que no la dibuja React, y así cuenta como toque dentro de él.
    if (backButton.parentNode !== root) root.append(backButton);
    const title = find(SELECTORS.menuList, levels.at(-1))?.getAttribute("aria-label") ?? "";
    const label = backButton.lastChild;
    if (label.textContent === title && backButton.hasAttribute("aria-label")) return;
    label.textContent = title;
    backButton.setAttribute("aria-label", title ? `Volver: ${title}` : "Volver");
  }

  function showScrim(wasOpen) {
    if (levels.length) {
      clearTimeout(leaving);
      leaving = 0;
      scrim.classList.remove("sintony-leaving");
      scrim.hidden = false;
    } else if (wasOpen) {
      // Sigue un instante, invisible, para que el final del toque no llegue a la página.
      scrim.classList.add("sintony-leaving");
      clearTimeout(leaving);
      leaving = setTimeout(() => {
        scrim.hidden = true;
      }, LEAVE_MS);
    }
  }

  function isEcho(event) {
    if (pressed || !levels.length || performance.now() - openedAt > ECHO_MS) return false;
    const { target } = event;
    return target === scrim || backButton.contains(target) || levels.at(-1).contains(target);
  }

  function onPress(event) {
    // Lo que envía este archivo debe llegar a la web.
    if (!event.isTrusted || !(event.target instanceof Node)) return;
    if (event.type === "pointerdown") pressed = true;
    const mouse = ["mousedown", "mouseup", "click"].includes(event.type);
    if (mouse && isEcho(event)) {
      event.stopImmediatePropagation();
      event.preventDefault();
      return;
    }
    if (backButton.contains(event.target)) {
      // Para la web sería un toque fuera del submenú, y lo cerraría todo.
      event.stopImmediatePropagation();
      if (event.type === "mousedown") event.preventDefault();
      if (event.type === "click") closeLevel(levels.length - 1);
      return;
    }
    if (event.target !== scrim) return;
    // Sin esto, el toque continuaría como clic sobre la página.
    if (event.type === "touchend") event.preventDefault();
    // La web ya cierra el menú con este mismo toque; aquí se asegura.
    if (event.type === "touchend" || event.type === "click") setTimeout(() => closeLevel(0));
  }

  for (const type of ["pointerdown", "pointerup", "touchstart", "touchend", "mousedown", "mouseup", "click"]) {
    window.addEventListener(type, onPress, { capture: true, passive: false });
  }

  /**
   * Al soltar una pulsación larga en la biblioteca, la web abre a la vez el menú del elemento y el
   * de la lista entera, y gana el segundo. Se pide de nuevo el del elemento, que sí para el suceso.
   */
  let held = null;
  window.addEventListener("touchstart", () => {
    held = null;
  }, { capture: true, passive: true });
  window.addEventListener("contextmenu", (event) => {
    if (!event.isTrusted || event.pointerType !== "touch" || !(event.target instanceof Element)) return;
    if (event.target.closest(SELECTORS.libraryItem)) held = event;
  }, true);
  window.addEventListener("touchend", (event) => {
    const press = held;
    held = null;
    const touch = event.changedTouches[0];
    if (!press || !touch) return;
    const { clientX, clientY, target } = press;
    if (Math.hypot(touch.clientX - clientX, touch.clientY - clientY) > 20) return;
    setTimeout(() => {
      target.dispatchEvent(new PointerEvent("contextmenu", {
        bubbles: true, cancelable: true, composed: true, clientX, clientY, button: 2,
      }));
    });
  }, { capture: true, passive: true });

  const submenuObserver = new MutationObserver(refreshMenus);

  /* ---------- Ventanas ---------- */

  let windows = [];
  const windowNames = new WeakMap();
  let windowCount = 0;

  function closeWindow(element) {
    const native = element.localName === "dialog";
    const isOpen = () => element.isConnected && (!native || element.open);
    const button = [...element.querySelectorAll(SELECTORS.windowClose)]
      .find((candidate) => !candidate.textContent.trim());
    const cancel = find(SELECTORS.windowCancel, element);
    const steps = [];
    if (button) steps.push(() => button.click());
    else if (cancel) steps.push(() => cancel.click());
    if (native) {
      // Lo mismo que hace Escape en una ventana de este tipo.
      steps.push(() => element.requestClose?.());
    } else {
      steps.push(() => pressEscape(element), () => element.parentElement.click());
    }
    close(element, isOpen, steps, refreshWindows);
  }

  function refreshWindows() {
    const found = [...document.querySelectorAll(SELECTORS.window)]
      .filter((element) => !stuck.has(element));
    for (const element of windows) {
      if (!found.includes(element)) layers.closed(windowNames.get(element));
    }
    for (const element of found) {
      if (!windowNames.has(element)) windowNames.set(element, `window-${++windowCount}`);
      layers.open(windowNames.get(element), () => closeWindow(element));
    }
    windows = found;
    updateKeyboard();
  }

  const windowObserver = new MutationObserver(refreshWindows);

  /** Cada portal se vigila por separado: la web los crea vacíos y los llena al abrir. */
  function watchPortals(nodes) {
    for (const node of nodes) {
      if (node instanceof Element && node.matches(SELECTORS.modalPortal)) {
        windowObserver.observe(node, { childList: true });
      }
    }
  }

  /* ---------- Teclado ---------- */

  /** El teclado tapa la página sin encogerla: hay que levantar lo que esté abierto. */
  function updateKeyboard() {
    const view = window.visualViewport;
    if (!view) return;
    const covered = Math.max(0, Math.round(page.clientHeight - view.offsetTop - view.height));
    const open = windows.map((element) =>
      element.localName === "dialog" ? element : element.parentElement);
    if (menuRoot) open.push(menuRoot);
    for (const element of open) {
      if (!element) continue;
      if (covered) element.style.setProperty("--sin-kb", `${covered}px`);
      else if (element.style.getPropertyValue("--sin-kb")) element.style.removeProperty("--sin-kb");
    }
  }

  window.visualViewport?.addEventListener("resize", updateKeyboard);
  window.visualViewport?.addEventListener("scroll", updateKeyboard);

  /* ---------- Vigilancia ---------- */

  new MutationObserver((changes) => {
    for (const { addedNodes } of changes) watchPortals(addedNodes);
    watchTippys();
    refreshMenus();
    refreshWindows();
  }).observe(document.body, { childList: true });

  watchPortals(document.body.children);
  const webRoot = find(SELECTORS.webRoot);
  if (webRoot) windowObserver.observe(webRoot, { childList: true });
  // Una ventana <dialog> puede abrirse sin entrar en el DOM. Estos sucesos no burbujean.
  for (const type of ["toggle", "close"]) {
    window.addEventListener(type, ({ target }) => {
      if (!(target instanceof HTMLDialogElement)) return;
      if (!target.open) stuck.delete(target);
      refreshWindows();
    }, true);
  }
  watchTippys();
  refreshMenus();
  refreshWindows();
});
