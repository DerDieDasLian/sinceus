// Zeitzonen-Seite: Ort suchen oder auf die Karte tippen, dann zeigt die Seite Zeitzone,
// Abstand zur Weltzeit und die Uhrzeit dort. Alles kommt von sinceus.de, keine fremden Dienste.
// Ortsdaten: GeoNames (CC BY 4.0), gebaut von .github/scripts/cities.py.
(function () {
  "use strict";
  var lang = document.documentElement.lang === "de" ? "de" : "en";
  var T = {
    en: { none: "No place found. Try another spelling, or tap the map where the place is.",
      sea: "That looks like open sea. Tap closer to the place you mean.",
      zone: "Time zone", now: "Time there now", inApp: "In Since Us: search for the place. If it is not on the list, tap \u201CAdd your own place\u201D, pick the country and choose",
      loading: "Loading…", zoomIn: "Zoom in", zoomOut: "Zoom out", world: "Whole world" },
    de: { none: "Kein Ort gefunden. Versuch eine andere Schreibweise oder tippe auf der Karte dorthin, wo der Ort liegt.",
      sea: "Das sieht nach offenem Meer aus. Tippe näher an den Ort, den du meinst.",
      zone: "Zeitzone", now: "Uhrzeit dort gerade", inApp: "In Since Us: Such den Ort. Ist er nicht dabei, tippe auf \u201EEigenen Ort hinzufügen\u201C, wähle das Land und dann",
      loading: "Lädt …", zoomIn: "Hineinzoomen", zoomOut: "Herauszoomen", world: "Ganze Welt" }
  }[lang];
  // Wie in world-map.py: Plattkarte von 84° Nord bis 60° Süd
  var NORTH = 84, SOUTH = -60;

  var input = document.getElementById("tz-search");
  var list = document.getElementById("tz-results");
  var map = document.getElementById("tz-map");
  var marker = document.getElementById("tz-marker");
  var card = document.getElementById("tz-card");
  var zones = null;
  var chunks = {};
  var regions = typeof Intl.DisplayNames === "function" ? new Intl.DisplayNames([lang], { type: "region" }) : null;

  function fold(s) {
    return s.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().trim();
  }
  function chunkOf(s) {
    var c = fold(s).charAt(0);
    return c >= "a" && c <= "z" ? c : "_";
  }
  function country(code) {
    try { return (regions && regions.of(code)) || code; } catch (e) { return code; }
  }
  function offset(zone) {
    try {
      var part = new Intl.DateTimeFormat("en-US", { timeZone: zone, timeZoneName: "shortOffset" })
        .formatToParts(new Date()).filter(function (p) { return p.type === "timeZoneName"; })[0];
      var v = part ? part.value.replace("GMT", "UTC") : "UTC";
      return v.replace("−", "-");
    } catch (e) { return ""; }
  }
  function timeIn(zone) {
    try { return new Date().toLocaleTimeString(lang, { timeZone: zone, hour: "2-digit", minute: "2-digit" }); } catch (e) { return ""; }
  }
  function getJson(url) {
    return fetch(url).then(function (r) { if (!r.ok) throw new Error(url); return r.json(); });
  }
  function loadZones() {
    return zones ? Promise.resolve(zones) : getJson("tz/zones.json").then(function (z) { zones = z; return z; });
  }
  function loadChunk(key) {
    if (!chunks[key]) chunks[key] = getJson("tz/cities-" + key + ".json");
    return chunks[key];
  }

  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  }

  // ---- Karte: zoomen und verschieben (Finger, Maus, Knöpfe) ----
  var svg = null;
  var VW = 7200, VH = 2880; // Größe der Karte, wird aus world.svg gelesen
  var view = { x: 0, y: 0, w: VW }; // sichtbarer Ausschnitt in Kartenpunkten
  var pin = null; // [x, y] der Markierung in Kartenpunkten
  var labels = []; // größere Städte zur Orientierung: [Name, Breite, Länge], die größten zuerst
  var labelLayer = el("div", "tz-labels");
  labelLayer.setAttribute("aria-hidden", "true");

  function scale() { return VW / 360; }
  function toMap(lat, lon) {
    return [(lon + 180) * scale(), (NORTH - Math.max(SOUTH, Math.min(NORTH, lat))) * scale()];
  }
  function viewH() { return view.w * map.clientHeight / Math.max(1, map.clientWidth); }
  function clamp() {
    view.w = Math.max(VW / 60, Math.min(VW, view.w));
    var h = viewH();
    view.x = view.w >= VW ? (VW - view.w) / 2 : Math.max(0, Math.min(VW - view.w, view.x));
    view.y = h >= VH ? (VH - h) / 2 : Math.max(0, Math.min(VH - h, view.y));
  }
  function draw() {
    clamp();
    if (svg) svg.setAttribute("viewBox", [view.x, view.y, view.w, viewH()].join(" "));
    if (pin) {
      var px = (pin[0] - view.x) / view.w * map.clientWidth;
      var py = (pin[1] - view.y) / viewH() * map.clientHeight;
      marker.style.left = px + "px";
      marker.style.top = py + "px";
      marker.hidden = px < 0 || py < 0 || px > map.clientWidth || py > map.clientHeight;
    }
    drawLabels();
  }
  // Beim Hineinzoomen Städtenamen zeigen, die größten zuerst, ohne dass sie sich überdecken
  function drawLabels() {
    labelLayer.textContent = "";
    if (!labels.length || view.w > VW / 3) return;
    var cw = map.clientWidth, ch = map.clientHeight, h = viewH(), placed = [];
    for (var i = 0; i < labels.length && placed.length < 40; i++) {
      var m = toMap(labels[i][1], labels[i][2]);
      var x = (m[0] - view.x) / view.w * cw, y = (m[1] - view.y) / h * ch;
      if (x < 4 || y < 4 || x > cw - 4 || y > ch - 4) continue;
      if (x > cw - 64 - labels[i][0].length * 7 && y < 170) continue; // nicht unter die Zoom-Knöpfe
      var w = labels[i][0].length * 7 + 14;
      var free = placed.every(function (q) { return Math.abs(q[0] - x) > (q[2] + w) / 2 || Math.abs(q[1] - y) > 22; });
      if (!free) continue;
      placed.push([x, y, w]);
      var label = el("span", null, labels[i][0]);
      label.style.left = x + "px";
      label.style.top = y + "px";
      labelLayer.appendChild(label);
    }
  }
  // Um einen Punkt (Pixel im Kartenfeld) zoomen, der Punkt bleibt dabei an seiner Stelle
  function zoomAt(factor, px, py) {
    var mx = view.x + px / map.clientWidth * view.w;
    var my = view.y + py / map.clientHeight * viewH();
    view.w /= factor;
    view.x = mx - px / map.clientWidth * view.w;
    view.y = my - py / map.clientHeight * viewH();
    draw();
  }
  function focus(lat, lon, width) {
    var p = toMap(lat, lon);
    view.w = width;
    view.x = p[0] - view.w / 2;
    view.y = p[1] - viewH() / 2;
    draw();
  }

  // Startansicht: auf breiten Bildschirmen die ganze Welt, auf schmalen die volle Höhe mit Europa und Afrika in der Mitte
  function home() {
    view.w = Math.min(VW, VH * map.clientWidth / Math.max(1, map.clientHeight));
    view.x = (10 + 180) * scale() - view.w / 2;
    view.y = 0;
    draw();
  }

  function show(zone, title, lat, lon) {
    if (lat != null) {
      pin = toMap(lat, lon);
      draw();
    }
    card.textContent = "";
    if (!zone || zone.indexOf("Etc/") === 0) {
      card.appendChild(el("p", "tz-note", T.sea));
      card.hidden = false;
      return;
    }
    var off = offset(zone);
    if (title) card.appendChild(el("h2", null, title));
    var dl = el("dl");
    dl.appendChild(el("dt", null, T.zone));
    dl.appendChild(el("dd", "tz-big", off));
    dl.appendChild(el("dd", null, zone.replace(/_/g, " ")));
    dl.appendChild(el("dt", null, T.now));
    dl.appendChild(el("dd", "tz-big", timeIn(zone)));
    card.appendChild(dl);
    card.appendChild(el("p", "tz-note", T.inApp + " " + off + (lang === "de" ? " aus." : ".")));
    card.hidden = false;
  }

  var timer = 0;
  var latest = "";
  function search() {
    var q = fold(input.value);
    latest = q;
    if (!q) { list.textContent = ""; return; }
    list.textContent = "";
    list.appendChild(el("li", "tz-note", T.loading));
    Promise.all([loadZones(), loadChunk(chunkOf(q))]).then(function (res) {
      if (latest !== q) return;
      var places = res[1];
      var starts = [], contains = [];
      for (var i = 0; i < places.length && starts.length < 12; i++) {
        var p = places[i];
        var names = [p[0]].concat(p[5] || []);
        var hit = null, part = null;
        for (var j = 0; j < names.length; j++) {
          var f = fold(names[j]);
          if (f.indexOf(q) === 0) { hit = names[j]; break; }
          if (!part && f.indexOf(q) > 0) part = names[j];
        }
        if (hit) starts.push([hit, p]);
        else if (part && contains.length < 12) contains.push([part, p]);
      }
      var found = starts.concat(contains).slice(0, 12);
      list.textContent = "";
      if (!found.length) { list.appendChild(el("li", "tz-note", T.none)); return; }
      found.forEach(function (h) {
        var p = h[1], zone = zones[p[2]];
        var li = el("li");
        var b = el("button");
        b.type = "button";
        b.appendChild(el("strong", null, h[0]));
        b.appendChild(el("span", null, country(p[1]) + " · " + offset(zone)));
        b.addEventListener("click", function () {
          // Liste schließen, damit Karte und Ergebnis auf dem Handy gleich zu sehen sind
          input.value = h[0];
          list.textContent = "";
          focus(p[3], p[4], VW / 8);
          show(zone, h[0] + ", " + country(p[1]), p[3], p[4]);
          map.scrollIntoView({ behavior: "smooth", block: "start" });
        });
        li.appendChild(b);
        list.appendChild(li);
      });
    }).catch(function () { list.textContent = ""; });
  }
  input.addEventListener("input", function () { clearTimeout(timer); timer = setTimeout(search, 150); });

  function pick(px, py) {
    var lon = (view.x + px / map.clientWidth * view.w) / scale() - 180;
    var lat = NORTH - (view.y + py / map.clientHeight * viewH()) / scale();
    if (lon < -180 || lon > 180 || lat > NORTH || lat < SOUTH) return;
    var zone = null;
    try { zone = window.tzlookup(lat, lon); } catch (err) { zone = null; }
    show(zone, null, lat, lon);
  }

  // Ein Finger verschiebt, zwei Finger zoomen, kurz tippen wählt einen Ort
  var pointers = {};
  var moved = 0, pinched = false, lastDist = 0, lastMid = null;
  function local(e) {
    var r = map.getBoundingClientRect();
    return [e.clientX - r.left, e.clientY - r.top];
  }
  function two() {
    var k = Object.keys(pointers);
    return k.length === 2 ? [pointers[k[0]], pointers[k[1]]] : null;
  }
  map.addEventListener("pointerdown", function (e) {
    if (e.target.closest(".tz-zoom")) return;
    map.setPointerCapture(e.pointerId);
    pointers[e.pointerId] = local(e);
    if (Object.keys(pointers).length === 1) { moved = 0; pinched = false; }
    var t = two();
    if (t) {
      pinched = true;
      lastDist = Math.hypot(t[0][0] - t[1][0], t[0][1] - t[1][1]);
      lastMid = [(t[0][0] + t[1][0]) / 2, (t[0][1] + t[1][1]) / 2];
    }
  });
  map.addEventListener("pointermove", function (e) {
    if (!pointers[e.pointerId]) return;
    var p = local(e), old = pointers[e.pointerId];
    pointers[e.pointerId] = p;
    var t = two();
    if (t) {
      var dist = Math.hypot(t[0][0] - t[1][0], t[0][1] - t[1][1]);
      var mid = [(t[0][0] + t[1][0]) / 2, (t[0][1] + t[1][1]) / 2];
      view.x -= (mid[0] - lastMid[0]) / map.clientWidth * view.w;
      view.y -= (mid[1] - lastMid[1]) / map.clientHeight * viewH();
      if (lastDist > 0) zoomAt(dist / lastDist, mid[0], mid[1]);
      lastDist = dist;
      lastMid = mid;
    } else if (Object.keys(pointers).length === 1) {
      var dx = p[0] - old[0], dy = p[1] - old[1];
      moved += Math.abs(dx) + Math.abs(dy);
      if (moved > 6) {
        view.x -= dx / map.clientWidth * view.w;
        view.y -= dy / map.clientHeight * viewH();
        draw();
      }
    }
  });
  function release(e) {
    if (!pointers[e.pointerId]) return;
    var p = pointers[e.pointerId];
    delete pointers[e.pointerId];
    if (e.type === "pointerup" && !pinched && moved <= 6 && !Object.keys(pointers).length) pick(p[0], p[1]);
  }
  map.addEventListener("pointerup", release);
  map.addEventListener("pointercancel", release);
  map.addEventListener("wheel", function (e) {
    e.preventDefault();
    var p = local(e);
    zoomAt(Math.exp(-e.deltaY * 0.002), p[0], p[1]);
  }, { passive: false });
  map.addEventListener("dblclick", function (e) {
    var p = local(e);
    zoomAt(2, p[0], p[1]);
  });

  // Knöpfe für alle, die nicht mit zwei Fingern zoomen können oder wollen
  var tools = el("div", "tz-zoom");
  [["+", T.zoomIn, function () { zoomAt(2, map.clientWidth / 2, map.clientHeight / 2); }],
    ["\u2212", T.zoomOut, function () { zoomAt(0.5, map.clientWidth / 2, map.clientHeight / 2); }],
    ["\u25CB", T.world, home]].forEach(function (b) {
    var button = el("button", null, b[0]);
    button.type = "button";
    button.title = b[1];
    button.setAttribute("aria-label", b[1]);
    button.addEventListener("click", b[2]);
    tools.appendChild(button);
  });
  map.appendChild(labelLayer);
  map.appendChild(tools);
  getJson("tz/labels.json").then(function (l) { labels = l; draw(); }).catch(function () {});
  window.addEventListener("resize", draw);

  // Karte direkt einbinden, damit sie die Farben der Seite (hell und dunkel) übernimmt
  fetch("tz/world.svg").then(function (r) { return r.text(); }).then(function (text) {
    var holder = document.getElementById("tz-map-svg");
    holder.innerHTML = text;
    svg = holder.querySelector("svg");
    var box = (svg.getAttribute("viewBox") || "").split(/\s+/).map(Number);
    if (box.length === 4 && box[2] > 0) { VW = box[2]; VH = box[3]; }
    home();
  });
})();
