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
      loading: "Loading…" },
    de: { none: "Kein Ort gefunden. Versuch eine andere Schreibweise oder tippe auf der Karte dorthin, wo der Ort liegt.",
      sea: "Das sieht nach offenem Meer aus. Tippe näher an den Ort, den du meinst.",
      zone: "Zeitzone", now: "Uhrzeit dort gerade", inApp: "In Since Us: Such den Ort. Ist er nicht dabei, tippe auf \u201EEigenen Ort hinzufügen\u201C, wähle das Land und dann",
      loading: "Lädt …" }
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

  function show(zone, title, lat, lon) {
    if (lat != null) {
      marker.style.left = ((lon + 180) / 360 * 100) + "%";
      marker.style.top = ((NORTH - Math.max(SOUTH, Math.min(NORTH, lat))) / (NORTH - SOUTH) * 100) + "%";
      marker.hidden = false;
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
    card.appendChild(el("p", "tz-note", T.inApp + " " + off + (lang === "de" ? " auswählen." : ".")));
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
          show(zone, h[0] + ", " + country(p[1]), p[3], p[4]);
          card.scrollIntoView({ behavior: "smooth", block: "nearest" });
        });
        li.appendChild(b);
        list.appendChild(li);
      });
    }).catch(function () { list.textContent = ""; });
  }
  input.addEventListener("input", function () { clearTimeout(timer); timer = setTimeout(search, 150); });

  map.addEventListener("click", function (e) {
    var r = map.getBoundingClientRect();
    var lon = (e.clientX - r.left) / r.width * 360 - 180;
    var lat = NORTH - (e.clientY - r.top) / r.height * (NORTH - SOUTH);
    var zone = null;
    try { zone = window.tzlookup(lat, lon); } catch (err) { zone = null; }
    show(zone, null, lat, lon);
  });

  // Karte direkt einbinden, damit sie die Farben der Seite (hell und dunkel) übernimmt
  fetch("tz/world.svg").then(function (r) { return r.text(); }).then(function (svg) {
    var holder = document.getElementById("tz-map-svg");
    holder.innerHTML = svg;
  });
})();
