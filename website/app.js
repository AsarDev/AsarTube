(() => {
  const REPO = "AsarDev/AsarTube";
  const API_LATEST = `https://api.github.com/repos/${REPO}/releases/latest`;
  const CACHE_KEY = "asartube_latest_apk_v2";
  const CACHE_TTL_MS = 5 * 60 * 1000;

  const topDownloadBtn = document.getElementById("topDownloadBtn");
  const heroDownloadBtn = document.getElementById("heroDownloadBtn");
  const heroDownloadText = document.getElementById("heroDownloadText");
  const heroVersionTag = document.getElementById("heroVersionTag");
  const latestVersion = document.getElementById("latestVersion");
  const latestSize = document.getElementById("latestSize");
  const latestDate = document.getElementById("latestDate");
  const latestHighlights = document.getElementById("latestHighlights");

  // 1. Build 24 animated radial Soundwave bars around Meedot (matching Meedot.java)
  const barsGroup = document.getElementById("meedotBars");
  if (barsGroup) {
    const NS = "http://www.w3.org/2000/svg";
    const count = 24;
    const bars = [];
    for (let i = 0; i < count; i++) {
      const line = document.createElementNS(NS, "line");
      line.setAttribute("stroke", "#ff2e4d");
      line.setAttribute("stroke-width", "2.2");
      line.setAttribute("stroke-linecap", "round");
      barsGroup.appendChild(line);
      bars.push(line);
    }
    const animateBars = (now) => {
      const t = now * 0.001;
      for (let i = 0; i < count; i++) {
        const angle = (i * Math.PI * 2) / count + t * 0.45;
        const w1 = 0.5 + 0.5 * Math.sin(t * 5.2 + i * 0.78);
        const w2 = 0.5 + 0.5 * Math.cos(t * 3.1 - i * 0.52);
        const len = 3 + 7.5 * w1 * w2;
        const r0 = 42 - len * 0.35;
        const r1 = 42 + len * 0.65;
        const cos = Math.cos(angle);
        const sin = Math.sin(angle);
        const el = bars[i];
        el.setAttribute("x1", (60 + cos * r0).toFixed(2));
        el.setAttribute("y1", (60 + sin * r0).toFixed(2));
        el.setAttribute("x2", (60 + cos * r1).toFixed(2));
        el.setAttribute("y2", (60 + sin * r1).toFixed(2));
        el.setAttribute("stroke-opacity", (0.5 + 0.48 * w1).toFixed(2));
      }
      requestAnimationFrame(animateBars);
    };
    requestAnimationFrame(animateBars);
  }

  // 2. Interactive floating mobile-app nav pill + smooth tab screenshot switcher
  const navBtns = Array.from(document.querySelectorAll(".app-nav-btn"));
  const navLens = document.getElementById("appNavLens");
  const tabShots = Array.from(document.querySelectorAll(".tab-shot"));
  const previewCaption = document.getElementById("previewCaption");

  function selectTab(index) {
    const btn = navBtns[index];
    if (!btn) return;
    const target = btn.dataset.tab;
    navBtns.forEach((b, i) => {
      const active = i === index;
      b.classList.toggle("active", active);
      b.setAttribute("aria-pressed", String(active));
    });
    if (navLens) {
      navLens.style.transform = `translateX(${index * 100}%)`;
    }
    tabShots.forEach((img) => {
      img.classList.toggle("active", img.dataset.tab === target);
    });
    if (previewCaption && btn.dataset.caption) {
      previewCaption.textContent = btn.dataset.caption;
    }
  }

  navBtns.forEach((btn, idx) => {
    btn.addEventListener("click", () => selectTab(idx));
  });

  // 3. Auto-fetch ONLY the latest APK release from GitHub
  function formatBytes(bytes) {
    if (!bytes || Number.isNaN(bytes)) return "—";
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  function formatDate(iso) {
    if (!iso) return "—";
    try {
      return new Intl.DateTimeFormat("en-IN", {
        day: "numeric",
        month: "short",
        year: "numeric",
      }).format(new Date(iso));
    } catch {
      return iso.slice(0, 10);
    }
  }

  function parseHighlights(body) {
    if (!body) return [];
    const lines = body.split(/\r?\n/);
    const out = [];
    for (const raw of lines) {
      const t = raw.trim();
      if (!t.startsWith("- ") && !t.startsWith("* ")) continue;
      const clean = t
        .slice(2)
        .replace(/\*\*(.*?)\*\*/g, "$1")
        .replace(/`(.*?)`/g, "$1")
        .trim();
      if (clean) out.push(clean);
      if (out.length >= 3) break;
    }
    return out;
  }

  function renderLatest(release) {
    if (!release) return;
    const assets = Array.isArray(release.assets) ? release.assets : [];
    const apk = assets.find((a) => a.name && a.name.toLowerCase().endsWith(".apk")) || null;
    const tag = release.tag_name || release.name || "Latest";
    const url = apk ? apk.browser_download_url : release.html_url;

    heroVersionTag.textContent = `${tag} · Ready to download`;
    latestVersion.textContent = release.name || tag;
    latestSize.textContent = apk ? formatBytes(apk.size) : "APK";
    latestDate.textContent = formatDate(release.published_at);

    heroDownloadBtn.href = url;
    topDownloadBtn.href = url;
    heroDownloadText.textContent = `Download ${tag} APK`;

    latestHighlights.textContent = "";
    const bullets = parseHighlights(release.body);
    bullets.forEach((line) => {
      const li = document.createElement("li");
      li.textContent = line;
      latestHighlights.appendChild(li);
    });
  }

  function loadCache() {
    try {
      const raw = localStorage.getItem(CACHE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      if (Date.now() - parsed.ts < CACHE_TTL_MS && parsed.data) {
        return parsed.data;
      }
    } catch {
      // ignore
    }
    return null;
  }

  function saveCache(data) {
    try {
      localStorage.setItem(CACHE_KEY, JSON.stringify({ ts: Date.now(), data }));
    } catch {
      // ignore
    }
  }

  async function init() {
    const cached = loadCache();
    if (cached) renderLatest(cached);
    try {
      const res = await fetch(API_LATEST, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      if (data && data.tag_name) {
        saveCache(data);
        renderLatest(data);
      }
    } catch {
      if (!cached) {
        heroVersionTag.textContent = "Latest APK available on GitHub";
        latestVersion.textContent = "Latest Release";
      }
    }
  }

  init();
})();
