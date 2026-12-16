(function () {
  "use strict";

  var STORAGE_KEY = "stamonopoly.achievements.v1";
  var STORAGE_VERSION = 1;
  var catalog = Array.from({ length: 26 }, function (_, index) {
    var number = index + 1;
    return {
      id: "achievement-" + number,
      image: "assets/achievements/achievement" + number + ".png"
    };
  });
  var catalogIds = new Set(catalog.map(function (achievement) {
    return achievement.id;
  }));
  var unlockedIds = [];
  var persistence = "persistent";

  function getStorage() {
    try {
      return window.localStorage || null;
    } catch (error) {
      persistence = "memory-only";
      return null;
    }
  }

  function loadProgress() {
    var storage = getStorage();
    if (!storage) {
      persistence = "memory-only";
      return;
    }

    var saved;
    try {
      saved = storage.getItem(STORAGE_KEY);
    } catch (error) {
      persistence = "memory-only";
      return;
    }

    if (saved === null) {
      return;
    }

    var record;
    try {
      record = JSON.parse(saved);
    } catch (error) {
      return;
    }

    if (!record || record.version !== STORAGE_VERSION ||
        !Array.isArray(record.unlockedIds)) {
      return;
    }

    var uniqueIds = new Set();
    record.unlockedIds.forEach(function (id) {
      if (typeof id === "string" && catalogIds.has(id)) {
        uniqueIds.add(id);
      }
    });
    unlockedIds = Array.from(uniqueIds);
  }

  function saveProgress() {
    var storage = getStorage();
    if (!storage) {
      persistence = "memory-only";
      return;
    }

    try {
      storage.setItem(STORAGE_KEY, JSON.stringify({
        version: STORAGE_VERSION,
        unlockedIds: unlockedIds
      }));
      persistence = "persistent";
    } catch (error) {
      persistence = "memory-only";
    }
  }

  function getProgress() {
    var progressIds = unlockedIds.slice();
    return {
      unlockedIds: progressIds,
      unlockedCount: progressIds.length,
      totalCount: catalog.length,
      persistence: persistence
    };
  }

  function notifyProgressChange() {
    window.dispatchEvent(new CustomEvent("stamonopoly:achievementschange"));
  }

  loadProgress();

  window.STAMonopolyAchievements = {
    getCatalog: function () {
      return catalog.map(function (achievement) {
        return {
          id: achievement.id,
          image: achievement.image
        };
      });
    },
    getProgress: getProgress,
    isUnlocked: function (id) {
      return unlockedIds.indexOf(id) !== -1;
    },
    unlock: function (id) {
      if (typeof id !== "string" || !catalogIds.has(id) ||
          unlockedIds.indexOf(id) !== -1) {
        return false;
      }

      unlockedIds.push(id);
      saveProgress();
      notifyProgressChange();
      return true;
    }
  };
}());
