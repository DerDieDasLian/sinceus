// Kleine Effekte für sinceus.de. Ohne JavaScript bleibt alles sichtbar und benutzbar.
(function () {
  var root = document.documentElement;
  var calm = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  // Navigation bekommt beim Scrollen einen Hintergrund
  var nav = document.querySelector(".nav");
  function onScroll() {
    if (nav) nav.classList.toggle("scrolled", window.scrollY > 24);
  }
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  // Hinweise mit Ablaufdatum (data-until="JJJJ-MM-TT") verschwinden ab diesem Tag von selbst
  var today = new Date().toISOString().slice(0, 10);
  document.querySelectorAll("[data-until]").forEach(function (el) {
    if (today >= el.getAttribute("data-until")) el.remove();
  });

  // Menü auf dem Handy
  var menuBtn = document.querySelector(".menu-btn");
  if (nav && menuBtn) {
    menuBtn.addEventListener("click", function () {
      var open = nav.classList.toggle("open");
      menuBtn.setAttribute("aria-expanded", open ? "true" : "false");
    });
    nav.querySelectorAll(".nav-links a").forEach(function (a) {
      a.addEventListener("click", function () {
        nav.classList.remove("open");
        menuBtn.setAttribute("aria-expanded", "false");
      });
    });
  }
  // Countdown bis zum Start auf Google Play, verschwindet danach von selbst
  var cd = document.querySelector(".countdown[data-target]");
  if (cd) {
    var target = new Date(cd.getAttribute("data-target")).getTime();
    var out = cd.querySelector(".cd-time");
    var de = root.lang === "de";
    var tick = function () {
      var left = Math.floor((target - Date.now()) / 60000);
      if (left <= 0) { cd.remove(); return; }
      var d = Math.floor(left / 1440), h = Math.floor(left / 60) % 24, m = left % 60;
      var parts = [];
      if (d) parts.push(d + (de ? (d === 1 ? " Tag" : " Tagen") : (d === 1 ? " day" : " days")));
      if (d || h) parts.push(h + (de ? " Std." : " h"));
      parts.push(m + (de ? " Min." : " min"));
      out.textContent = parts.join(" ");
      cd.hidden = false;
    };
    tick();
    setInterval(tick, 20000);
  }

  // Schnee im Winter: leise fallende, gezeichnete Flocken. Ohne Bewegungswunsch nur die Schneekappen.
  if (root.classList.contains("winter") && !calm && window.HTMLCanvasElement) {
    var canvas = document.createElement("canvas");
    canvas.className = "snow";
    canvas.setAttribute("aria-hidden", "true");
    document.body.appendChild(canvas);
    var ctx = canvas.getContext("2d");
    var flakes = [], w = 0, h = 0, ratio = 1, color = "", last = 0, running = true;
    var resize = function () {
      ratio = Math.min(window.devicePixelRatio || 1, 2);
      w = window.innerWidth; h = window.innerHeight;
      canvas.width = w * ratio; canvas.height = h * ratio;
      ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
      color = getComputedStyle(root).getPropertyValue("--flake").trim() || "#fff";
      var want = Math.round(Math.min(50, w * h / 24000));
      while (flakes.length < want) flakes.push(make(true));
      flakes.length = want;
    };
    var make = function (anywhere) {
      return { x: Math.random() * w, y: anywhere ? Math.random() * h : -10, r: 1.2 + Math.random() * 2.6,
        vy: 14 + Math.random() * 22, sway: Math.random() * 6.28, star: Math.random() < .3, rot: Math.random() * 6.28 };
    };
    var draw = function (f) {
      if (!f.star) { ctx.beginPath(); ctx.arc(f.x, f.y, f.r, 0, 6.28); ctx.fill(); return; }
      var len = f.r * 2.2;
      ctx.save(); ctx.translate(f.x, f.y); ctx.rotate(f.rot);
      ctx.beginPath();
      for (var i = 0; i < 3; i++) { ctx.moveTo(-len, 0); ctx.lineTo(len, 0); ctx.rotate(Math.PI / 3); }
      ctx.stroke(); ctx.restore();
    };
    var frame = function (t) {
      if (!running) return;
      var dt = Math.min((t - (last || t)) / 1000, .05); last = t;
      ctx.clearRect(0, 0, w, h);
      ctx.fillStyle = color; ctx.strokeStyle = color; ctx.lineWidth = 1.1; ctx.lineCap = "round";
      flakes.forEach(function (f, i) {
        f.sway += dt * .8;
        f.y += f.vy * dt;
        f.x += Math.sin(f.sway) * 12 * dt;
        f.rot += dt * .3;
        if (f.y > h + 10) flakes[i] = make(false);
        else draw(f);
      });
      requestAnimationFrame(frame);
    };
    resize();
    window.addEventListener("resize", resize);
    // Im Hintergrund-Tab pausieren, spart Akku
    document.addEventListener("visibilitychange", function () {
      running = !document.hidden;
      if (running) { last = 0; requestAnimationFrame(frame); }
    });
    requestAnimationFrame(frame);
  }
})();
