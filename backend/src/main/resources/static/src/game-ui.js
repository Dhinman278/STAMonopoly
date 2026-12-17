(function () {
  "use strict";

  const PIECE_IMAGES = {
    mouse: "assets/reference/Piece1.png",
    keyboard: "assets/reference/Piece2.png",
    speaker: "assets/reference/Piece3.png",
    headphones: "assets/reference/Piece4.png",
    usb_stick: "assets/reference/Piece5.png",
    controller: "assets/reference/Piece6.png"
  };

  const TYPE_LABELS = {
    GO: "GO",
    JUST_VISITING: "Just Visiting",
    FREE_PARKING: "Free Parking / Break Time",
    GO_TO_PYGAME: "Go to Pygame",
    PROPERTY: "Property",
    RAILROAD: "Railroad / Sprint",
    UTILITY: "Utility",
    TAX: "Tax",
    CHANCE: "Chance",
    COMMUNITY_CHEST: "Community Chest"
  };

  const REASON_LABELS = {
    GO_SALARY: "GO salary",
    PYGAME_BAIL: "Pygame bail",
    PROPERTY_PURCHASE: "property purchase",
    RENT: "rent",
    BUILDING_PURCHASE: "building purchase",
    MORTGAGE: "mortgage",
    UNMORTGAGE: "unmortgage",
    TAX: "tax",
    CARD_PAYMENT: "card payment",
    CARD_RECEIPT: "card receipt",
    PLAYER_PAYMENT: "player payment",
    PROPERTY_TRANSFER: "property transfer"
  };

  const OUTCOME_LABELS = {
    SPACE_RESOLVED: "Space resolved",
    PENDING_LANDING: "Landing needs a decision",
    BAIL_PAID_RELEASED: "Pygame bail paid",
    PROPERTY_PURCHASED: "Property purchased",
    PROPERTY_DECLINED: "Property purchase declined",
    BUILDING_PURCHASED: "Building purchased",
    MORTGAGE_SET: "Property mortgaged",
    MORTGAGE_REVOKED: "Mortgage removed",
    TAX_PAID: "Tax paid",
    CARD_DRAWN: "Card drawn"
  };

  const IMAGE_WIDTH = 947;
  const IMAGE_HEIGHT = 948;

  const state = {
    game: null,
    manifest: null,
    spacesById: new Map(),
    spacesByPosition: new Map(),
    boardSpaces: window.STAMonopolyBoardSpaces || [],
    busy: false,
    selectedSpaceId: null
  };

  let expandedPlayerId = null;
  let expandedBank = false;
  let tradeMenuPlayerId = null;
  let viewerTrigger = null;

  const elements = {
    connection: document.getElementById("connection-status"),
    status: document.getElementById("game-status"),
    players: document.getElementById("players-panel"),
    actions: document.getElementById("action-panel"),
    details: document.getElementById("space-details"),
    message: document.getElementById("message"),
    overlay: document.getElementById("board-overlay"),
    tokens: document.getElementById("board-tokens"),
    boardError: document.getElementById("board-error"),
    newGame: document.getElementById("new-game-button"),
    viewer: document.getElementById("card-image-viewer"),
    viewerTitle: document.getElementById("card-viewer-title"),
    viewerImage: document.getElementById("card-image-viewer-image"),
    viewerCaption: document.getElementById("card-viewer-caption"),
    viewerFallback: document.getElementById("card-image-viewer-fallback"),
    viewerClose: document.getElementById("card-viewer-close")
  };

  async function init() {
    bindEvents();
    try {
      state.manifest = await loadJson("assets/manifest/board.json");
      indexManifest();
    } catch (error) {
      elements.boardError.hidden = false;
    }
    buildBoard();
    await refresh();
  }

  function bindEvents() {
    elements.newGame.addEventListener("click", function () {
      if (!window.confirm("Start a new game? The current game will be discarded.")) {
        return;
      }
      apiRequest("api/game/reset", { method: "POST" })
        .then(function () {
          window.location.href = "game-settings.html";
        })
        .catch(function (error) {
          showMessage("Could not reset the game: " + error.message, "error");
        });
    });
    elements.viewerClose.addEventListener("click", closeCardViewer);
    elements.viewer.addEventListener("click", function (event) {
      if (event.target === elements.viewer) {
        closeCardViewer();
      }
    });
    elements.viewerImage.addEventListener("error", function () {
      if (elements.viewer.hidden) return;
      elements.viewerImage.hidden = true;
      elements.viewerFallback.textContent = "Card artwork unavailable: " + elements.viewerTitle.textContent;
      elements.viewerFallback.hidden = false;
    });
    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape") {
        if (!elements.viewer.hidden) {
          closeCardViewer();
        } else if (tradeMenuPlayerId !== null) {
          closeTradeMenu();
        }
      }
    });
    document.addEventListener("click", function (event) {
      if (tradeMenuPlayerId !== null) {
        const menu = document.getElementById("trade-menu-" + tradeMenuPlayerId);
        const toggle = document.getElementById("trade-menu-toggle-" + tradeMenuPlayerId);
        if (menu && toggle && !menu.contains(event.target) && !toggle.contains(event.target)) {
          closeTradeMenu();
        }
      }
    });
  }

  async function loadJson(url) {
    const response = await fetch(url);
    if (!response.ok) {
      throw new Error("Unable to load " + url + ".");
    }
    return response.json();
  }

  function indexManifest() {
    state.spacesById.clear();
    state.spacesByPosition.clear();
    state.manifest.spaces.forEach(function (space) {
      state.spacesById.set(space.id, space);
      state.spacesByPosition.set(space.position, space);
    });
  }

  function buildBoard() {
    elements.overlay.replaceChildren();
    state.boardSpaces.forEach(function (space) {
      const edges = space.edges;
      const meta = state.spacesById.get(space.id);
      const label = (meta && meta.label) || space.label || space.id;
      const button = document.createElement("button");
      button.type = "button";
      button.className = "board-space";
      button.dataset.spaceId = space.id;
      button.style.left = (edges[0] / IMAGE_WIDTH) * 100 + "%";
      button.style.top = (edges[1] / IMAGE_HEIGHT) * 100 + "%";
      button.style.width = ((edges[2] - edges[0]) / IMAGE_WIDTH) * 100 + "%";
      button.style.height = ((edges[3] - edges[1]) / IMAGE_HEIGHT) * 100 + "%";
      button.setAttribute("aria-label", label + " (" + space.id + ")");
      button.title = label;
      button.addEventListener("click", function () {
        selectSpace(space.id);
      });
      elements.overlay.appendChild(button);
    });
  }

  function selectSpace(spaceId) {
    state.selectedSpaceId = spaceId;
    elements.overlay.querySelectorAll(".board-space").forEach(function (button) {
      button.setAttribute("aria-pressed", String(button.dataset.spaceId === spaceId));
    });
    renderDetails();
  }

  function render() {
    const game = state.game;
    elements.newGame.hidden = !game;
    if (!game) {
      elements.connection.textContent = "No active game";
      elements.status.textContent = "No game in progress. Start a new game to begin.";
      elements.players.replaceChildren();
      elements.actions.replaceChildren(startPrompt());
      tradeMenuPlayerId = null;
      renderTokens();
      renderDetails();
      return;
    }

    elements.connection.textContent = "Connected";
    elements.status.textContent = statusText(game);
    renderPlayers(game);
    renderActions(game);
    renderTokens(game);
    renderDetails();
    syncTradeMenus();
  }

  function statusText(game) {
    if (game.phase === "TURN_ORDER_PENDING") {
      return "Turn order pending. Each player must roll before the game starts.";
    }
    if (game.phase === "TURN_ORDER_TIE_UNRESOLVED") {
      return "Turn order is tied and unresolved. Re-roll the tied players to continue.";
    }
    const active = getPlayer(game, game.activePlayerId);
    const who = active ? active.name + "'s turn" : "Waiting for a turn";
    return who + " · Turn " + game.turnNumber + " · " + game.players.length + " players";
  }

  function startPrompt() {
    const panel = document.createElement("div");
    panel.className = "action-panel";
    const text = document.createElement("p");
    text.className = "action-text";
    text.textContent = "No game is in progress. Start a game to begin hot-seat play.";
    const link = document.createElement("a");
    link.className = "action-button";
    link.href = "game-settings.html";
    link.textContent = "Start a game";
    panel.append(text, link);
    return panel;
  }

  function emptyState(message) {
    const element = document.createElement("p");
    element.className = "placeholder";
    element.textContent = message;
    return element;
  }

  function renderPlayers(game) {
    const activeElement = document.activeElement;
    const focusWasInPlayers = elements.players.contains(activeElement);
    const focusedCard = activeElement && activeElement.closest
      ? activeElement.closest(".player-card, .bank-card")
      : null;
    const focusedPlayerId = focusedCard ? focusedCard.dataset.playerId : null;

    if (expandedPlayerId !== null &&
        !game.players.some(function (player) {
          return player.id === expandedPlayerId && !player.eliminated;
        })) {
      expandedPlayerId = null;
    }

    elements.players.replaceChildren();
    elements.players.appendChild(createElement("h3", "panel-heading", "Players & Bank"));

    game.players.forEach(function (player) {
      elements.players.appendChild(createPlayerCard(game, player));
    });

    elements.players.appendChild(createBankCard(game));

    if (focusWasInPlayers) {
      const target = focusedPlayerId != null
        ? elements.players.querySelector('[data-player-id="' + focusedPlayerId + '"] .player-bank-toggle, [data-player-id="' + focusedPlayerId + '"] .bank-toggle')
        : null;
      if (target) {
        target.focus();
      }
    }

    if (tradeMenuPlayerId !== null) {
      const toggle = document.getElementById("trade-menu-toggle-" + tradeMenuPlayerId);
      if (toggle) {
        toggle.setAttribute("aria-expanded", "true");
      }
    }
  }

  function createPlayerCard(game, player) {
    const card = createElement("article", "player-card");
    card.dataset.playerId = String(player.id);
    if (player.id === game.activePlayerId) {
      card.classList.add("is-active");
    }
    if (player.inPygame) {
      card.classList.add("in-pygame");
    }
    if (player.eliminated) {
      card.classList.add("eliminated");
    }

    const head = createElement("div", "player-card-head");
    const image = document.createElement("img");
    image.className = "player-piece";
    image.src = PIECE_IMAGES[player.pieceId] || "";
    image.alt = player.name + " piece";
    image.loading = "lazy";

    const info = createElement("div", "player-card-info");
    info.appendChild(createElement("h4", "", player.name));
    info.appendChild(createElement("p", "player-card-role",
      player.id === game.activePlayerId ? "Active player" : "Player"));

    head.append(image, info);

    const details = createElement("div", "player-card-details");
    details.appendChild(playerDetail("Balance", formatMoney(player.balance)));
    details.appendChild(playerDetail("Position",
      spaceLabel(player.position) + (player.inPygame ? " (Pygame)" : "")));

    card.append(head, details);
    appendPlayerBank(card, game, player);
    return card;
  }

  function createBankCard(game) {
    const card = createElement("article", "bank-card");
    card.dataset.playerId = "bank";

    const head = createElement("div", "player-card-head");
    const image = document.createElement("img");
    image.className = "player-piece";
    image.src = "assets/reference/House.png";
    image.alt = "Bank";
    image.loading = "lazy";

    const info = createElement("div", "player-card-info");
    info.appendChild(createElement("h4", "", "Bank"));
    info.appendChild(createElement("p", "player-card-role", "Unowned properties"));

    head.append(image, info);

    const details = createElement("div", "player-card-details");
    details.appendChild(playerDetail("Reserves", formatMoney(game.bankBalance || 0)));

    card.append(head, details);
    appendBankContent(card, game);
    return card;
  }

  function appendPlayerBank(card, game, player) {
    const toggle = createElement("button", "player-bank-toggle");
    toggle.type = "button";
    toggle.id = "player-bank-toggle-" + player.id;
    toggle.dataset.playerId = String(player.id);
    toggle.setAttribute("aria-expanded", String(player.id === expandedPlayerId));
    toggle.setAttribute("aria-controls", "player-bank-content-" + player.id);
    toggle.disabled = player.eliminated;
    toggle.appendChild(createElement("span", "player-bank-name",
      player.name + (player.isYou ? " (You)" : "")));
    if (player.inPygame) {
      toggle.appendChild(createElement("span", "eliminated-label", "In Pygame"));
    }
    if (player.eliminated) {
      toggle.appendChild(createElement("span", "eliminated-label", "Eliminated"));
    }
    toggle.addEventListener("click", function () {
      expandedPlayerId = expandedPlayerId === player.id ? null : player.id;
      const content = document.getElementById("player-bank-content-" + player.id);
      const isOpen = expandedPlayerId === player.id;
      toggle.setAttribute("aria-expanded", String(isOpen));
      if (content) {
        content.hidden = !isOpen;
      }
      elements.players.querySelectorAll(".player-bank-toggle").forEach(function (other) {
        if (other === toggle) return;
        other.setAttribute("aria-expanded", "false");
        const otherContent = document.getElementById(
          "player-bank-content-" + other.dataset.playerId);
        if (otherContent) otherContent.hidden = true;
      });
      const bankToggle = document.getElementById("bank-toggle");
      if (bankToggle) {
        bankToggle.setAttribute("aria-expanded", "false");
        const bankContent = document.getElementById("bank-content");
        if (bankContent) bankContent.hidden = true;
      }
      expandedBank = false;
    });
    card.appendChild(toggle);

    const content = createElement("div", "player-bank-content");
    content.id = "player-bank-content-" + player.id;
    content.hidden = player.id !== expandedPlayerId;
    content.appendChild(createElement("p", "", "Current money: " + formatMoney(player.balance)));
    content.appendChild(createElement("p", "",
      "Board location: " + spaceLabel(player.position) + (player.inPygame ? " (Pygame)" : "")));
    content.appendChild(createElement("p", "", "Get Out of Pygame Free: " + heldCardsLabel(player)));
    if (player.eliminated) {
      content.appendChild(createElement("p", "", "Player eliminated."));
    } else {
      appendTradeMenu(content, game, player);
      appendPropertyManagement(content, game, player);
      appendBankGroups(content, game, player);
    }
    card.appendChild(content);
  }

  function appendBankContent(card, game) {
    const toggle = createElement("button", "bank-toggle");
    toggle.type = "button";
    toggle.id = "bank-toggle";
    toggle.dataset.playerId = "bank";
    toggle.setAttribute("aria-expanded", String(expandedBank));
    toggle.setAttribute("aria-controls", "bank-content");
    toggle.appendChild(createElement("span", "player-bank-name", "Bank"));
    toggle.addEventListener("click", function () {
      expandedBank = !expandedBank;
      const content = document.getElementById("bank-content");
      const isOpen = expandedBank;
      toggle.setAttribute("aria-expanded", String(isOpen));
      if (content) {
        content.hidden = !isOpen;
      }
      elements.players.querySelectorAll(".player-bank-toggle").forEach(function (other) {
        other.setAttribute("aria-expanded", "false");
        const otherContent = document.getElementById(
          "player-bank-content-" + other.dataset.playerId);
        if (otherContent) otherContent.hidden = true;
      });
      expandedPlayerId = null;
    });
    card.appendChild(toggle);

    const content = createElement("div", "player-bank-content");
    content.id = "bank-content";
    content.hidden = !expandedBank;
    renderBankProperties(content, game);
    card.appendChild(content);
  }

  function renderBankProperties(container, game) {
    const unowned = game.properties.filter(function (property) {
      return property.ownerId === null;
    });

    if (unowned.length === 0) {
      container.appendChild(emptyState("All properties are owned."));
      return;
    }

    const buckets = {};
    BANK_GROUPS.forEach(function (group) { buckets[group.key] = []; });
    unowned.forEach(function (property) {
      const artwork = spaceArtwork(property.spaceId);
      const group = BANK_GROUPS.find(function (candidate) {
        return candidate.matches && candidate.matches.test(artwork || "");
      }) || BANK_GROUPS[BANK_GROUPS.length - 1];
      buckets[group.key].push(property);
    });

    BANK_GROUPS.forEach(function (group) {
      const properties = buckets[group.key].sort(function (a, b) {
        return positionOf(a.spaceId) - positionOf(b.spaceId);
      });
      if (properties.length === 0) return;

      const section = createElement("section", "player-bank-group");
      section.appendChild(createElement("h4", "", group.label));
      const list = createElement("ul", "player-bank-card-list");
      properties.forEach(function (property) {
        list.appendChild(bankCardItem(game, property, true));
      });
      section.appendChild(list);
      container.appendChild(section);
    });
  }

  function appendTradeMenu(container, game, player) {
    const section = createElement("section", "player-trade-section");

    const toggle = createElement("button", "action-button player-trade-menu-toggle");
    toggle.type = "button";
    toggle.id = "trade-menu-toggle-" + player.id;
    toggle.dataset.playerId = String(player.id);
    toggle.setAttribute("aria-expanded", "false");
    toggle.setAttribute("aria-haspopup", "true");
    toggle.setAttribute("aria-controls", "trade-menu-" + player.id);
    const canTrade = canInitiateTrade(game, player.id);
    toggle.disabled = !canTrade || state.busy;
    toggle.title = !canTrade
      ? "Trades are available only on your turn while no trade is pending."
      : "Open trade options for " + player.name;
    toggle.textContent = "Trade";

    const menu = createElement("div", "trade-menu");
    menu.id = "trade-menu-" + player.id;
    menu.hidden = true;
    menu.setAttribute("role", "menu");

    const offerItem = createElement("button", "trade-menu-item");
    offerItem.type = "button";
    offerItem.setAttribute("role", "menuitem");
    offerItem.textContent = "Offer Trade";
    offerItem.disabled = !canTrade || state.busy;
    offerItem.addEventListener("click", function () {
      openTradeForm(player.id);
      closeTradeMenu();
    });

    const viewItem = createElement("button", "trade-menu-item");
    viewItem.type = "button";
    viewItem.setAttribute("role", "menuitem");
    viewItem.textContent = "View Trade Offers";
    viewItem.addEventListener("click", function () {
      openTradeOffers(player.id);
      closeTradeMenu();
    });

    menu.append(offerItem, viewItem);

    section.append(toggle, menu);
    container.appendChild(section);

    toggle.addEventListener("click", function (event) {
      event.stopPropagation();
      if (tradeMenuPlayerId === player.id) {
        closeTradeMenu();
      } else {
        openTradeMenu(player.id, toggle, menu);
      }
    });
  }

  function openTradeMenu(playerId, toggle, menu) {
    if (tradeMenuPlayerId !== null && tradeMenuPlayerId !== playerId) {
      closeTradeMenu();
    }
    tradeMenuPlayerId = playerId;
    toggle.setAttribute("aria-expanded", "true");
    menu.hidden = false;
    const firstItem = menu.querySelector(".trade-menu-item:not(:disabled)");
    if (firstItem) firstItem.focus();
  }

  function closeTradeMenu() {
    if (tradeMenuPlayerId === null) return;
    const menu = document.getElementById("trade-menu-" + tradeMenuPlayerId);
    const toggle = document.getElementById("trade-menu-toggle-" + tradeMenuPlayerId);
    if (menu) menu.hidden = true;
    if (toggle) toggle.setAttribute("aria-expanded", "false");
    tradeMenuPlayerId = null;
  }

  function syncTradeMenus() {
    const game = state.game;
    if (!game) return;
    elements.players.querySelectorAll(".player-trade-menu-toggle").forEach(function (toggle) {
      const playerId = Number(toggle.dataset.playerId);
      const canTrade = canInitiateTrade(game, playerId);
      toggle.disabled = !canTrade || state.busy;
      const menu = document.getElementById("trade-menu-" + playerId);
      if (menu) {
        menu.querySelectorAll(".trade-menu-item").forEach(function (item) {
          if (item.textContent === "Offer Trade") {
            item.disabled = !canTrade || state.busy;
          }
        });
      }
    });
  }

  function openTradeForm(playerId) {
    const game = state.game;
    if (!game || state.busy) return;
    if (!canInitiateTrade(game, playerId)) {
      showMessage("You can only offer a trade while it is your turn and no trade is pending.", "error");
      return;
    }

    const content = document.getElementById("player-bank-content-" + playerId);
    if (!content) return;

    const tradeSection = content.querySelector(".player-trade-section");
    if (!tradeSection) return;

    const tradeContent = document.createElement("div");
    tradeContent.className = "trade-form-container";
    tradeContent.id = "trade-form-" + playerId;

    const closeBtn = createElement("button", "action-button action-button-small trade-form-close");
    closeBtn.type = "button";
    closeBtn.textContent = "Close";
    closeBtn.addEventListener("click", function () {
      closeTradeForm(playerId);
    });

    const header = createElement("div", "trade-form-header");
    header.appendChild(createElement("h4", "", "Offer Trade"));
    header.appendChild(closeBtn);

    tradeContent.appendChild(header);
    renderTradeForm(game, playerId, tradeContent);
    tradeSection.appendChild(tradeContent);

    const toggle = document.getElementById("trade-menu-toggle-" + playerId);
    if (toggle) toggle.setAttribute("aria-expanded", "false");
    const menu = document.getElementById("trade-menu-" + playerId);
    if (menu) menu.hidden = true;
    tradeMenuPlayerId = null;

    const firstField = tradeContent.querySelector("input, select, button");
    if (firstField) firstField.focus();
  }

  function closeTradeForm(playerId) {
    const tradeContent = document.getElementById("trade-form-" + playerId);
    if (tradeContent) {
      tradeContent.remove();
    }
    const toggle = document.getElementById("trade-menu-toggle-" + playerId);
    if (toggle) toggle.focus();
  }

  function openTradeOffers(playerId) {
    const game = state.game;
    if (!game) return;

    const content = document.getElementById("player-bank-content-" + playerId);
    if (!content) return;

    const tradeSection = content.querySelector(".player-trade-section");
    if (!tradeSection) return;

    const offersContent = document.createElement("div");
    offersContent.className = "trade-offers-container";
    offersContent.id = "trade-offers-" + playerId;

    const closeBtn = createElement("button", "action-button action-button-small trade-offers-close");
    closeBtn.type = "button";
    closeBtn.textContent = "Close";
    closeBtn.addEventListener("click", function () {
      closeTradeOffers(playerId);
    });

    const header = createElement("div", "trade-offers-header");
    header.appendChild(createElement("h4", "", "Trade Offers"));
    header.appendChild(closeBtn);

    offersContent.appendChild(header);
    renderTradeOffers(game, playerId, offersContent);
    tradeSection.appendChild(offersContent);

    const toggle = document.getElementById("trade-menu-toggle-" + playerId);
    if (toggle) toggle.setAttribute("aria-expanded", "false");
    const menu = document.getElementById("trade-menu-" + playerId);
    if (menu) menu.hidden = true;
    tradeMenuPlayerId = null;

    const firstItem = offersContent.querySelector("button, select");
    if (firstItem) firstItem.focus();
  }

  function closeTradeOffers(playerId) {
    const offersContent = document.getElementById("trade-offers-" + playerId);
    if (offersContent) {
      offersContent.remove();
    }
    const toggle = document.getElementById("trade-menu-toggle-" + playerId);
    if (toggle) toggle.focus();
  }

  function renderTradeOffers(game, playerId, container) {
    const pendingTrade = game.pendingTrade;
    const player = getPlayer(game, playerId);

    if (!pendingTrade) {
      container.appendChild(emptyState("No pending trade offers."));
      return;
    }

    const isProposer = pendingTrade.proposerId === playerId;
    const isReceiver = pendingTrade.receiverId === playerId;

    if (!isProposer && !isReceiver) {
      container.appendChild(emptyState("No pending trade offers for you."));
      return;
    }

    const otherId = isProposer ? pendingTrade.receiverId : pendingTrade.proposerId;
    const otherPlayer = getPlayer(game, otherId);

    const card = createElement("article", "trade-offer-card");
    card.appendChild(createElement("h5", "", isProposer ? "Your outgoing offer" : "Incoming offer from " + (otherPlayer ? otherPlayer.name : "Player " + otherId)));

    const terms = createElement("ul", "trade-terms");
    pendingTrade.propertySpaceIds.forEach(function (spaceId) {
      const property = propertyFor(spaceId);
      const item = document.createElement("li");
      item.textContent = (property ? property.name : spaceId) + " changes hands.";
      terms.appendChild(item);
    });
    if (pendingTrade.moneyProposerPays !== 0 || pendingTrade.moneyReceiverPays !== 0) {
      const item = document.createElement("li");
      if (isProposer) {
        item.textContent = "You pay $" + pendingTrade.moneyProposerPays
          + ", " + (otherPlayer ? otherPlayer.name : "they") + " pays $" + pendingTrade.moneyReceiverPays + ".";
      } else {
        item.textContent = (otherPlayer ? otherPlayer.name : "They") + " pays $" + pendingTrade.moneyProposerPays
          + ", you pay $" + pendingTrade.moneyReceiverPays + ".";
      }
      terms.appendChild(item);
    }
    if (pendingTrade.proposerCard) {
      const item = document.createElement("li");
      if (isProposer) {
        item.textContent = "You offer a Get Out of Pygame Free card (" + pendingTrade.proposerCard.deck + ").";
      } else {
        item.textContent = (otherPlayer ? otherPlayer.name : "They") + " offers a Get Out of Pygame Free card (" + pendingTrade.proposerCard.deck + ").";
      }
      terms.appendChild(item);
    }
    if (pendingTrade.receiverCard) {
      const item = document.createElement("li");
      if (isReceiver) {
        item.textContent = "You offer a Get Out of Pygame Free card (" + pendingTrade.receiverCard.deck + ").";
      } else {
        item.textContent = (otherPlayer ? otherPlayer.name : "They") + " offers a Get Out of Pygame Free card (" + pendingTrade.receiverCard.deck + ").";
      }
      terms.appendChild(item);
    }
    card.appendChild(terms);

    if (isReceiver) {
      const actions = createElement("div", "trade-offer-actions");
      const accept = document.createElement("button");
      accept.type = "button";
      accept.className = "action-button";
      accept.textContent = "Accept";
      accept.disabled = state.busy;
      accept.addEventListener("click", function () {
        respondToTrade(pendingTrade.tradeId, playerId, "accept");
      });
      const reject = document.createElement("button");
      reject.type = "button";
      reject.className = "action-button action-button-secondary";
      reject.textContent = "Reject";
      reject.disabled = state.busy;
      reject.addEventListener("click", function () {
        respondToTrade(pendingTrade.tradeId, playerId, "reject");
      });
      actions.append(accept, reject);
      card.appendChild(actions);
    } else if (isProposer) {
      const status = createElement("p", "trade-offer-status");
      status.textContent = "Waiting for " + (otherPlayer ? otherPlayer.name : "the other player") + " to respond...";
      card.appendChild(status);
      const actions = createElement("div", "trade-offer-actions");
      const cancel = document.createElement("button");
      cancel.type = "button";
      cancel.className = "action-button action-button-secondary";
      cancel.textContent = "Cancel Offer";
      cancel.disabled = state.busy;
      cancel.addEventListener("click", function () {
        respondToTrade(pendingTrade.tradeId, playerId, "cancel");
      });
      actions.appendChild(cancel);
      card.appendChild(actions);
    }

    container.appendChild(card);
  }

  function canInitiateTrade(game, playerId) {
    if (!game || game.phase !== "IN_PROGRESS" || game.pendingTrade) {
      return false;
    }
    if (game.activePlayerId !== playerId) {
      return false;
    }
    const player = getPlayer(game, playerId);
    if (!player || player.eliminated) {
      return false;
    }
    return game.players.some(function (other) {
      return other.id !== playerId && !other.eliminated;
    });
  }

  function renderTradeForm(game, initiatorId, container) {
    const initiator = getPlayer(game, initiatorId);
    if (!initiator) return;

    const receivers = game.players.filter(function (player) {
      return player.id !== initiatorId && !player.eliminated;
    });
    if (receivers.length === 0) {
      container.appendChild(emptyState("No other eligible player is available to trade with."));
      return;
    }

    const owned = game.properties.filter(function (property) {
      return property.ownerId === initiatorId
        && property.computers === 0
        && property.servers === 0;
    });
    const form = createElement("form", "trade-form");
    form.appendChild(createElement("h3", "panel-heading", "Propose a trade"));
    form.appendChild(createElement("p", "trade-initiator",
      "Initiating player: " + initiator.name));

    const receiverLabel = createElement("label", "trade-label", "Receiver");
    const receiverSelect = document.createElement("select");
    receiverSelect.className = "action-input";
    receivers.forEach(function (player) {
      const option = document.createElement("option");
      option.value = String(player.id);
      option.textContent = player.name + " ($" + player.balance + ")";
      receiverSelect.appendChild(option);
    });
    receiverLabel.appendChild(receiverSelect);
    form.appendChild(receiverLabel);

    const propertiesLabel = createElement("label", "trade-label", "Your properties with no buildings");
    const propertiesBox = document.createElement("div");
    propertiesBox.className = "trade-options";
    if (owned.length === 0) {
      propertiesBox.appendChild(emptyState("Own a property with no buildings to offer."));
    } else {
      owned.forEach(function (property) {
        const label = document.createElement("label");
        label.className = "trade-checkbox";
        const input = document.createElement("input");
        input.type = "checkbox";
        input.name = "properties";
        input.value = property.spaceId;
        label.append(input, document.createTextNode(" " + property.name));
        propertiesBox.appendChild(label);
      });
    }
    form.appendChild(propertiesLabel);
    form.appendChild(propertiesBox);

    if (owned.some(function (property) { return property.mortgaged; })) {
      form.appendChild(createElement("p", "action-text",
        "Offering a mortgaged property adds 10% mortgage interest for the receiver."));
    }

    const cashLabel = createElement("label", "trade-label", "Cash terms");
    const cashRow = document.createElement("div");
    cashRow.className = "trade-row";
    const youPayField = tradeNumberField("You pay");
    const receiverPaysField = tradeNumberField("Receiver pays");
    cashRow.append(youPayField.wrapper, receiverPaysField.wrapper);
    cashLabel.appendChild(cashRow);
    form.appendChild(cashLabel);

    const proposerCardLabel = createElement("label", "trade-label", "You offer a card");
    const proposerCardSelect = tradeCardSelect(initiator.heldCards || []);
    proposerCardLabel.appendChild(proposerCardSelect);
    form.appendChild(proposerCardLabel);

    const receiverCardLabel = createElement("label", "trade-label", "Receiver offers a card");
    const receiverCardSelect = tradeCardSelect([]);
    receiverCardLabel.appendChild(receiverCardSelect);
    form.appendChild(receiverCardLabel);

    function refreshReceiverCards() {
      const receiver = getPlayer(game, Number(receiverSelect.value));
      const held = receiver && receiver.heldCards ? receiver.heldCards : [];
      const current = receiverCardSelect.value;
      receiverCardSelect.replaceChildren();
      const none = document.createElement("option");
      none.value = "";
      none.textContent = "None";
      receiverCardSelect.appendChild(none);
      held.forEach(function (card) {
        const option = document.createElement("option");
        option.value = card.deck;
        option.textContent = card.deck + ": " + card.text;
        receiverCardSelect.appendChild(option);
      });
      if (held.some(function (card) { return card.deck === current; })) {
        receiverCardSelect.value = current;
      }
    }
    receiverSelect.addEventListener("change", refreshReceiverCards);
    refreshReceiverCards();

    const actionsRow = createElement("div", "trade-actions");
    const submit = document.createElement("button");
    submit.type = "submit";
    submit.className = "action-button";
    submit.textContent = "Offer trade";
    const close = document.createElement("button");
    close.type = "button";
    close.className = "action-button action-button-secondary";
    close.textContent = "Close";
    close.addEventListener("click", function () {
      closeTradeForm(initiatorId);
    });
    actionsRow.append(submit, close);
    form.appendChild(actionsRow);

    form.addEventListener("submit", function (event) {
      event.preventDefault();
      if (state.busy) return;
      const propertyIds = Array.from(form.querySelectorAll('input[name="properties"]:checked'))
        .map(function (input) { return input.value; });
      const proposerPays = Number(youPayField.input.value) || 0;
      const receiverPays = Number(receiverPaysField.input.value) || 0;
      const proposerCard = proposerCardSelect.value || null;
      const receiverCard = receiverCardSelect.value || null;
      if (propertyIds.length === 0 && proposerPays === 0 && receiverPays === 0
          && !proposerCard && !receiverCard) {
        showMessage("Add at least one property, cash amount, or card to the trade.", "error");
        return;
      }
      offerTrade(initiatorId, Number(receiverSelect.value), propertyIds,
        proposerPays, receiverPays, proposerCard, receiverCard);
    });

    container.appendChild(form);
  }

  const BANK_GROUPS = [
    { key: "repositories", label: "Repositories", matches: /^repository\d+\.png$/i },
    { key: "sprints", label: "Sprints", matches: /^sprint\d+\.png$/i },
    { key: "developerTools", label: "Developer tools", matches: /^(vscode|github)\.png$/i },
    { key: "other", label: "Other properties", matches: null }
  ];

  function heldCardsLabel(player) {
    const held = player.heldCards || [];
    if (held.length === 0) return "Not held";
    return "Held: " + held.map(function (card) {
      return card.deck + " — " + card.text;
    }).join("; ");
  }

  function appendBankGroups(content, game, player) {
    const buckets = {};
    BANK_GROUPS.forEach(function (group) { buckets[group.key] = []; });
    game.properties.filter(function (property) {
      return property.ownerId === player.id;
    }).forEach(function (property) {
      const artwork = spaceArtwork(property.spaceId);
      const group = BANK_GROUPS.find(function (candidate) {
        return candidate.matches && candidate.matches.test(artwork || "");
      }) || BANK_GROUPS[BANK_GROUPS.length - 1];
      buckets[group.key].push(property);
    });

    BANK_GROUPS.forEach(function (group) {
      const properties = buckets[group.key].sort(function (a, b) {
        return positionOf(a.spaceId) - positionOf(b.spaceId);
      });
      if (properties.length === 0) return;
      const section = createElement("section", "player-bank-group");
      section.appendChild(createElement("h4", "", group.label));
      const list = createElement("ul", "player-bank-card-list");
      properties.forEach(function (property) {
        list.appendChild(bankCardItem(game, property));
      });
      section.appendChild(list);
      content.appendChild(section);
    });
  }

  function appendPropertyManagement(container, game, player) {
    const canManage = game.phase === "IN_PROGRESS" && game.activePlayerId === player.id;
    const owned = game.properties.filter(function (property) {
      return property.ownerId === player.id;
    });

    if (owned.length === 0) return;

    const section = createElement("section", "player-property-management");
    section.appendChild(createElement("h4", "", "Property Management"));

    owned.forEach(function (property) {
      const row = createElement("article", "property-row");
      const info = createElement("div", "property-info");
      info.appendChild(createElement("h5", "", property.name));
      info.appendChild(createElement("p", "property-status",
        "Computers: " + property.computers +
        " · Servers: " + property.servers +
        " · " + (property.mortgaged ? "Mortgaged" : "Not mortgaged")));
      row.appendChild(info);

      if (canManage) {
        const controls = createElement("div", "property-controls");
        if (property.mortgaged) {
          appendActionButton(controls, "Unmortgage", function () {
            unmortgageProperty(property.spaceId);
          }, "small secondary");
        } else if (property.sprint || property.utility) {
          if (property.computers === 0 && property.servers === 0 && property.mortgageValue >= 0) {
            appendActionButton(controls, "Mortgage", function () {
              mortgageProperty(property.spaceId);
            }, "small");
          }
        } else if (property.computers > 0 && property.computers < 4) {
          appendActionButton(controls, "Build computer (" + formatMoney(property.computerCost) + ")", function () {
            buildComputer(property.spaceId);
          }, "small");
          appendActionButton(controls, "Sell computer ($" + Math.round(property.computerCost / 2) + ")", function () {
            sellComputer(property.spaceId);
          }, "small secondary");
        } else if (property.computers === 4 && property.servers === 0) {
          appendActionButton(controls, "Build server (" + formatMoney(property.serverCost) + ")", function () {
            buildServer(property.spaceId);
          }, "small");
        } else if (property.servers === 1) {
          appendActionButton(controls, "Sell server (to 4 computers, $" + Math.round(property.serverCost / 2) + ")", function () {
            sellServer(property.spaceId);
          }, "small secondary");
        } else if (property.computers === 0 && property.servers === 0 && property.mortgageValue >= 0) {
          appendActionButton(controls, "Mortgage", function () {
            mortgageProperty(property.spaceId);
          }, "small secondary");
        }
        row.appendChild(controls);
      }

      section.appendChild(row);
    });

    container.appendChild(section);
  }

  function bankCardItem(game, property, isBankView) {
    const item = createElement("li", "player-bank-card");
    const artwork = spaceArtwork(property.spaceId);
    if (!artwork) {
      const button = createElement("button", "player-bank-card-button");
      button.type = "button";
      button.textContent = property.name + " (no card artwork)";
      button.addEventListener("click", function () {
        selectSpace(property.spaceId);
      });
      item.appendChild(button);
      return item;
    }

    const button = createElement("button", "player-bank-card-button");
    button.type = "button";
    button.setAttribute("aria-label", "View " + property.name + " card image enlarged");
    const image = document.createElement("img");
    image.alt = "Card artwork for " + property.name;
    image.loading = "lazy";
    image.src = "assets/raw/" + artwork;
    image.addEventListener("error", function () {
      if (image.getAttribute("src") !== "assets/raw/" + artwork) return;
      image.style.display = "none";
      item.appendChild(createElement("span", "player-bank-card-image-fallback",
        "Card image unavailable: " + property.name));
    });
    button.appendChild(image);
    button.addEventListener("click", function () {
      openCardViewer(property.name, "assets/raw/" + artwork, propertyCaption(game, property), button);
    });
    item.appendChild(button);

    if (isBankView) {
      const price = createElement("span", "bank-card-price");
      price.textContent = formatMoney(property.purchasePrice);
      item.appendChild(price);
    }

    return item;
  }

  function propertyCaption(game, property) {
    const owner = getPlayer(game, property.ownerId);
    return "Owner: " + (owner ? owner.name : "Player " + property.ownerId) +
      " · Computers: " + property.computers +
      " · Servers: " + property.servers +
      " · " + (property.mortgaged ? "Mortgaged" : "Not mortgaged");
  }

  function positionOf(spaceId) {
    const space = state.spacesById.get(spaceId);
    return space && Number.isInteger(space.position) ? space.position : Number.MAX_SAFE_INTEGER;
  }

  function playerDetail(label, value) {
    const row = createElement("div", "player-detail-row");
    row.appendChild(createElement("span", "", label));
    row.appendChild(createElement("strong", "", value));
    return row;
  }

  function renderActions(game) {
    elements.actions.replaceChildren();

    if (game.phase === "TURN_ORDER_PENDING") {
      const text = document.createElement("p");
      text.className = "action-text";
      text.textContent = "Roll for turn order. Each player must roll before the game starts.";
      elements.actions.appendChild(text);
      appendTurnOrderRolls(elements.actions, game);
      const next = game.players.find(function (player) {
        return !hasTurnOrderRoll(game, player.id);
      });
      if (next) {
        appendActionButton(elements.actions, "Roll for turn order — " + next.name, function () {
          rollTurnOrder(next.id);
        });
      } else {
        const waiting = document.createElement("p");
        waiting.className = "action-text";
        waiting.textContent = "Waiting for the remaining turn-order rolls.";
        elements.actions.appendChild(waiting);
      }
      return;
    }

    if (game.phase === "TURN_ORDER_TIE_UNRESOLVED") {
      const text = document.createElement("p");
      text.className = "action-text";
      text.textContent = "The initial rolls are tied. The Rulebook does not define a tie-breaker, so re-roll the tied players.";
      elements.actions.appendChild(text);
      appendActionButton(elements.actions, "Re-roll tied players", function () {
        rerollTiedTurnOrder();
      });
      return;
    }

    if (game.phase === "AUCTION" && game.pendingAuction) {
      renderAuctionActions(game.pendingAuction, game);
      return;
    }
    if (game.phase === "TRADE" && game.pendingTrade) {
      renderTradeActions(game.pendingTrade, game);
      return;
    }
    if (game.phase === "LANDING_BLOCKED" && game.pendingLanding) {
      renderPendingActions(game.pendingLanding, game);
      return;
    }

    if (game.phase === "PYGAME_BAIL_REQUIRED") {
      const text = document.createElement("p");
      text.className = "action-text";
      text.textContent = game.blocker || "The active player must pay the Pygame bail.";
      elements.actions.appendChild(text);
      appendActionButton(elements.actions, "Pay Pygame bail", function () {
        payPygameBail();
      });
      return;
    }

    if (game.phase === "IN_PROGRESS") {
      const active = getPlayer(game, game.activePlayerId);
      const text = document.createElement("p");
      text.className = "action-text";
      text.textContent = (active ? active.name : "The active player") + " must roll the dice.";
      elements.actions.appendChild(text);
      appendActionButton(elements.actions, "Roll dice", function () {
        rollForTurn();
      });
      return;
    }

    const fallback = document.createElement("p");
    fallback.className = "action-text";
    fallback.textContent = "The game is waiting for a valid turn state.";
    elements.actions.appendChild(fallback);
  }

  function appendTurnOrderRolls(container, game) {
    const list = document.createElement("ul");
    list.className = "roll-list";
    game.players.forEach(function (player) {
      const roll = game.turnOrderRolls[String(player.id)];
      const item = document.createElement("li");
      item.textContent = player.name + ": " + (roll ? roll.total : "not rolled");
      list.appendChild(item);
    });
    container.appendChild(list);
  }

  function renderAuctionActions(auction, game) {
    const property = propertyFor(auction.spaceId);
    const title = document.createElement("p");
    title.className = "action-text";
    title.textContent = "Auction for " + (property ? property.name : auction.spaceId)
      + ". Current bid: $" + auction.currentBid
      + (auction.hasBid() ? " by player " + auction.highestBidderId : " (starting bid $" + auction.startingBid + ").");
    elements.actions.appendChild(title);

    const eligible = auction.requiredPlayerIds.filter(function (id) {
      return !auction.actedPlayerIds.includes(id);
    });
    if (eligible.length === 0) {
      const done = document.createElement("p");
      done.className = "action-text";
      done.textContent = "All players have acted; the auction is resolving.";
      elements.actions.appendChild(done);
      return;
    }

    const selector = document.createElement("select");
    selector.className = "action-input";
    const defaultId = eligible.includes(game.activePlayerId) ? game.activePlayerId : eligible[0];
    eligible.forEach(function (id) {
      const option = document.createElement("option");
      option.value = String(id);
      const player = getPlayer(game, id);
      option.textContent = "Player " + id + (player ? " ($" + player.balance + ")" : "");
      selector.appendChild(option);
    });
    selector.value = String(defaultId);
    elements.actions.appendChild(selector);

    const amount = document.createElement("input");
    amount.type = "number";
    amount.className = "action-input";
    amount.min = String(auction.hasBid ? auction.currentBid + 1 : auction.startingBid);
    amount.step = "1";
    elements.actions.appendChild(amount);

    const bidButton = document.createElement("button");
    bidButton.type = "button";
    bidButton.className = "action-button";
    bidButton.textContent = "Bid";
    const dropButton = document.createElement("button");
    dropButton.type = "button";
    dropButton.className = "action-button action-button-secondary";
    dropButton.textContent = "Drop out";

    function refreshBid() {
      const player = getPlayer(game, Number(selector.value));
      const minimum = auction.hasBid ? auction.currentBid + 1 : auction.startingBid;
      const maximum = player ? player.balance : 0;
      amount.min = String(minimum);
      amount.max = String(maximum);
      const current = Number(amount.value);
      amount.value = String(Math.max(minimum, Math.min(Number.isFinite(current) ? current : minimum, maximum)));
      const acted = auction.actedPlayerIds.includes(Number(selector.value));
      bidButton.disabled = acted || maximum < minimum;
      dropButton.disabled = acted;
    }

    selector.addEventListener("change", refreshBid);
    bidButton.addEventListener("click", function () {
      placeAuctionBid(Number(selector.value), auction.spaceId, Number(amount.value));
    });
    dropButton.addEventListener("click", function () {
      dropAuctionBid(Number(selector.value), auction.spaceId);
    });
    elements.actions.append(bidButton, dropButton);
    refreshBid();
  }

  function renderTradeActions(trade, game) {
    const proposer = getPlayer(game, trade.proposerId);
    const receiver = getPlayer(game, trade.receiverId);
    const text = createElement("p", "action-text",
      "Pending trade: " + (proposer ? proposer.name : "Player " + trade.proposerId)
      + " proposes a trade with "
      + (receiver ? receiver.name : "Player " + trade.receiverId) + ".");
    elements.actions.appendChild(text);

    const terms = createElement("ul", "trade-terms");
    trade.propertySpaceIds.forEach(function (spaceId) {
      const property = propertyFor(spaceId);
      const item = document.createElement("li");
      item.textContent = (property ? property.name : spaceId) + " changes hands.";
      terms.appendChild(item);
    });
    if (trade.moneyProposerPays !== 0 || trade.moneyReceiverPays !== 0) {
      const item = document.createElement("li");
      item.textContent = "Proposer pays $" + trade.moneyProposerPays
        + ", receiver pays $" + trade.moneyReceiverPays + ".";
      terms.appendChild(item);
    }
    if (trade.proposerCard) {
      const item = document.createElement("li");
      item.textContent = "Proposer offers a Get Out of Pygame Free card ("
        + trade.proposerCard.deck + ").";
      terms.appendChild(item);
    }
    if (trade.receiverCard) {
      const item = document.createElement("li");
      item.textContent = "Receiver offers a Get Out of Pygame Free card ("
        + trade.receiverCard.deck + ").";
      terms.appendChild(item);
    }
    elements.actions.appendChild(terms);

    const selector = document.createElement("select");
    selector.className = "action-input";
    [trade.proposerId, trade.receiverId].forEach(function (id) {
      const option = document.createElement("option");
      option.value = String(id);
      const player = getPlayer(game, id);
      option.textContent = player ? player.name : "Player " + id;
      selector.appendChild(option);
    });
    selector.value = String(trade.proposerId);
    elements.actions.appendChild(selector);

    const accept = document.createElement("button");
    accept.type = "button";
    accept.className = "action-button";
    accept.textContent = "Accept trade";
    const reject = document.createElement("button");
    reject.type = "button";
    reject.className = "action-button action-button-secondary";
    reject.textContent = "Reject trade";
    const cancel = document.createElement("button");
    cancel.type = "button";
    cancel.className = "action-button action-button-secondary";
    cancel.textContent = "Cancel trade";
    const actor = function () { return Number(selector.value); };
    accept.addEventListener("click", function () {
      respondToTrade(trade.tradeId, actor(), "accept");
    });
    reject.addEventListener("click", function () {
      respondToTrade(trade.tradeId, actor(), "reject");
    });
    cancel.addEventListener("click", function () {
      respondToTrade(trade.tradeId, actor(), "cancel");
    });
    elements.actions.append(selector, accept, reject, cancel);
  }

  function respondToTrade(tradeId, playerId, action) {
    return runAction("api/game/trades/" + encodeURIComponent(tradeId) + "/" + action,
      { tradeId: tradeId, playerId: playerId });
  }

  function tradeNumberField(labelText) {
    const wrapper = document.createElement("label");
    wrapper.className = "trade-field";
    wrapper.textContent = labelText;
    const input = document.createElement("input");
    input.type = "number";
    input.min = "0";
    input.step = "1";
    input.value = "0";
    wrapper.appendChild(input);
    return { wrapper: wrapper, input: input };
  }

  function tradeCardSelect(heldCards) {
    const select = document.createElement("select");
    select.className = "action-input";
    const none = document.createElement("option");
    none.value = "";
    none.textContent = "None";
    select.appendChild(none);
    heldCards.forEach(function (card) {
      const option = document.createElement("option");
      option.value = card.deck;
      option.textContent = card.deck + ": " + card.text;
      select.appendChild(option);
    });
    return select;
  }

  function offerTrade(proposerId, receiverId, propertySpaceIds, moneyProposerPays,
      moneyReceiverPays, proposerCardDeck, receiverCardDeck) {
    return runAction("api/game/trades", {
      proposerId: proposerId,
      receiverId: receiverId,
      propertySpaceIds: propertySpaceIds,
      moneyProposerPays: moneyProposerPays,
      moneyReceiverPays: moneyReceiverPays,
      proposerCardDeck: proposerCardDeck,
      receiverCardDeck: receiverCardDeck
    });
  }

  function renderPendingActions(pending, game) {
    const text = document.createElement("p");
    text.className = "action-text";
    text.textContent = pending.blocker || "The landing needs a decision.";
    elements.actions.appendChild(text);

    if (pending.spaceType === "TAX" && pending.spaceId === "east-08") {
      const active = getPlayer(game, game.activePlayerId);
      if (active && active.balance >= 75) {
        appendActionButton(elements.actions, "Pay FRANKLIN TAX ($75)", function () {
          payFranklinTax();
        });
      } else {
        const raise = document.createElement("p");
        raise.className = "action-text";
        raise.textContent = "You need $75 for FRANKLIN TAX. Mortgage or sell property to raise funds, then pay.";
        elements.actions.appendChild(raise);
      }
      return;
    }

    if (pending.spaceType === "TAX" && pending.spaceId === "south-04") {
      const choice = document.createElement("p");
      choice.className = "action-text";
      choice.textContent = "Choose how to pay SYN-TAX.";
      elements.actions.appendChild(choice);
      appendActionButton(elements.actions, "Pay the flat amount", function () {
        paySynTax(true);
      });
      appendActionButton(elements.actions, "Pay the percentage", function () {
        paySynTax(false);
      }, "secondary");
      return;
    }

    if (pending.spaceType === "CHANCE") {
      appendActionButton(elements.actions, "Draw Chance card", function () {
        drawChanceCard();
      });
      return;
    }

    if (pending.spaceType === "COMMUNITY_CHEST") {
      appendActionButton(elements.actions, "Draw Community Chest card", function () {
        drawCommunityChestCard();
      });
      return;
    }

    if (pending.spaceType === "RAILROAD") {
      const note = document.createElement("p");
      note.className = "action-text";
      note.textContent = "This Sprint can be bought at its listed price or declined into an auction.";
      elements.actions.appendChild(note);
      return;
    }

    const property = propertyFor(pending.spaceId);
    const purchasable = property && property.ownerId === null &&
      (property.sprint || property.utility || property.colorGroup);
    if (purchasable) {
      const active = getPlayer(game, game.activePlayerId);
      if (active && active.balance < property.purchasePrice) {
        const insufficient = document.createElement("p");
        insufficient.className = "action-text";
        insufficient.textContent = "The active player does not have enough money to buy this property.";
        elements.actions.appendChild(insufficient);
        appendActionButton(elements.actions, "Decide not to buy", function () {
          declinePropertyPurchase();
        }, "secondary");
      } else {
        appendActionButton(elements.actions, "Buy property", function () {
          purchaseProperty();
        });
        appendActionButton(elements.actions, "Decide not to buy", function () {
          declinePropertyPurchase();
        }, "secondary");
      }
      return;
    }

    const fallback = document.createElement("p");
    fallback.className = "action-text";
    fallback.textContent = "This landing has no additional action.";
    elements.actions.appendChild(fallback);
  }

  function renderTokens(game) {
    elements.tokens.replaceChildren();
    if (!game) {
      return;
    }
    game.players.forEach(function (player) {
      const space = state.spacesByPosition.get(player.position);
      const boardSpace = space ? boardSpaceById(space.id) : null;
      if (!space || !boardSpace) {
        return;
      }
      const edges = boardSpace.edges;
      const token = document.createElement("div");
      token.className = "board-token" + (player.id === game.activePlayerId ? " is-active" : "");
      token.title = player.name;
      token.style.left = (((edges[0] + (edges[2] - edges[0]) / 2) / IMAGE_WIDTH) * 100) + "%";
      token.style.top = (((edges[1] + (edges[3] - edges[1]) / 2) / IMAGE_HEIGHT) * 100) + "%";
      const image = document.createElement("img");
      image.src = PIECE_IMAGES[player.pieceId] || "";
      image.alt = "";
      token.appendChild(image);
      elements.tokens.appendChild(token);
    });
  }

  function renderDetails() {
    const spaceId = state.selectedSpaceId;
    if (!spaceId) {
      elements.details.hidden = false;
      elements.details.replaceChildren(emptyState("Select a board space to inspect it."));
      return;
    }

    const meta = state.spacesById.get(spaceId);
    const boardSpace = boardSpaceById(spaceId);
    const name = (meta && meta.label) || (boardSpace && boardSpace.label) || spaceId;
    const type = meta ? meta.type : (boardSpace && boardSpace.type) || "";
    const position = meta ? meta.position : null;
    const property = state.game ? propertyFor(spaceId) : null;
    const fragment = document.createDocumentFragment();

    fragment.appendChild(createElement("h3", "", name));
    fragment.appendChild(createElement("p", "space-id",
      "Space " + (position != null ? position + 1 : "?") + " · " +
      (TYPE_LABELS[type] || type || "Unknown")));

    if (property) {
      const owner = state.game ? getPlayer(state.game, property.ownerId) : null;
      fragment.appendChild(detailLine("Owner", owner ? owner.name : "Unowned"));
      fragment.appendChild(detailLine("Purchase price", formatCost(property.purchasePrice)));
      fragment.appendChild(detailLine("Mortgage value", formatCost(property.mortgageValue)));
      fragment.appendChild(detailLine("Computer cost", formatCost(property.computerCost)));
      fragment.appendChild(detailLine("Server cost", formatCost(property.serverCost)));
      fragment.appendChild(detailLine("Computers / servers",
        property.computers + " / " + property.servers));
      fragment.appendChild(detailLine("Mortgaged", property.mortgaged ? "Yes" : "No"));
    } else if (type === "CHANCE" || type === "COMMUNITY_CHEST") {
      fragment.appendChild(createElement("p", "",
        "Draw a Chance or Community Chest card when you land here."));
    } else if (type === "TAX") {
      fragment.appendChild(createElement("p", "", "Resolve the tax when you land here."));
    } else if (type === "PROPERTY" || type === "RAILROAD" || type === "UTILITY") {
      fragment.appendChild(createElement("p", "",
        "This property is not available in the current property registry."));
    } else {
      fragment.appendChild(createElement("p", "", "This space has no purchase or ownership data."));
    }

    const artwork = spaceArtwork(spaceId);
    if (artwork) {
      const art = createElement("div", "card-art");
      const image = document.createElement("img");
      image.src = "assets/raw/" + artwork;
      image.alt = name + " card artwork";
      image.loading = "lazy";
      const viewButton = document.createElement("button");
      viewButton.type = "button";
      viewButton.className = "action-button action-button-small";
      viewButton.textContent = "View full size";
      viewButton.addEventListener("click", function () {
        openCardViewer(name, "assets/raw/" + artwork, null, viewButton);
      });
      art.append(image, viewButton);
      fragment.appendChild(art);
    } else {
      fragment.appendChild(createElement("p", "placeholder",
        "No property-card artwork is available for this space."));
    }

    elements.details.replaceChildren(fragment);
    elements.details.hidden = false;
  }

  function openCardViewer(title, src, caption, trigger) {
    viewerTrigger = trigger || document.activeElement;
    elements.viewerTitle.textContent = title;
    elements.viewerCaption.textContent = caption || "";
    elements.viewerCaption.hidden = !caption;
    elements.viewerFallback.hidden = true;
    elements.viewerImage.hidden = false;
    elements.viewerImage.removeAttribute("src");
    elements.viewerImage.alt = title + " artwork";
    if (src) {
      elements.viewerImage.src = src;
    }
    elements.viewer.hidden = false;
    elements.viewerClose.focus();
  }

  function closeCardViewer() {
    if (elements.viewer.hidden) return;
    elements.viewer.hidden = true;
    elements.viewerImage.removeAttribute("src");
    elements.viewerImage.hidden = false;
    elements.viewerCaption.textContent = "";
    elements.viewerCaption.hidden = true;
    elements.viewerFallback.hidden = true;
    const trigger = viewerTrigger;
    viewerTrigger = null;
    if (trigger && trigger.isConnected) {
      trigger.focus();
    }
  }

  function getPlayer(game, id) {
    if (id == null || !game) {
      return null;
    }
    return game.players.find(function (player) {
      return player.id === id;
    }) || null;
  }

  function propertyFor(spaceId) {
    if (!state.game) {
      return null;
    }
    return state.game.properties.find(function (property) {
      return property.spaceId === spaceId;
    }) || null;
  }

  function manifestSpace(spaceId) {
    return state.spacesById.get(spaceId) || null;
  }

  function boardSpaceById(spaceId) {
    return state.boardSpaces.find(function (space) {
      return space.id === spaceId;
    }) || null;
  }

  function spaceArtwork(spaceId) {
    const meta = manifestSpace(spaceId);
    const boardSpace = boardSpaceById(spaceId);
    return (meta && meta.artwork) || (boardSpace && boardSpace.card) || null;
  }

  function spaceLabel(position) {
    const space = state.spacesByPosition.get(position);
    return space ? space.label : "Space " + position;
  }

  function formatMoney(value) {
    return "$" + Number(value).toLocaleString("en-US");
  }

  function formatCost(value) {
    return Number(value) >= 0 ? formatMoney(value) : "Not available";
  }

  function hasTurnOrderRoll(game, playerId) {
    return Object.prototype.hasOwnProperty.call(game.turnOrderRolls, String(playerId));
  }

  function createElement(tagName, className, text) {
    const element = document.createElement(tagName);
    if (className) {
      element.className = className;
    }
    if (text !== undefined) {
      element.textContent = text;
    }
    return element;
  }

  function detailLine(label, value) {
    const row = createElement("p", "detail-line");
    row.appendChild(createElement("span", "", label));
    row.appendChild(createElement("strong", "", value));
    return row;
  }

  function appendText(container, text) {
    container.appendChild(createElement("p", "action-text", text));
  }

  function appendActionButton(container, label, handler, variant) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "action-button";
    if (variant === "small") {
      button.classList.add("action-button-small");
    }
    if (variant === "secondary" || variant === "small secondary") {
      button.classList.add("action-button-secondary");
    }
    button.textContent = label;
    button.addEventListener("click", handler);
    container.appendChild(button);
    return button;
  }

  function partyName(party, game) {
    if (!party) {
      return "Unknown";
    }
    if (party.kind === "BANK") {
      return "Bank";
    }
    const player = getPlayer(game, party.playerId);
    return player ? player.name : "Player " + party.playerId;
  }

  function showActionResult(result) {
    const game = result.game || state.game;
    const fragment = document.createDocumentFragment();
    fragment.appendChild(createElement("h3", "panel-heading", "Action result"));

    if (result.outcome) {
      fragment.appendChild(createElement("p", "",
        (OUTCOME_LABELS[result.outcome] || result.outcome) + "."));
    }
    if (result.roll) {
      fragment.appendChild(createElement("p", "",
        "Roll: " + result.roll.total + " (" + result.roll.firstDie + " + " +
        result.roll.secondDie + ")."));
    }
    if (result.goSalaryAwarded) {
      fragment.appendChild(createElement("p", "", "Collected GO salary."));
    }
    if (result.transactions && result.transactions.length > 0) {
      const list = document.createElement("ul");
      list.className = "transaction-list";
      result.transactions.forEach(function (transaction) {
        const item = document.createElement("li");
        item.textContent = partyName(transaction.payer, game) + " → " +
          partyName(transaction.recipient, game) + " " +
          formatMoney(transaction.amount) + " (" +
          (REASON_LABELS[transaction.reason] || transaction.reason) + ").";
        list.appendChild(item);
      });
      fragment.appendChild(list);
    }
    if (game && game.pendingLanding) {
      fragment.appendChild(createElement("p", "message-note",
        "Blocked: " + game.pendingLanding.blocker));
    }
    if (game && game.pendingPygameBail) {
      fragment.appendChild(createElement("p", "message-note", "Pygame bail required."));
    }
    if (game && game.pendingAuction) {
      fragment.appendChild(createElement("p", "message-note",
        "Auction in progress for " + game.pendingAuction.spaceId
        + " (current bid $" + game.pendingAuction.currentBid + ")."));
    }
    if (game && game.pendingTrade) {
      fragment.appendChild(createElement("p", "message-note",
        "Trade pending between player " + game.pendingTrade.proposerId
        + " and player " + game.pendingTrade.receiverId + "."));
    }
    if (result.extraRollAvailable) {
      fragment.appendChild(createElement("p", "message-note",
        "The active player may roll again."));
    }

    elements.message.replaceChildren(fragment);
    elements.message.className = "message message-success";
    elements.message.hidden = false;
  }

  function showMessage(text, type) {
    elements.message.textContent = text;
    elements.message.className = "message message-" + (type || "info");
    elements.message.hidden = false;
  }

  async function apiRequest(url, options) {
    const response = await fetch(url, options);
    let payload = null;
    try {
      payload = await response.json();
    } catch (error) {
      payload = null;
    }
    if (!response.ok) {
      const error = new Error(payload && payload.message
        ? payload.message
        : "The request failed with status " + response.status + ".");
      error.code = payload && payload.code;
      error.status = response.status;
      throw error;
    }
    return payload;
  }

  function postJson(url, body) {
    return apiRequest(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body)
    });
  }

  async function refresh(options) {
    try {
      state.game = await apiRequest("api/game");
      render();
      return true;
    } catch (error) {
      if (error.status === 404) {
        state.game = null;
        render();
        showMessage("No game is in progress. Start a new game from the main menu.", "info");
        return false;
      }
      if (!options || !options.silent) {
        showMessage("Could not load the game: " + error.message, "error");
      }
      return false;
    }
  }

  async function runAction(url, body) {
    if (state.busy) {
      return;
    }
    state.busy = true;
    setControlsDisabled(true);
    try {
      const result = await postJson(url, body);
      applyActionResult(result);
    } catch (error) {
      showMessage(error.message || "The action could not be completed.", "error");
      await refresh({ silent: true });
    } finally {
      state.busy = false;
      setControlsDisabled(false);
    }
  }

  function applyActionResult(result) {
    if (result.game) {
      state.game = result.game;
    } else if (result.phase) {
      state.game = result;
    }
    if (result.outcome || result.roll || result.transactions) {
      showActionResult(result);
    } else {
      showMessage("Turn order updated.", "success");
    }
    render();
  }

  function setControlsDisabled(disabled) {
    elements.newGame.disabled = disabled;
    elements.actions.querySelectorAll("button").forEach(function (button) {
      button.disabled = disabled;
    });
    elements.players.querySelectorAll(
      ".trade-form-container input, .trade-form-container select, .trade-form-container button, .trade-offers-container button"
    ).forEach(function (control) {
      control.disabled = disabled;
    });
    if (disabled) {
      elements.players.querySelectorAll(".player-trade-menu-toggle").forEach(function (toggle) {
        toggle.disabled = true;
      });
    } else {
      syncTradeMenus();
    }
  }

  function rollForTurn() {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/roll");
  }

  function rollTurnOrder(playerId) {
    return runAction("api/game/turn-order-rolls/" + playerId);
  }

  function rerollTiedTurnOrder() {
    return runAction("api/game/turn-order-rolls/re-roll-tied");
  }

  function purchaseProperty() {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/purchase-property");
  }

  function declinePropertyPurchase() {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/decline-property");
  }

  function placeAuctionBid(playerId, spaceId, amount) {
    return runAction("api/game/auction/bid", { playerId: playerId, spaceId: spaceId, amount: amount });
  }

  function dropAuctionBid(playerId, spaceId) {
    return runAction("api/game/auction/drop", { playerId: playerId, spaceId: spaceId });
  }

  function payFranklinTax() {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/tax/franklin", {});
  }

  function paySynTax(payFlat) {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/tax/syn-tax",
      { payFlat: payFlat });
  }

  function drawChanceCard() {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/cards/chance");
  }

  function drawCommunityChestCard() {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/cards/community-chest");
  }

  function payPygameBail() {
    return runAction("api/game/turns/" + state.game.activePlayerId + "/pygame/pay-bail");
  }

  function buildComputer(spaceId) {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/build/computer", { spaceId: spaceId });
  }

  function buildServer(spaceId) {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/build/server", { spaceId: spaceId });
  }

  function sellComputer(spaceId) {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/build/sell-computer", { spaceId: spaceId });
  }

  function sellServer(spaceId) {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/build/sell-server", { spaceId: spaceId });
  }

  function mortgageProperty(spaceId) {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/mortgage", { spaceId: spaceId });
  }

  function unmortgageProperty(spaceId) {
    return runAction("api/game/turns/" + state.game.activePlayerId +
      "/unmortgage", { spaceId: spaceId });
  }

  document.addEventListener("DOMContentLoaded", init);
})();