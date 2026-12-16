(function () {
  "use strict";

  const imageWidth = 947;
  const imageHeight = 948;
  const spaces = window.STAMonopolyBoardSpaces;
  const boardStage = document.getElementById("board-stage");
  const boardImage = boardStage.querySelector(".board-image");
  const panel = document.getElementById("space-details");
  const prompt = document.getElementById("selection-prompt");
  const detailTitle = document.getElementById("detail-title");
  const detailId = document.getElementById("detail-id");
  const cardImage = document.getElementById("property-card");
  const cardPlaceholder = document.getElementById("card-placeholder");
  let selectedButton = null;
  let selectedSpace = null;
  let boardUnavailable = false;

  function showBoardArtworkUnavailable() {
    if (!boardUnavailable) {
      boardUnavailable = true;
      const boardArtworkAlert = document.createElement("p");
      boardArtworkAlert.setAttribute("role", "alert");
      boardArtworkAlert.className = "board-artwork-alert";
      boardArtworkAlert.textContent = "Board artwork is unavailable. Board spaces cannot be selected.";
      boardStage.parentElement.parentElement.insertBefore(
        boardArtworkAlert,
        boardStage.parentElement
      );
    }

    boardStage.querySelectorAll(".board-space").forEach(function (button) {
      button.disabled = true;
    });
  }

  function spaceName(space) {
    return space.label || "Unverified board space " + space.id;
  }

  function setCardPlaceholder(message) {
    cardImage.hidden = true;
    cardPlaceholder.textContent = message;
    cardPlaceholder.hidden = false;
  }

  function setCard(space) {
    if (!space.card) {
      setCardPlaceholder("No verified property-card artwork is available for this space.");
      return;
    }

    cardImage.hidden = false;
    cardPlaceholder.hidden = true;
    cardImage.alt = "Verified property-card artwork for " + spaceName(space);
    cardImage.src = "assets/raw/" + space.card;
  }

  function selectSpace(space, button) {
    if (selectedButton) {
      selectedButton.setAttribute("aria-pressed", "false");
    }

    selectedButton = button;
    selectedSpace = space;
    selectedButton.setAttribute("aria-pressed", "true");
    prompt.hidden = true;
    detailTitle.textContent = spaceName(space);
    detailId.textContent = "Board space ID: " + space.id;
    panel.hidden = false;
    setCard(space);
  }

  function addSpaceButton(space) {
    const [left, top, right, bottom] = space.edges;
    const button = document.createElement("button");
    const name = spaceName(space);

    button.type = "button";
    button.className = "board-space";
    button.setAttribute("aria-label", name + " (" + space.id + ")");
    button.setAttribute("aria-pressed", "false");
    button.title = name;
    button.style.left = (left / imageWidth) * 100 + "%";
    button.style.top = (top / imageHeight) * 100 + "%";
    button.style.width = ((right - left) / imageWidth) * 100 + "%";
    button.style.height = ((bottom - top) / imageHeight) * 100 + "%";
    button.disabled = boardUnavailable;
    button.addEventListener("click", function () {
      selectSpace(space, button);
    });
    boardStage.appendChild(button);
  }

  const playerBankEntries = document.getElementById("player-bank-entries");
  const playerBankHeading = document.getElementById("player-bank-heading");
  const groupDefinitions = [
    ["repositories", "Repositories"],
    ["sprints", "Sprints"],
    ["developerTools", "Developer tools"]
  ];
  const illustrativePlaceholderState = {
    players: [
      {
        id: "illustrative-player-1",
        name: "Player One",
        isYou: true,
        money: 1500,
        owned: {
          repositories: ["Illustrative repository"],
          sprints: ["Illustrative sprint"],
          developerTools: []
        },
        holdsGetOutOfPygameFreeCard: true,
        eliminated: false
      },
      {
        id: "illustrative-player-2",
        name: "Player Two",
        isYou: false,
        money: 1200,
        owned: {
          repositories: [],
          sprints: ["Illustrative sprint"],
          developerTools: ["Illustrative developer tool"]
        },
        holdsGetOutOfPygameFreeCard: false,
        eliminated: false
      },
      {
        id: "illustrative-player-3",
        name: "Player Three",
        isYou: false,
        money: 0,
        owned: {
          repositories: [],
          sprints: [],
          developerTools: []
        },
        holdsGetOutOfPygameFreeCard: false,
        eliminated: true
      }
    ],
    bank: {
      available: {
        repositories: ["Illustrative repository"],
        sprints: [],
        developerTools: ["Illustrative developer tool"]
      },
      illustrativeEquipment: {
        computers: 2,
        servers: 1
      }
    }
  };
  let currentPlayerBankState = null;
  let expandedEntry = null;

  function isRecord(value) {
    return value !== null && typeof value === "object" && !Array.isArray(value);
  }

  function requireRecord(value, path) {
    if (!isRecord(value)) {
      throw new TypeError(path + " must be an object.");
    }
  }

  function requireStringArray(value, path) {
    if (!Array.isArray(value) || value.some(function (item) {
      return typeof item !== "string";
    })) {
      throw new TypeError(path + " must be an array of strings.");
    }
    return value.slice();
  }

  function validatePlayerBankState(nextState) {
    requireRecord(nextState, "State");
    if (!Array.isArray(nextState.players) ||
        nextState.players.length < 2 || nextState.players.length > 6) {
      throw new TypeError("State.players must contain 2 to 6 players.");
    }
    requireRecord(nextState.bank, "State.bank");
    requireRecord(nextState.bank.available, "State.bank.available");
    requireRecord(nextState.bank.illustrativeEquipment, "State.bank.illustrativeEquipment");

    let designatedHumanCount = 0;
    const seenIds = new Set();
    const players = nextState.players.map(function (player, index) {
      const path = "State.players[" + index + "]";
      requireRecord(player, path);
      if (typeof player.id !== "string" || player.id.trim() === "") {
        throw new TypeError(path + ".id must be a nonblank string.");
      }
      if (seenIds.has(player.id)) {
        throw new TypeError("Player ids must be unique.");
      }
      seenIds.add(player.id);
      if (typeof player.name !== "string" || player.name.trim() === "") {
        throw new TypeError(path + ".name must be a nonblank string.");
      }
      if (typeof player.isYou !== "boolean" ||
          typeof player.eliminated !== "boolean" ||
          typeof player.holdsGetOutOfPygameFreeCard !== "boolean") {
        throw new TypeError(path + " status fields must be booleans.");
      }
      if (player.isYou) {
        designatedHumanCount += 1;
      }
      if (!Number.isInteger(player.money)) {
        throw new TypeError(path + ".money must be an integer.");
      }
      requireRecord(player.owned, path + ".owned");

      const owned = {};
      groupDefinitions.forEach(function (group) {
        owned[group[0]] = requireStringArray(player.owned[group[0]], path + ".owned." + group[0]);
      });

      return {
        id: player.id,
        name: player.name,
        isYou: player.isYou,
        money: player.money,
        owned: owned,
        holdsGetOutOfPygameFreeCard: player.holdsGetOutOfPygameFreeCard,
        eliminated: player.eliminated
      };
    });
    if (designatedHumanCount !== 1) {
      throw new TypeError("State.players must designate exactly one isYou player.");
    }

    const available = {};
    groupDefinitions.forEach(function (group) {
      available[group[0]] = requireStringArray(
        nextState.bank.available[group[0]],
        "State.bank.available." + group[0]
      );
    });
    const equipment = nextState.bank.illustrativeEquipment;
    ["computers", "servers"].forEach(function (key) {
      if (!Number.isInteger(equipment[key]) || equipment[key] < 0) {
        throw new TypeError("State.bank.illustrativeEquipment." + key +
          " must be a nonnegative integer.");
      }
    });

    return {
      players: players,
      bank: {
        available: available,
        illustrativeEquipment: {
          computers: equipment.computers,
          servers: equipment.servers
        }
      }
    };
  }

  function appendText(parent, tagName, className, text) {
    const element = document.createElement(tagName);
    if (className) {
      element.className = className;
    }
    element.textContent = text;
    parent.appendChild(element);
    return element;
  }

  function appendGroup(parent, items, label) {
    const group = document.createElement("section");
    group.className = "player-bank-group";
    appendText(group, "h4", "", label);
    if (items.length === 0) {
      appendText(group, "p", "player-bank-group-empty", "None");
    } else {
      const list = document.createElement("ul");
      items.forEach(function (item) {
        appendText(list, "li", "", item);
      });
      group.appendChild(list);
    }
    parent.appendChild(group);
  }

  function makeEntry(entryKey, label, isEliminated) {
    const entry = document.createElement("div");
    entry.className = "player-bank-entry" + (isEliminated ? " is-eliminated" : "");
    entry.setAttribute("data-entry-key", entryKey);

    const button = document.createElement("button");
    const content = document.createElement("div");
    button.type = "button";
    button.className = "player-bank-toggle";
    button.id = "player-bank-toggle-" + entryKey;
    button.setAttribute("aria-expanded", "false");
    button.setAttribute("aria-controls", "player-bank-content-" + entryKey);
    button.disabled = Boolean(isEliminated);
    content.id = "player-bank-content-" + entryKey;
    content.className = "player-bank-content";
    content.setAttribute("aria-labelledby", button.id);
    content.hidden = true;
    appendText(button, "span", "player-bank-name", label);
    if (isEliminated) {
      appendText(button, "span", "eliminated-label", "Eliminated");
    }
    button.addEventListener("click", function () {
      setExpandedEntry(expandedEntry === entryKey ? null : entryKey);
    });
    entry.appendChild(button);
    entry.appendChild(content);
    playerBankEntries.appendChild(entry);
    return { button: button, content: content };
  }

  function setExpandedEntry(entryKey) {
    expandedEntry = entryKey;
    playerBankEntries.querySelectorAll(".player-bank-entry").forEach(function (entry) {
      const button = entry.querySelector(".player-bank-toggle");
      const content = entry.querySelector(".player-bank-content");
      const isExpanded = button.id === "player-bank-toggle-" + entryKey;
      button.setAttribute("aria-expanded", String(isExpanded));
      content.hidden = !isExpanded;
    });
  }

  function renderPlayerBankPanel(nextState) {
    const activeElement = document.activeElement;
    const focusedEntry = activeElement && playerBankEntries.contains(activeElement)
      ? activeElement.closest(".player-bank-entry")
      : null;
    const focusedKey = focusedEntry ? focusedEntry.getAttribute("data-entry-key") : null;
    const wasFocusWithinPanel = activeElement === playerBankHeading ||
      playerBankEntries.contains(activeElement);
    const previousState = currentPlayerBankState;
    const newlyEliminatedFocusedPlayer = previousState && focusedKey &&
      focusedKey.indexOf("player-") === 0 &&
      previousState.players.some(function (player) {
        return "player-" + player.id === focusedKey && !player.eliminated;
      }) &&
      nextState.players.some(function (player) {
        return "player-" + player.id === focusedKey && player.eliminated;
      });
    const nextExpandedEntry = expandedEntry &&
      nextState.players.some(function (player) {
        return "player-" + player.id === expandedEntry && !player.eliminated;
      }) ? expandedEntry : expandedEntry === "bank" ? "bank" : null;

    currentPlayerBankState = nextState;
    expandedEntry = nextExpandedEntry;
    playerBankEntries.replaceChildren();

    nextState.players.forEach(function (player) {
      const entryKey = "player-" + player.id;
      const label = player.name + (player.isYou ? " (You)" : "");
      const entry = makeEntry(entryKey, label, player.eliminated);
      appendText(entry.content, "p", "", "Current money: $" + player.money);
      groupDefinitions.forEach(function (group) {
        appendGroup(entry.content, player.owned[group[0]], group[1]);
      });
      appendText(
        entry.content,
        "p",
        "",
        "Get Out of Pygame Free card: " +
          (player.holdsGetOutOfPygameFreeCard ? "Held" : "Not held")
      );
      if (player.eliminated) {
        appendText(entry.content, "p", "", "Player eliminated.");
      }
    });

    const bank = makeEntry("bank", "Bank", false);
    appendText(bank.content, "p", "", "Available resources (illustrative placeholder).");
    groupDefinitions.forEach(function (group) {
      appendGroup(bank.content, nextState.bank.available[group[0]], group[1]);
    });
    appendText(bank.content, "p", "", "Illustrative equipment counts only; not official game supplies.");
    appendText(
      bank.content,
      "p",
      "",
      "Computers: " + nextState.bank.illustrativeEquipment.computers
    );
    appendText(
      bank.content,
      "p",
      "",
      "Servers: " + nextState.bank.illustrativeEquipment.servers
    );
    setExpandedEntry(expandedEntry);

    if (wasFocusWithinPanel) {
      if (newlyEliminatedFocusedPlayer) {
        const oldIndex = previousState.players.findIndex(function (player) {
          return "player-" + player.id === focusedKey;
        });
        const enabledPlayers = nextState.players.filter(function (player) {
          return !player.eliminated;
        });
        const nextPlayer = enabledPlayers.find(function (player) {
          return nextState.players.indexOf(player) > oldIndex;
        });
        const previousPlayer = enabledPlayers.slice().reverse().find(function (player) {
          return nextState.players.indexOf(player) < oldIndex;
        });
        const focusTarget = nextPlayer || previousPlayer;
        const targetButton = focusTarget
          ? document.getElementById("player-bank-toggle-player-" + focusTarget.id)
          : document.getElementById("player-bank-toggle-bank");
        (targetButton || playerBankHeading).focus();
      } else if (focusedKey) {
        const restoredButton = document.getElementById("player-bank-toggle-" + focusedKey);
        (restoredButton || playerBankHeading).focus();
      } else {
        playerBankHeading.focus();
      }
    }
  }

  window.STAMonopolyPlayerBankPanel = {
    update: function (nextState) {
      renderPlayerBankPanel(validatePlayerBankState(nextState));
    }
  };
  window.STAMonopolyPlayerBankPanel.update(illustrativePlaceholderState);

  cardImage.addEventListener("error", function () {
    if (selectedSpace && selectedSpace.card &&
        "assets/raw/" + selectedSpace.card === cardImage.getAttribute("src")) {
      setCardPlaceholder("Verified property-card artwork is unavailable because its image could not be loaded.");
    }
  });

  boardImage.addEventListener("error", showBoardArtworkUnavailable);
  if (boardImage.complete && boardImage.naturalWidth === 0) {
    showBoardArtworkUnavailable();
  }

  spaces.forEach(addSpaceButton);
}());
