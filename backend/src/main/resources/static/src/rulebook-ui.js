(function () {
  "use strict";

  var main = document.querySelector(".rulebook-app");
  if (!main) {
    return;
  }

  var sections = Array.from(main.querySelectorAll("h2")).filter(function (heading) {
    return /^\s*\d+\./.test(heading.textContent);
  });
  if (sections.length === 0) {
    return;
  }

  var nav = document.createElement("nav");
  var list = document.createElement("ul");
  nav.className = "rulebook-section-navigation";
  nav.setAttribute("aria-label", "Rulebook sections");

  sections.forEach(function (heading) {
    var match = heading.textContent.match(/^\s*(\d+)\./);
    var item = document.createElement("li");
    var link = document.createElement("a");

    if (!heading.id) {
      var baseId = "rulebook-section-" + match[1];
      var candidateId = baseId;
      var suffix = 2;
      while (document.getElementById(candidateId)) {
        candidateId = baseId + "-" + suffix;
        suffix += 1;
      }
      heading.id = candidateId;
    }

    link.href = "#" + heading.id;
    link.textContent = heading.textContent.trim();
    item.appendChild(link);
    list.appendChild(item);
  });

  nav.appendChild(list);
  var title = main.querySelector("h1");
  if (title) {
    title.insertAdjacentElement("afterend", nav);
  } else {
    main.insertBefore(nav, main.firstChild);
  }
}());
