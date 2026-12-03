// Filion website: scroll reveals and live GitHub data (stats, version, APK links).
"use strict";

const REPO = "qtremors/filion";
const API = `https://api.github.com/repos/${REPO}`;

const compact = new Intl.NumberFormat("en", { notation: "compact", maximumFractionDigits: 1 });
const dateFormat = new Intl.DateTimeFormat("en", { year: "numeric", month: "short", day: "numeric" });

// APK variants by file name suffix, in the order they are offered.
const VARIANTS = [
  { abi: "arm64-v8a", title: "64-bit ARM", note: "Most phones", recommended: true },
  { abi: "", title: "Universal", note: "Any device" },
  { abi: "armeabi-v7a", title: "32-bit ARM", note: "Older phones" },
  { abi: "x86_64", title: "x86_64", note: "Emulators and Chromebooks" },
  { abi: "x86", title: "x86", note: "Older emulators" },
];

document.addEventListener("DOMContentLoaded", () => {
  initReveal();
  loadGitHub();
});

function initReveal() {
  const items = document.querySelectorAll(".reveal");
  const showAll = () => items.forEach((el) => el.classList.add("is-in"));

  if (!("IntersectionObserver" in window) || matchMedia("(prefers-reduced-motion: reduce)").matches) {
    showAll();
    return;
  }

  const observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          entry.target.classList.add("is-in");
          observer.unobserve(entry.target);
        }
      }
    },
    { rootMargin: "0px 0px -8% 0px" }
  );
  items.forEach((el) => observer.observe(el));

  // Never leave content hidden if the observer is late (background tabs, slow devices).
  setTimeout(() => {
    observer.disconnect();
    showAll();
  }, 2500);
}

async function getJson(url) {
  const response = await fetch(url, { headers: { Accept: "application/vnd.github+json" } });
  if (!response.ok) throw new Error(`${response.status} ${url}`);
  return { data: await response.json(), next: nextLink(response.headers.get("link")) };
}

function nextLink(header) {
  const part = header?.split(",").find((link) => link.includes('rel="next"'));
  return part?.match(/<([^>]+)>/)?.[1] || "";
}

async function getReleases() {
  const releases = [];
  let url = `${API}/releases?per_page=100`;
  for (let page = 0; url && page < 5; page++) {
    const { data, next } = await getJson(url);
    if (!Array.isArray(data)) break;
    releases.push(...data);
    url = next;
  }
  return releases;
}

const downloadsOf = (release) =>
  (release.assets || []).reduce((sum, asset) => sum + (asset.download_count || 0), 0);

async function loadGitHub() {
  const [repo, releases] = await Promise.allSettled([getJson(API), getReleases()]);

  if (repo.status === "fulfilled") {
    setStat("stars", repo.value.data.stargazers_count);
    setStat("forks", repo.value.data.forks_count);
  }

  if (releases.status === "fulfilled") {
    const published = releases.value.filter((r) => !r.draft);
    const latest = published.find((r) => !r.prerelease);
    if (latest) {
      setStat("total", published.reduce((sum, r) => sum + downloadsOf(r), 0));
      setStat("latest", downloadsOf(latest));
      const label = document.querySelector("[data-latest-label]");
      if (label) label.textContent = `${latest.tag_name} Downloads`;
      showRelease(latest);
    }
  }

  finishStats();
}

function setStat(name, value) {
  if (!Number.isFinite(value)) return;
  const tile = document.querySelector(`[data-stat="${name}"]`);
  if (!tile) return;
  tile.querySelector(".stat__value").textContent = compact.format(value);
  tile.hidden = false;
}

// Drop tiles that never got a value, so the connected group keeps its corners.
function finishStats() {
  const stats = document.getElementById("stats");
  if (!stats) return;
  stats.querySelectorAll(".stat[hidden]").forEach((tile) => tile.remove());
  const count = stats.children.length;
  stats.dataset.count = String(count);
  stats.hidden = count === 0;
}

function showRelease(release) {
  document.querySelectorAll("[data-version]").forEach((el) => {
    el.textContent = release.tag_name;
    el.hidden = false;
  });

  const info = document.querySelector("[data-release]");
  if (info) {
    info.textContent = `Latest: ${release.tag_name}`;
    if (release.published_at) {
      const date = document.createElement("span");
      date.textContent = ` · ${dateFormat.format(new Date(release.published_at))}`;
      info.append(date);
    }
    info.hidden = false;
  }

  const apks = (release.assets || []).filter((asset) => asset.name.toLowerCase().endsWith(".apk"));
  if (apks.length) renderApks(apks);
}

function variantOf(name) {
  const match = name.match(/-(arm64-v8a|armeabi-v7a|x86_64|x86)\.apk$/i);
  const abi = match ? match[1].toLowerCase() : "";
  return VARIANTS.find((v) => v.abi === abi);
}

function renderApks(apks) {
  const list = document.getElementById("apks");
  if (!list) return;

  const rows = apks
    .map((asset) => ({ asset, variant: variantOf(asset.name) }))
    .filter((row) => row.variant)
    .sort((a, b) => VARIANTS.indexOf(a.variant) - VARIANTS.indexOf(b.variant));
  if (!rows.length) return;

  list.replaceChildren(...rows.map(({ asset, variant }) => apkRow(asset, variant)));
}

function apkRow(asset, variant) {
  const item = document.createElement("li");
  const link = document.createElement("a");
  link.className = `row row--link${variant.recommended ? " row--primary" : ""}`;
  link.href = asset.browser_download_url;
  link.setAttribute("download", "");

  const icon = document.createElement("span");
  icon.className = "row__icon";
  icon.append(useIcon(variant.abi ? "i-phone" : "i-cube"));

  const text = document.createElement("span");
  text.className = "row__text";
  const title = document.createElement("strong");
  title.textContent = variant.title;
  if (variant.recommended) {
    const pill = document.createElement("span");
    pill.className = "row__pill";
    pill.textContent = "Recommended";
    title.append(pill);
  }
  const note = document.createElement("span");
  const size = asset.size ? ` · ${(asset.size / 1048576).toFixed(1)} MB` : "";
  note.textContent = variant.note + size;
  text.append(title, note);

  const end = useIcon("i-download");
  end.classList.add("row__end");

  link.append(icon, text, end);
  link.setAttribute("aria-label", `Download ${variant.title} APK, ${asset.name}`);
  item.append(link);
  return item;
}

function useIcon(id) {
  const ns = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("class", "icon");
  svg.setAttribute("aria-hidden", "true");
  const use = document.createElementNS(ns, "use");
  use.setAttribute("href", `#${id}`);
  svg.append(use);
  return svg;
}
