(function () {
  "use strict";

  const pieces = [
    { id: "mouse", name: "Mouse", image: "assets/reference/Piece1.png" },
    { id: "keyboard", name: "Keyboard", image: "assets/reference/Piece2.png" },
    { id: "speaker", name: "Speaker", image: "assets/reference/Piece3.png" },
    { id: "headphones", name: "Headphones", image: "assets/reference/Piece4.png" },
    { id: "usb_stick", name: "USB Stick", image: "assets/reference/Piece5.png" },
    { id: "controller", name: "Controller", image: "assets/reference/Piece6.png" }
  ];
  const minPlayers = 2;
  const maxPlayers = 6;
  const players = [];

  const profilesContainer = document.getElementById("player-profiles");
  const playerCount = document.getElementById("player-count");
  const removePlayerButton = document.getElementById("remove-player");
  const addPlayerButton = document.getElementById("add-player");
  const startButton = document.getElementById("start-game");
  const status = document.getElementById("settings-status");
  const backButton = document.getElementById("settings-back");
  const discardDialog = document.getElementById("discard-dialog");
  const keepSettingsButton = document.getElementById("keep-settings");
  const discardSettingsButton = document.getElementById("discard-settings");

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

  function updateCountControls() {
    playerCount.value = String(players.length);
    playerCount.textContent = String(players.length);
    removePlayerButton.disabled = players.length <= minPlayers;
    addPlayerButton.disabled = players.length >= maxPlayers;
  }

  function updatePieceOptions() {
    players.forEach(function (player, playerIndex) {
      const selectedPiece = player.piece;
      player.select.replaceChildren();

      const prompt = document.createElement("option");
      prompt.value = "";
      prompt.textContent = "Choose a piece";
      player.select.appendChild(prompt);

      pieces.filter(function (piece) {
        return !players.some(function (otherPlayer, otherIndex) {
          return otherIndex !== playerIndex && otherPlayer.piece === piece.id;
        });
      }).forEach(function (piece) {
        const option = document.createElement("option");
        option.value = piece.id;
        option.textContent = piece.name;
        player.select.appendChild(option);
      });

      player.select.value = selectedPiece || "";
      player.preview.hidden = !selectedPiece;
      player.previewPlaceholder.hidden = Boolean(selectedPiece);
      if (selectedPiece) {
        const piece = pieces.find(function (item) {
          return item.id === selectedPiece;
        });
        player.preview.src = piece.image;
        player.preview.alt = piece.name + " piece preview";
      }
    });
  }

  function renderProfiles() {
    profilesContainer.replaceChildren();

    players.forEach(function (player, index) {
      const number = index + 1;
      const profile = createElement("article", "player-profile");
      const heading = createElement("h3", "player-profile-heading", "Player " + number);
      const fields = createElement("div", "profile-fields");
      const nameField = createElement("div", "profile-field");
      const nameLabel = createElement("label", "", "Player name");
      const nameInput = document.createElement("input");
      const nameError = createElement("span", "field-error");
      const pieceField = createElement("div", "profile-field");
      const pieceLabel = createElement("label", "", "Player piece");
      const pieceSelect = document.createElement("select");
      const pieceError = createElement("span", "field-error");
      const preview = document.createElement("img");
      const previewPlaceholder = createElement("p", "piece-preview-placeholder", "Choose a piece to see its preview.");

      nameInput.type = "text";
      nameInput.required = true;
      nameInput.value = player.name;
      nameInput.autocomplete = "off";
      nameInput.id = "player-name-" + number;
      nameInput.setAttribute("aria-describedby", "player-name-error-" + number);
      nameLabel.htmlFor = nameInput.id;
      nameError.id = "player-name-error-" + number;
      nameError.setAttribute("aria-live", "polite");

      pieceSelect.required = true;
      pieceSelect.id = "player-piece-" + number;
      pieceSelect.setAttribute("aria-describedby", "player-piece-error-" + number);
      pieceLabel.htmlFor = pieceSelect.id;
      pieceError.id = "player-piece-error-" + number;
      pieceError.setAttribute("aria-live", "polite");

      preview.className = "piece-preview";
      preview.hidden = true;
      previewPlaceholder.setAttribute("aria-live", "polite");

      player.input = nameInput;
      player.nameError = nameError;
      player.select = pieceSelect;
      player.pieceError = pieceError;
      player.preview = preview;
      player.previewPlaceholder = previewPlaceholder;

      nameInput.addEventListener("input", function () {
        player.name = nameInput.value;
        validatePlayer(player, index);
        updateStartStatus();
      });
      nameInput.addEventListener("blur", function () {
        player.touched = true;
        validatePlayer(player, index);
      });
      pieceSelect.addEventListener("change", function () {
        player.piece = pieceSelect.value;
        updatePieceOptions();
        players.forEach(validatePlayer);
        updateStartStatus();
      });
      pieceSelect.addEventListener("blur", function () {
        player.touched = true;
        validatePlayer(player, index);
      });

      nameField.append(nameLabel, nameInput, nameError);
      pieceField.append(pieceLabel, pieceSelect, pieceError, preview, previewPlaceholder);
      fields.append(nameField, pieceField);
      profile.append(heading, fields);
      profilesContainer.appendChild(profile);
    });

    updateCountControls();
    updatePieceOptions();
  }

  function validatePlayer(player, index) {
    if (!player.input || !player.select) {
      return false;
    }

    const nameIsValid = player.name.trim().length > 0;
    const pieceIsValid = pieces.some(function (piece) {
      return piece.id === player.piece;
    }) && !players.some(function (otherPlayer, otherIndex) {
      return otherIndex !== index && otherPlayer.piece === player.piece;
    });

    player.nameError.textContent = !nameIsValid && player.touched
      ? "Enter a name that is not blank."
      : "";
    player.pieceError.textContent = !pieceIsValid && player.touched
      ? "Choose a piece that no other player has selected."
      : "";
    player.input.setAttribute("aria-invalid", String(!nameIsValid && player.touched));
    player.select.setAttribute("aria-invalid", String(!pieceIsValid && player.touched));
    return nameIsValid && pieceIsValid;
  }

  function isSetupValid() {
    return players.every(function (player, index) {
      return validatePlayer(player, index);
    });
  }

  function updateStartStatus() {
    const valid = isSetupValid();
    status.textContent = valid
      ? "All players have valid names and unique pieces."
      : "Choose a unique piece for every player and enter a non-blank name.";
  }

  function addPlayer() {
    if (players.length >= maxPlayers) {
      return;
    }
    players.push({
      name: "Player " + (players.length + 1),
      piece: "",
      touched: false
    });
    renderProfiles();
    updateStartStatus();
  }

  removePlayerButton.addEventListener("click", function () {
    if (players.length <= minPlayers) {
      return;
    }
    players.pop();
    renderProfiles();
    updateStartStatus();
  });

  addPlayerButton.addEventListener("click", addPlayer);

  function setStatusMessage(message, continueLink) {
    status.textContent = message;
    if (continueLink) {
      const link = document.createElement("a");
      link.href = continueLink.href;
      link.textContent = continueLink.label;
      link.className = "status-link";
      status.appendChild(document.createTextNode(" "));
      status.appendChild(link);
    }
  }

  async function createGame() {
    const response = await fetch("api/game", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        players: players.map(function (player) {
          return { name: player.name.trim(), pieceId: player.piece };
        })
      })
    });
    let payload = null;
    try {
      payload = await response.json();
    } catch (error) {
      payload = null;
    }
    if (!response.ok) {
      const message = payload && payload.message
        ? payload.message
        : "Unable to start the game. Check that the application is running.";
      throw new Error(message);
    }
    return payload;
  }

  startButton.addEventListener("click", async function () {
    players.forEach(function (player) {
      player.touched = true;
    });
    if (!isSetupValid()) {
      updateStartStatus();
      const firstInvalid = players.find(function (player) {
        return player.name.trim().length === 0;
      });
      if (firstInvalid) {
        firstInvalid.input.focus();
      } else {
        const firstMissingPiece = players.find(function (player) {
          return !player.piece || players.filter(function (otherPlayer) {
            return otherPlayer.piece === player.piece;
          }).length > 1;
        });
        if (firstMissingPiece) {
          firstMissingPiece.select.focus();
        }
      }
      return;
    }

    startButton.disabled = true;
    setStatusMessage("Starting game…");
    try {
      await createGame();
      window.location.href = "index.html";
    } catch (error) {
      startButton.disabled = false;
      if (error.message && error.message.indexOf("already been created") !== -1) {
        setStatusMessage(error.message, { href: "index.html", label: "Continue game" });
      } else {
        setStatusMessage(error.message);
      }
    }
  });

  backButton.addEventListener("click", function () {
    discardDialog.showModal();
  });

  keepSettingsButton.addEventListener("click", function () {
    discardDialog.close();
  });

  discardSettingsButton.addEventListener("click", function () {
    window.location.href = "menu.html";
  });

  players.push(
    { name: "Player 1", piece: "", touched: false },
    { name: "Player 2", piece: "", touched: false }
  );
  renderProfiles();

  fetch("api/game")
    .then(function (response) {
      if (response.ok) {
        return response.json();
      }
      if (response.status === 404) {
        return null;
      }
      throw new Error("Unable to check for an existing game.");
    })
    .then(function (game) {
      if (game) {
        setStatusMessage(
          "A game is already in progress. Finish it or reset it before starting a new one.",
          { href: "index.html", label: "Continue game" }
        );
      }
    })
    .catch(function () {
      // Keep the setup form usable if the backend is temporarily unavailable.
    });
})();
