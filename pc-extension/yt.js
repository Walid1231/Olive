// Olive for Chrome — YouTube Music (InnerTube) helpers, shared by the panel and the player.
// Same approach as the Android app: search with the WEB_REMIX client, stream links from the
// ANDROID_VR client (no signature puzzles). Header rules in background.js add the right
// User-Agent / Origin for these requests.

const WEB_VERSION = "1.20251110.01.00";
const VR_VERSION = "1.62.27";
let visitorData = null;

async function remix(endpoint, extra) {
  const body = {
    context: { client: { clientName: "WEB_REMIX", clientVersion: WEB_VERSION, hl: "en", gl: "US", ...(visitorData ? { visitorData } : {}) } },
    ...extra,
  };
  const r = await fetch(`https://music.youtube.com/youtubei/v1/${endpoint}?prettyPrint=false`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-YouTube-Client-Name": "67", "X-YouTube-Client-Version": WEB_VERSION },
    body: JSON.stringify(body),
  });
  if (!r.ok) throw new Error(`YouTube Music ${r.status}`);
  const j = await r.json();
  if (j?.responseContext?.visitorData) visitorData = j.responseContext.visitorData;
  return j;
}

// ── JSON walking (YouTube changes layouts; walking the tree keeps us working) ──
function findAll(node, key, out = []) {
  if (Array.isArray(node)) node.forEach((n) => findAll(n, key, out));
  else if (node && typeof node === "object") {
    for (const [k, v] of Object.entries(node)) {
      if (k === key) out.push(v);
      findAll(v, key, out);
    }
  }
  return out;
}
const findFirst = (node, key) => findAll(node, key)[0];
const text = (t) => (t?.runs ? t.runs.map((r) => r.text).join("") : t?.simpleText || "");

function thumbOf(node) {
  const list = findFirst(node, "thumbnails");
  let url = Array.isArray(list) && list.length ? list[list.length - 1].url : null;
  if (!url) return null;
  if (/googleusercontent\.com|ggpht\.com/.test(url)) url = url.replace(/=w\d+-h\d+/, "=w544-h544").replace(/=s\d+/, "=s544");
  return url.startsWith("//") ? "https:" + url : url;
}

export function parseDuration(s) {
  if (!s || !/^\d+(:\d{2}){1,2}$/.test(s)) return 0;
  return s.split(":").reduce((acc, p) => acc * 60 + Number(p), 0) * 1000;
}

function parseListItem(r) {
  const cols = (r.flexColumns || []).map((c) => c.musicResponsiveListItemFlexColumnRenderer?.text);
  const title = text(cols[0]);
  if (!title) return null;
  const videoId = r.playlistItemData?.videoId
    || cols[0]?.runs?.[0]?.navigationEndpoint?.watchEndpoint?.videoId
    || findFirst(r.overlay, "watchEndpoint")?.videoId;
  if (!videoId) return null;
  const rest = cols.slice(1).map(text).filter(Boolean).join(" • ");
  const fixed = text(r.fixedColumns?.[0]?.musicResponsiveListItemFixedColumnRenderer?.text);
  const parts = rest.split(" • ").map((p) => p.trim()).filter((p) => p && p !== "Song" && p !== "Video");
  const duration = fixed || [...parts].reverse().find((p) => /^\d+(:\d{2}){1,2}$/.test(p)) || "";
  const sub = parts.filter((p) => p !== duration && !/ plays| views/.test(p));
  return { videoId, title, artist: sub[0] || "", album: sub[1] || "", art: thumbOf(r.thumbnail), duration, durationMs: parseDuration(duration) };
}

const SONGS = "EgWKAQIIAWoMEA4QChADEAQQCRAF";
const VIDEOS = "EgWKAQIQAWoMEA4QChADEAQQCRAF";

/** Songs (and long videos = audiobooks/podcasts) for a query. */
export async function search(query, { videos = false } = {}) {
  const j = await remix("search", { query, params: videos ? VIDEOS : SONGS });
  const seen = new Set();
  return findAll(j, "musicResponsiveListItemRenderer").map(parseListItem)
    .filter((s) => s && !seen.has(s.videoId) && seen.add(s.videoId));
}

