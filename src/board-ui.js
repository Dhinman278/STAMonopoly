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
