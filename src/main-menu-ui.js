(function () {
  "use strict";

  const playGameButton = document.getElementById("play-game");
  const quitGameButton = document.getElementById("quit-game");

  playGameButton.addEventListener("click", function () {
    window.location.href = "game-settings.html";
  });

  quitGameButton.addEventListener("click", function () {
    window.close();
    if (!window.closed) {
      window.alert("If this tab did not close, please close it manually.");
    }
  });
})();
