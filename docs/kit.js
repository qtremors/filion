// Project site kit 1.0: reveals, GitHub stats, version and direct APK links.
// Shared by every app site; copy it unchanged. The repo comes from <html data-repo="owner/name">.
// The only network requests go to api.github.com.
(() => {
  "use strict";

  const repo = document.documentElement.dataset.repo || "";
  if (!/^[\w.-]+\/[\w.-]+$/.test(repo)) return;

  const config = Object.freeze({
    cacheKey: `kit.github.${repo}.v1`,
    cacheTtlMs: 60 * 60 * 1000,
    requestTimeoutMs: 8000,
    maxReleasePages: 10,
    revealFallbackMs: 2500,
    api: `https://api.github.com/repos/${repo}`,
    releasePath: `/${repo}/releases/`
  });

  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const compact = new Intl.NumberFormat("en", { notation: "compact", maximumFractionDigits: 1 });
  const dateFormat = new Intl.DateTimeFormat("en", { dateStyle: "medium" });

  // Reveals. Content is hidden only once boot.js has added .js, and everything
  // is revealed after a timeout in case the observer is throttled.

  const revealAll = () => document.querySelectorAll(".reveal:not(.is-in)").forEach((item) => item.classList.add("is-in"));

  const setUpReveals = () => {
    const items = document.querySelectorAll(".reveal");
    if (reduceMotion.matches || !("IntersectionObserver" in window)) {
      revealAll();
      return;
    }
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-in");
        observer.unobserve(entry.target);
      });
    }, { rootMargin: "0px 0px -8% 0px" });
    items.forEach((item) => observer.observe(item));
    window.setTimeout(() => {
      observer.disconnect();
      revealAll();
    }, config.revealFallbackMs);
  };

  // Stats

  const isCount = (value) => typeof value === "number" && Number.isFinite(value) && value >= 0;
  const formatCount = (value) => (value < 10000 ? Math.round(value).toLocaleString("en") : compact.format(value));

  const animateCount = (element, target) => {
    // Final value first, so a throttled background tab never shows an empty stat.
    element.textContent = formatCount(target);
    if (reduceMotion.matches || target < 10 || document.hidden) return;
    const start = performance.now();
    const step = (now) => {
      const progress = Math.min((now - start) / 900, 1);
      element.textContent = formatCount(target * (1 - Math.pow(1 - progress, 3)));
      if (progress < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  };

  const shown = new Set();

  const showStat = (name, value) => {
    if (!isCount(value)) return;
    document.querySelectorAll(`[data-stat="${name}"]`).forEach((stat) => {
      const element = stat.querySelector("[data-stat-value]");
      if (!element) return;
      if (shown.has(name)) element.textContent = formatCount(value);
      else animateCount(element, value);
      stat.hidden = false;
      stat.closest("[data-stats]")?.removeAttribute("hidden");
    });
    shown.add(name);
  };

  // Releases

  const sumDownloads = (release) => (Array.isArray(release?.assets) ? release.assets : [])
    .reduce((total, asset) => total + (Number(asset?.download_count) || 0), 0);

  const isReleaseUrl = (candidate, kind) => {
    try {
      const url = new URL(candidate);
      return url.origin === "https://github.com" && url.pathname.startsWith(config.releasePath + kind);
    } catch {
      return false;
    }
  };

  // Recommended first, then the rest in the order people need them.
  const abis = [
    { key: "arm64-v8a", label: "arm64-v8a", note: "Most phones" },
    { key: "universal", label: "Universal", note: "Every device" },
    { key: "armeabi-v7a", label: "armeabi-v7a", note: "Older 32-bit phones" },
    { key: "x86_64", label: "x86_64", note: "Emulators and Chromebooks" },
    { key: "x86", label: "x86", note: "Older emulators" }
  ];

  // An APK without an ABI in its name is the universal build.
  const abiOf = (name) => {
    const match = name.toLowerCase().match(/(arm64-v8a|armeabi-v7a|x86_64|x86|universal)/);
    return abis.find((abi) => abi.key === (match ? match[1] : "universal"));
  };

  const trimRelease = (release) => {
    const tag = typeof release?.tag_name === "string" ? release.tag_name.trim() : "";
    if (!tag) return null;
    const apks = (Array.isArray(release.assets) ? release.assets : [])
      .filter((asset) => typeof asset?.name === "string"
        && asset.name.toLowerCase().endsWith(".apk")
        && isReleaseUrl(asset.browser_download_url, "download/"))
      .map((asset) => ({ ...abiOf(asset.name), name: asset.name, url: asset.browser_download_url, size: Number(asset.size) || 0 }))
      .sort((a, b) => abis.findIndex((abi) => abi.key === a.key) - abis.findIndex((abi) => abi.key === b.key));
    return {
      tag,
      url: isReleaseUrl(release.html_url, "tag/") ? release.html_url : `https://github.com${config.releasePath.slice(0, -1)}`,
      date: typeof release.published_at === "string" ? release.published_at : "",
      downloads: sumDownloads(release),
      apks
    };
  };

  const formatSize = (bytes) => (bytes > 0 ? `${(bytes / 1048576).toFixed(1)} MB` : "");

  const setText = (root, selector, text) => root.querySelectorAll(selector).forEach((node) => { node.textContent = text; });

  const renderApks = (release) => {
    const template = document.querySelector("template[data-apk-row]");
    document.querySelectorAll("[data-apk-list]").forEach((list) => {
      if (!template || release.apks.length === 0) return;
      list.querySelectorAll("[data-apk-rendered]").forEach((row) => row.remove());
      const rows = release.apks.map((apk, index) => {
        const row = template.content.firstElementChild.cloneNode(true);
        row.setAttribute("data-apk-rendered", "");
        const link = row.matches("a") ? row : row.querySelector("a");
        if (link) {
          link.href = apk.url;
          link.setAttribute("aria-label", `Download ${apk.name}${apk.size ? `, ${formatSize(apk.size)}` : ""}`);
        }
        setText(row, "[data-apk-label]", apk.label);
        setText(row, "[data-apk-note]", [apk.note, formatSize(apk.size)].filter(Boolean).join(" · "));
        row.querySelectorAll("[data-apk-recommended]").forEach((node) => { node.hidden = index !== 0; });
        if (index === 0) row.classList.add("is-recommended");
        return row;
      });
      list.prepend(...rows);
    });
  };

  const applyRelease = (release) => {
    if (!release) return;
    const recommended = release.apks[0];
    setText(document, "[data-release-tag]", release.tag);
    const date = release.date ? new Date(release.date) : null;
    if (date && !Number.isNaN(date.getTime())) setText(document, "[data-release-date]", dateFormat.format(date));
    document.querySelectorAll("[data-release-link]").forEach((link) => { link.href = release.url; });
    document.querySelectorAll("[data-download]").forEach((link) => {
      link.href = recommended ? recommended.url : release.url;
      link.removeAttribute("aria-disabled");
      link.classList.remove("is-disabled");
      setText(link, "[data-download-label]", `Download ${release.tag}`);
    });
    document.querySelectorAll("[data-release-only]").forEach((node) => { node.hidden = false; });
    showStat("latest", release.downloads);
    renderApks(release);
  };

  // Nothing released yet: the download buttons say so instead of linking nowhere.
  const applyNoReleases = () => {
    document.querySelectorAll("[data-download]").forEach((link) => {
      link.removeAttribute("href");
      link.setAttribute("aria-disabled", "true");
      link.classList.add("is-disabled");
      setText(link, "[data-download-label]", "Coming Soon");
    });
    document.querySelectorAll("[data-release-only]").forEach((node) => { node.hidden = true; });
  };

  const apply = (data) => {
    showStat("stars", data.stars);
    showStat("forks", data.forks);
    showStat("total", data.total);
    if (data.release) applyRelease(data.release);
    else if (data.released === false) applyNoReleases();
  };

  // GitHub API, cached for an hour and backed off when rate limited.

  const readCache = () => {
    try {
      const value = JSON.parse(localStorage.getItem(config.cacheKey) || "null");
      return value && typeof value === "object" && value.data ? value : null;
    } catch {
      return null;
    }
  };

  const writeCache = (value) => {
    try {
      localStorage.setItem(config.cacheKey, JSON.stringify(value));
    } catch {
      // Storage can be unavailable in private or restricted contexts.
    }
  };

  const fetchJson = async (url) => {
    const controller = new AbortController();
    const timeout = window.setTimeout(() => controller.abort(), config.requestTimeoutMs);
    try {
      const response = await fetch(url, { headers: { Accept: "application/vnd.github+json" }, signal: controller.signal });
      if (response.status === 403 || response.status === 429) {
        const reset = Number(response.headers.get("x-ratelimit-reset"));
        const error = new Error("GitHub API rate limit reached");
        error.retryAt = reset > 0 ? reset * 1000 : Date.now() + config.cacheTtlMs;
        throw error;
      }
      if (!response.ok) throw new Error(`GitHub request failed (${response.status})`);
      return { data: await response.json(), link: response.headers.get("link") || "" };
    } finally {
      window.clearTimeout(timeout);
    }
  };

  const nextPage = (link) => link.split(",").find((part) => part.includes('rel="next"'))?.match(/<([^>]+)>/)?.[1] || "";

  const fetchReleases = async () => {
    const releases = [];
    let url = `${config.api}/releases?per_page=100`;
    for (let page = 0; url && page < config.maxReleasePages; page += 1) {
      const result = await fetchJson(url);
      if (!Array.isArray(result.data)) break;
      releases.push(...result.data);
      url = nextPage(result.link);
    }
    return releases;
  };

  const loadStats = async () => {
    const cache = readCache();
    const now = Date.now();
    if (cache) apply(cache.data);
    if (cache && (cache.expiresAt > now || cache.retryAt > now)) return;

    const [repoResult, releasesResult] = await Promise.allSettled([fetchJson(config.api), fetchReleases()]);
    const old = cache?.data || {};
    const data = { ...old };
    if (repoResult.status === "fulfilled") {
      data.stars = Number(repoResult.value.data.stargazers_count);
      data.forks = Number(repoResult.value.data.forks_count);
    }
    if (releasesResult.status === "fulfilled") {
      const published = releasesResult.value.filter((release) => !release.draft);
      data.released = published.length > 0;
      data.total = published.reduce((sum, release) => sum + sumDownloads(release), 0);
      data.release = trimRelease(published.find((release) => !release.prerelease)) || null;
    }
    const retryAt = [repoResult, releasesResult]
      .filter((result) => result.status === "rejected")
      .reduce((latest, result) => Math.max(latest, Number(result.reason?.retryAt) || 0), 0);
    const failed = repoResult.status === "rejected" || releasesResult.status === "rejected";

    apply(data);
    writeCache({ data, expiresAt: failed ? now + 5 * 60 * 1000 : now + config.cacheTtlMs, retryAt });
  };

  setUpReveals();
  loadStats().catch(() => {
    // Stats stay hidden when GitHub is unreachable; the page works without them.
  });
})();
