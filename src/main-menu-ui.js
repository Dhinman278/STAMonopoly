(function () {
  "use strict";

  const playGameButton = document.getElementById("play-game");
  const achievementsButton = document.getElementById("achievements");

  playGameButton.addEventListener("click", function () {
    window.location.href = "board.html";
  });

  achievementsButton.addEventListener("click", function () {
    window.location.href = "achievements.html";
  });
})();
