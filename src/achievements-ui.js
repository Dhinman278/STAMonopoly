(function () {
  "use strict";

  var achievements = window.STAMonopolyAchievements;
  var list = document.querySelector(".achievement-list");
  var count = document.querySelector(".achievements-count");

  if (!achievements || !list || !count) {
    return;
  }

  count.setAttribute("aria-live", "polite");

  var persistenceStatus = document.createElement("p");
  persistenceStatus.className = "achievement-persistence-status";
  persistenceStatus.setAttribute("role", "status");
  persistenceStatus.setAttribute("aria-live", "polite");
  count.insertAdjacentElement("afterend", persistenceStatus);

  function render() {
    var catalog = achievements.getCatalog();
    var progress = achievements.getProgress();
    list.replaceChildren();

    catalog.forEach(function (achievement, index) {
      var unlocked = achievements.isUnlocked(achievement.id);
      var item = document.createElement("li");
      var image = document.createElement("img");
      var number = index + 1;

      item.dataset.unlocked = String(unlocked);
      image.className = "achievement-image";
      image.src = achievement.image;
      image.alt = "Achievement " + number + (unlocked ? ", unlocked" : ", locked");
      item.appendChild(image);
      list.appendChild(item);
    });

    count.textContent = progress.unlockedCount + " out of " +
      progress.totalCount + " achievements obtained";
    persistenceStatus.textContent = progress.persistence === "memory-only"
      ? "Achievement progress is stored in memory only and will not persist after this page closes."
      : "";
    persistenceStatus.hidden = progress.persistence !== "memory-only";
  }

  window.addEventListener("stamonopoly:achievementschange", render);
  render();
}());