export async function suggestions(input) {
  if (!input.trim()) return [];
  const j = await remix("music/get_search_suggestions", { input });
  return [...new Set(findAll(j, "searchSuggestionRenderer").map((s) => text(s.suggestion)).filter(Boolean))].slice(0, 7);
}

/** Quick picks / shelves from the YouTube Music home page. */
export async function home() {
  const j = await remix("browse", { browseId: "FEmusic_home" });
  const shelves = [];
  for (const sh of findAll(j, "musicCarouselShelfRenderer")) {
    const title = text(sh.header?.musicCarouselShelfBasicHeaderRenderer?.title);
    const items = findAll(sh.contents, "musicResponsiveListItemRenderer").map(parseListItem).filter(Boolean);
    const two = findAll(sh.contents, "musicTwoRowItemRenderer").map((r) => {
      const videoId = r.navigationEndpoint?.watchEndpoint?.videoId;
      return videoId ? { videoId, title: text(r.title), artist: text(r.subtitle).split(" • ")[0], art: thumbOf(r.thumbnailRenderer), duration: "", durationMs: 0 } : null;
    }).filter(Boolean);
    const all = [...items, ...two];
    if (title && all.length >= 3 && !/hindi|bollywood|punjabi|tamil|telugu/i.test(title)) shelves.push({ title, items: all.slice(0, 20) });
  }
  return shelves.slice(0, 6);
}

// ── Stream links (ANDROID_VR) ──────────────────────────────────────────────────
const linkCache = new Map(); // videoId → { url, expire }

export async function streamUrl(videoId, { fresh = false } = {}) {
  const c = linkCache.get(videoId);
  if (!fresh && c && c.expire - Date.now() > 10 * 60_000) return c.url;
  const body = {
    context: { client: { clientName: "ANDROID_VR", clientVersion: VR_VERSION, deviceMake: "Oculus", deviceModel: "Quest 3", androidSdkVersion: 32, osName: "Android", osVersion: "12L", hl: "en", gl: "US" } },
    videoId, contentCheckOk: true, racyCheckOk: true,
  };
  const ctl = new AbortController();
  const timer = setTimeout(() => ctl.abort(), 8000);
  try {
    const r = await fetch("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", {
      method: "POST", signal: ctl.signal,
      headers: { "Content-Type": "application/json", "X-YouTube-Client-Name": "28", "X-YouTube-Client-Version": VR_VERSION },
      body: JSON.stringify(body),
    });
    if (!r.ok) throw new Error(`player ${r.status}`);
    const j = await r.json();
    if (j?.playabilityStatus?.status !== "OK") throw new Error(j?.playabilityStatus?.reason || "Not playable");
    const formats = (j.streamingData?.adaptiveFormats || []).filter((f) => f.mimeType?.startsWith("audio/") && f.url);
    // Chrome plays both; prefer Opus (webm) for quality, AAC (mp4) as backup
    formats.sort((a, b) => (Number(b.bitrate) || 0) - (Number(a.bitrate) || 0));
    const best = formats[0];
    if (!best) throw new Error("No audio stream");
    const expire = Number(new URL(best.url).searchParams.get("expire")) * 1000 || Date.now() + 5 * 3600_000;
    linkCache.set(videoId, { url: best.url, expire });
    return best.url;
  } finally {
    clearTimeout(timer);
  }
}

export function forgetLink(videoId) { linkCache.delete(videoId); }

/** A song from the phone without a YouTube id → best match by title + artist. */
export async function matchTrack(t) {
  const results = await search(`${t.title} ${t.artist || ""}`.trim());
  if (!results.length) return null;
  const want = (t.durationMs || 0) / 1000;
  const scored = results.slice(0, 6).map((r) => ({ r, d: want ? Math.abs(r.durationMs / 1000 - want) : 0 }));
  scored.sort((a, b) => a.d - b.d);
  return want && scored[0].d > 20 ? results[0] : scored[0].r;
}
