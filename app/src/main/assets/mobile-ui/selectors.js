"use strict";

// Lo que mobile.js necesita encontrar en la web está aquí; los estilos, en mobile.css.
// Si falta algo de `required`, se muestra la web original.
const SELECTORS = {
  required: [
    "[data-testid=root] > div",
    "#global-nav-bar",
    "#Desktop_LeftSidebar_Id",
    "#main-view",
    "[data-testid=now-playing-bar]",
    "[data-testid=home-button]",
  ],
  // Aviso de error de la web: ocupa el sitio de todo lo demás.
  main: "#main",
  failure: "#main > [role=dialog] button",
  login: "#global-nav-bar [data-testid=login-button]",
  library: "#Desktop_LeftSidebar_Id",
  libraryToggle: "#Desktop_LeftSidebar_Id header button",
  libraryContent: "[role=grid] [role=row], [role=list] [role=listitem]",
  libraryExpanded: "[role=searchbox], [role=listbox]",
  libraryView: "#Desktop_LeftSidebar_Id button[role=combobox]",
  libraryViewOptions: "[data-testid=context-menu] [role=group] [role=menuitemradio]",
  player: "[data-testid=now-playing-bar]",
  home: "[data-testid=home-button]",
  browse: "[data-testid=browse-button]",
  searchInput: "[data-testid=search-input]",
  previous: "[data-testid=control-button-skip-back]",
  controls: "[data-testid=general-controls]",
  repeat: "[data-testid=control-button-repeat]",
};
