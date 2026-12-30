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
  // El nombre de la carpeta abierta va detrás de su flecha de volver.
  libraryFolderBack: "#Desktop_LeftSidebar_Id header button:has(+ div h2)",
  libraryView: "#Desktop_LeftSidebar_Id button[role=combobox]",
  libraryViewOptions: "[data-testid=context-menu] [role=group] [role=menuitemradio]",
  player: "[data-testid=now-playing-bar]",
  home: "[data-testid=home-button]",
  browse: "[data-testid=browse-button]",
  searchInput: "[data-testid=search-input]",
  previous: "[data-testid=control-button-skip-back]",
  controls: "[data-testid=general-controls]",
  repeat: "[data-testid=control-button-repeat]",

  // Menús, submenús y ventanas (menus.js).
  tippyRoot: "body > [data-tippy-root]",
  // La web usa el mismo contenedor, vacío o con un consejo, para otras cosas.
  menuRoot: "body > [data-tippy-root]:has(> #context-menu [role=menu])",
  menu: "#context-menu",
  menuList: "[role=menu]",
  libraryItem: "#Desktop_LeftSidebar_Id :is([role=row], [role=listitem])",
  menuOpener: "button[data-context-menu-open=true]",
  submenu: "[data-encore-id=popover][data-trigger=ContextMenuSubmenu]",
  submenuDismiss: ":scope > div > button[tabindex='-1']:only-child",
  webRoot: "[data-testid=root]",
  modalPortal: "body > .ReactModalPortal",
  // La lista de países y el cartel de error también son role=dialog: no entran aquí.
  window: ".ReactModalPortal [role=dialog], dialog:modal",
  // Junto al título; menus.js comprueba además que no lleve texto.
  windowClose: ":is(h1, div:has(> h1)) + button:has(svg)",
  // Solo en confirmaciones: el botón secundario que precede al de confirmar.
  windowCancel:
    "[data-testid=confirm-dialog-description] ~ div > " +
    "button[data-encore-id=buttonTertiary]:first-child:has(+ [data-encore-id=buttonPrimary]:last-child)",
  // Reproductor (player.js).
  playback: {
    widget: "[data-testid=now-playing-widget-v2]",
    cover: "[data-testid=cover-art-container]",
    coverImage: "[data-testid=now-playing-widget-v2] img",
    coverButton: "[data-testid=cover-art-container] button",
    signup: "[data-testid=signup-bar]",
    lyrics: "[data-testid=lyrics-button]",
    // Dentro de la barra, solo los accesos a paneles se marcan así.
    pressedOpener: "[data-testid=now-playing-bar] [aria-pressed=true]:not([data-testid=lyrics-button])",
    panel: "#Desktop_PanelContainer_Id",
    // La web conserva el panel cerrado en la página; solo abierto lleva su tirador de tamaño.
    // Botones de las páginas que abren un panel: «Añadir», en las listas propias.
    pageOpener: "[data-testid=playlist-toolbar] button[aria-pressed]",
    panelSlot: "#main-view + div",
    panelHandle: "#main-view + div > [data-testid=LayoutResizer__resize-bar]",
    panelClose: "[data-testid=PanelHeader_CloseButton] button",
    // Vista ampliada de la web. Su último botón la minimiza.
    layout: "[data-testid=root] > div",
    expanded: "[data-testid=root] > div > div:has(> .over-cinema-scroll)",
    expandedClose: "[role=radiogroup] ~ div > [data-testid=more-button] ~ button:last-child",
  },
  // Páginas de contenido (pages.js).
  pages: {
    content: "#main-view",
    searchBar: "#global-nav-bar",
    // Vista previa de álbumes, listas y artistas.
    feed: "[data-testid=watch-feed-view]",
    feedClose: "[data-testid=watch-feed-close-button]",
    searchDropdown: "#search-dropdown",
    actions: "#main-view [data-testid=action-bar-row]",
    filter: "#main-view [data-testid=carousel-scroller] [data-encore-id=chip]",
    activeFilter: "#main-view [data-testid=carousel-scroller] [data-encore-id=chip][aria-checked=true]",
  },
};
