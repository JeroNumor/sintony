"use strict";

// Búsqueda y filtros de las páginas; lo demás está en pages.css.
Sintony.features.push(() => {
  const { page, find, wait, layers } = Sintony;
  const PARTS = SELECTORS.pages;

  /** El teclado tapa la página sin encogerla: las sugerencias tienen que caber en lo que queda. */
  let typing = false;
  function updateVisible() {
    const { height } = window.visualViewport;
    const keyboard = height < page.clientHeight - 100;
    // Si el campo conserva el foco sin teclado, Gecko deja sin pintar la zona que este ocupaba.
    if (typing && !keyboard) document.activeElement?.blur();
    typing = keyboard;
    // Sin teclado manda el CSS; escribir la variable obligaría a recalcular toda la página.
    if (keyboard) page.style.setProperty("--sin-visible", `${Math.round(height)}px`);
    else page.style.removeProperty("--sin-visible");
  }
  window.visualViewport?.addEventListener("resize", updateVisible);

  // Las sugerencias son una capa más: Atrás las cierra antes de cambiar de página.
  const suggestions = () => find(PARTS.searchDropdown);
  async function closeSuggestions() {
    const input = find(SELECTORS.searchInput);
    input?.blur();
    // La web las cierra al pulsar fuera, y así conserva lo escrito.
    const options = { bubbles: true, cancelable: true, composed: true };
    const outside = find(PARTS.content);
    outside.dispatchEvent(new PointerEvent("pointerdown", options));
    outside.dispatchEvent(new MouseEvent("mousedown", options));
    outside.dispatchEvent(new PointerEvent("pointerup", options));
    outside.dispatchEvent(new MouseEvent("mouseup", options));
    await wait(400);
    // Pase lo que pase, la capa se retira: Atrás no puede quedar inservible.
    layers.closed("search");
  }
  function updateSuggestions() {
    if (suggestions()) layers.open("search", closeSuggestions);
    else layers.closed("search");
  }
  new MutationObserver(updateSuggestions).observe(find(PARTS.searchBar), { childList: true, subtree: true });

  // La vista previa también es una capa: Atrás la cierra sin cambiar de página.
  function updateFeed() {
    if (!find(PARTS.feed)) layers.closed("feed");
    else {
      layers.open("feed", async () => {
        find(PARTS.feedClose)?.click();
        await wait(600);
        layers.closed("feed");
      });
    }
  }
  new MutationObserver(updateFeed).observe(find(SELECTORS.webRoot), { childList: true });

  /** Pasados los botones de la página, los sustituye la barra fija con el título. */
  const SCROLLED = "sintony-scrolled";
  function updateScrolled() {
    const actions = find(PARTS.actions)?.getBoundingClientRect();
    const top = find(PARTS.content)?.getBoundingClientRect().top;
    // Mientras la página se carga, los botones aún no miden nada.
    page.classList.toggle(SCROLLED, Boolean(actions?.height) && actions.bottom <= top + 8);
  }
  // El desplazamiento no burbujea, pero sí pasa por la captura.
  document.addEventListener("scroll", updateScrolled, { capture: true, passive: true });
  // Una página nueva empieza arriba sin que nada se desplace.
  window.navigation?.addEventListener("currententrychange", () => {
    page.classList.remove(SCROLLED);
    for (const delay of [500, 1500]) setTimeout(updateScrolled, delay);
  });

  /** El filtro elegido puede quedar fuera de la vista cuando la web rehace la fila. */
  document.addEventListener("click", ({ target }) => {
    if (!(target instanceof Element) || !target.closest(PARTS.filter)) return;
    setTimeout(() => {
      find(PARTS.activeFilter)?.scrollIntoView({ block: "nearest", inline: "center" });
    }, 800);
  }, true);
});
