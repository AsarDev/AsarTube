(() => {
  const REPO = "AsarDev/AsarTube";
  const API_RELEASES = `https://api.github.com/repos/${REPO}/releases?per_page=6`;
  const CACHE_KEY = "asartube_releases_cache_v1";
  const CACHE_TTL_MS = 5 * 60 * 1000;

  const navPill = document.getElementById("navPill");
  const navDownloadBtn = document.getElementById("navDownloadBtn");
  const heroDownloadBtn = document.getElementById("heroDownloadBtn");
  const heroDownloadText = document.getElementById("heroDownloadText");
  const metaVersion = document.getElementById("metaVersion");
  const metaSize = document.getElementById("metaSize");
  const metaDate = document.getElementById("metaDate");
  const releaseList = document.getElementById("releaseList");

  // Subtle floating nav pill compaction on scroll, matching the Android app.
  const onScroll = () => {
    if (!navPill) return;
    navPill.classList.toggle("compact", window.scrollY > 36);
  };
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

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

  function findApkAsset(release) {
    const assets = Array.isArray(release.assets) ? release.assets : [];
    return assets.find((a) => a.name && a.name.toLowerCase().endsWith(".apk")) || null;
  }

  function parseBulletLines(markdown) {
    if (!markdown) return [];
    const lines = markdown.split(/\r?\n/);
    const out = [];
    for (const raw of lines) {
      const trimmed = raw.trim();
      if (!trimmed.startsWith("- ") && !trimmed.startsWith("* ")) continue;
      const clean = trimmed
        .slice(2)
        .replace(/\*\*(.*?)\*\*/g, "$1")
        .replace(/`(.*?)`/g, "$1")
        .trim();
      if (clean) out.push(clean);
      if (out.length >= 6) break;
    }
    return out;
  }

  function renderReleases(releases) {
    const valid = releases.filter((r) => !r.draft && !r.prerelease);
    if (!valid.length) return;

    const latest = valid[0];
    const latestApk = findApkAsset(latest);
    const versionText = latest.tag_name || latest.name || "Latest";

    metaVersion.textContent = versionText;
    metaSize.textContent = latestApk ? formatBytes(latestApk.size) : "APK";
    metaDate.textContent = formatDate(latest.published_at);

    const downloadUrl = latestApk ? latestApk.browser_download_url : latest.html_url;
    heroDownloadBtn.href = downloadUrl;
    navDownloadBtn.href = downloadUrl;
    heroDownloadText.textContent = `Download ${versionText} APK`;

    releaseList.textContent = "";
    valid.forEach((rel, index) => {
      const apk = findApkAsset(rel);
      const card = document.createElement("article");
      card.className = "release-card";

      const top = document.createElement("div");
      top.className = "release-top";

      const titleGroup = document.createElement("div");
      titleGroup.className = "release-title-group";

      const title = document.createElement("h3");
      title.className = "release-title";
      title.textContent = rel.name || rel.tag_name;
      titleGroup.appendChild(title);

      if (index === 0) {
        const latestBadge = document.createElement("span");
        latestBadge.className = "release-latest-label";
        latestBadge.textContent = "Latest";
        titleGroup.appendChild(latestBadge);
      }

      const date = document.createElement("span");
      date.className = "release-date";
      date.textContent = `${formatDate(rel.published_at)}${apk ? ` · ${formatBytes(apk.size)}` : ""}`;
      titleGroup.appendChild(date);

      const dlLink = document.createElement("a");
      dlLink.className = "release-dl";
      dlLink.href = apk ? apk.browser_download_url : rel.html_url;
      dlLink.textContent = apk ? "Download APK" : "View Release";

      top.appendChild(titleGroup);
      top.appendChild(dlLink);
      card.appendChild(top);

      const bullets = parseBulletLines(rel.body);
      if (bullets.length) {
        const ul = document.createElement("ul");
        ul.className = "release-notes";
        bullets.forEach((line) => {
          const li = document.createElement("li");
          li.textContent = line;
          ul.appendChild(li);
        });
        card.appendChild(ul);
      }

      releaseList.appendChild(card);
    });
  }

  function loadCache() {
    try {
      const raw = localStorage.getItem(CACHE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      if (Date.now() - parsed.ts < CACHE_TTL_MS && Array.isArray(parsed.data)) {
        return parsed.data;
      }
    } catch {
      // Ignore storage errors
    }
    return null;
  }

  function saveCache(data) {
    try {
      localStorage.setItem(CACHE_KEY, JSON.stringify({ ts: Date.now(), data }));
    } catch {
      // Ignore quota errors
    }
  }

  async function init() {
    const cached = loadCache();
    if (cached) {
      renderReleases(cached);
    }
    try {
      const res = await fetch(API_RELEASES, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      if (Array.isArray(data) && data.length) {
        saveCache(data);
        renderReleases(data);
      }
    } catch {
      if (!cached) {
        metaVersion.textContent = "Latest";
        releaseList.textContent = "";
        const fallback = document.createElement("article");
        fallback.className = "release-card";
        const msg = document.createElement("p");
        msg.style.color = "var(--text-muted)";
        msg.textContent = "Check GitHub Releases for the latest AsarTube APK and full changelog.";
        fallback.appendChild(msg);
        releaseList.appendChild(fallback);
      }
    }
  }

  init();
})();
