// Neues Design zum Ausprobieren. Standard bleibt das bisherige Design.
// Der Knopf "Neues Design" oben schaltet es ein und aus, die Wahl bleibt nur in diesem Browser gespeichert.
(function () {
  var N = 96, root = document.documentElement, KEY = "design";

  // Formen als polygon()-Werte, damit sie beim Drüberfahren weich ineinander übergehen
  function poly(fn) {
    var pts = [];
    for (var i = 0; i < N; i++) {
      var t = i / N * 2 * Math.PI, r = fn(t);
      pts.push((50 + r * 100 * Math.sin(t)).toFixed(2) + "% " + (50 - r * 100 * Math.cos(t)).toFixed(2) + "%");
    }
    return "polygon(" + pts.join(",") + ")";
  }
  var shapes = {
    circle: function () { return .5; },
    cookie: function (t) { return .5 * (.955 + .045 * Math.cos(9 * t)); },
    cookie4: function (t) { return .5 * (.93 + .07 * Math.cos(4 * t)); },
    flower: function (t) { return .5 * (.8 + .2 * Math.pow(Math.abs(Math.cos(3 * t)), .6)); },
    clover: function (t) { return .5 * (.76 + .24 * Math.pow(Math.abs(Math.cos(2 * t)), .7)); },
    burst: function (t) { return .5 * (.86 + .14 * Math.cos(12 * t)); },
    gem: function (t) { return .5 * (.9 + .1 * Math.cos(5 * t)); },
    square: function (t) { return .5 * Math.pow(Math.pow(Math.abs(Math.cos(t)), 5) + Math.pow(Math.abs(Math.sin(t)), 5), -.2); }
  };
  Object.keys(shapes).forEach(function (k) { root.style.setProperty("--s-" + k, poly(shapes[k])); });

  // Bilder mit data-x haben eine Fassung im neuen Design
  var imgs = document.querySelectorAll("img[data-x]");
  imgs.forEach(function (img) { img.dataset.old = img.getAttribute("src"); });
  var btn = document.getElementById("design-btn");

  function apply(on) {
    root.classList.toggle("expr", on);
    imgs.forEach(function (img) {
      var src = on ? img.dataset.x : img.dataset.old;
      if (img.getAttribute("src") !== src) img.src = src;
    });
    if (btn) {
      btn.setAttribute("aria-pressed", on ? "true" : "false");
      var label = btn.querySelector("span");
      var text = on ? btn.dataset.on : btn.dataset.off;
      if (label) label.textContent = text;
      btn.title = text;
      btn.setAttribute("aria-label", text);
    }
  }

  var on = root.classList.contains("expr");
  apply(on);
  if (btn) btn.addEventListener("click", function () {
    on = !on;
    apply(on);
    try { if (on) localStorage.setItem(KEY, "neu"); else localStorage.removeItem(KEY); } catch (e) {}
  });
})();
