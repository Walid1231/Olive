// Olive for Chrome — lyrics from LRCLIB (same matching as the Android app).

const cache = new Map();

function words(x) {
  return new Set(x.toLowerCase().replace(/[^\p{L}\p{N} ]/gu, " ").split(" ").filter((w) => w.length > 1));
}
function similar(a, b) {
  const wa = words(a || ""), wb = words(b || "");
  if (!wa.size || !wb.size) return 0;
  let n = 0; wa.forEach((w) => wb.has(w) && n++);
  return n / Math.min(wa.size, wb.size);
}

/** "Artist - Song (Official Video) | Movie" → { title: "Song", artist: "Artist" } */
export function cleanUp(rawTitle, rawArtist) {
  let title = rawTitle.replace(/_/g, " ").split(" | ")[0].split(" ｜ ")[0];
  let artist = rawArtist && rawArtist !== "<unknown>" ? rawArtist : "";
  const dash = title.match(/\s[-–—]\s/);
  if (dash) {
    const left = title.slice(0, dash.index).trim(), right = title.slice(dash.index + dash[0].length).trim();
    if (left && right) { artist = left; title = right; }
  }
  title = title
    .replace(/[([{][^)\]}]*[)\]}]/g, " ")
    .replace(/\s(ft\.?|feat\.?|featuring)\s.*$/i, " ")
    .replace(/\b(official\s*(music\s*)?(video|audio|lyric(al)?s?\s*video)?|full\s*(video|song|music|audio)?\s*(song|video)?|lyrics?\s*video|lyrical|lyrics?|music\s*video|video\s*song|audio\s*song|hd|4k|1080p|720p|remastered(\s*\d{4})?|visualizer|explicit)\b/gi, " ")
    .replace(/[|•·~:"“”]+/g, " ").replace(/\s{2,}/g, " ").trim();
  artist = artist.replace(/\s*-\s*topic$/i, "")
    .replace(/vevo$|\bofficial\b|\brecords?\b|\bmusic\b|\bbeats?\b|\bentertainment\b/gi, " ")
    .replace(/\s(ft\.?|feat\.?|&|,|x)\s.*$/i, "").replace(/\s{2,}/g, " ").trim();
  return { title: title || rawTitle, artist };
}

function parseLrc(raw) {
  if (!raw) return [];
  const stamp = /\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]/g;
  const out = [];
  for (const line of raw.split("\n")) {
    const stamps = [...line.matchAll(stamp)];
    if (!stamps.length) continue;
    const last = stamps[stamps.length - 1];
    const txt = line.slice(last.index + last[0].length).trim();
    if (!txt) continue;
    for (const m of stamps) {
      const f = m[3] || "";
      const ms = f.length === 0 ? 0 : f.length === 1 ? +f * 100 : f.length === 2 ? +f * 10 : +f.slice(0, 3);
      out.push({ t: +m[1] * 60000 + +m[2] * 1000 + ms, text: txt });
    }
  }
  return out.sort((a, b) => a.t - b.t);
}

async function lrclib(params) {
  const u = new URL("https://lrclib.net/api/search");
  Object.entries(params).forEach(([k, v]) => v && u.searchParams.set(k, v));
  try {
    const r = await fetch(u);
    return r.ok ? await r.json() : [];
  } catch { return []; }
}

/** → { synced: [{t,text}], plain: string|null } or null when nothing fits. */
export async function getLyrics(rawTitle, rawArtist, durationMs) {
  const key = `${rawTitle}|${rawArtist}|${Math.round(durationMs / 2000)}`;
  if (cache.has(key)) return cache.get(key);
  const { title, artist } = cleanUp(rawTitle, rawArtist);
  const dur = durationMs / 1000;
  const has = (o) => o.syncedLyrics && o.syncedLyrics !== "null";
  const good = (o) => has(o) && (!dur || Math.abs(o.duration - dur) <= 4) && similar(o.trackName, title) >= 0.6;
  const seen = new Set(); const cands = [];
  const add = (arr) => arr.forEach((o) => { if (!seen.has(o.id)) { seen.add(o.id); cands.push(o); } });
  if (artist) add(await lrclib({ track_name: title, artist_name: artist }));
  if (!cands.some(good)) add(await lrclib({ track_name: title }));
  if (!cands.some(good)) add(await lrclib({ q: `${title} ${artist}`.trim() }));
  const score = (o) => {
    let s = has(o) ? 3 : 0;
    const t = similar(o.trackName, title);
    s += t * 4;
    if (artist) s += similar(o.artistName, artist) * 1.5;
    if (dur) { const d = Math.abs((o.duration || 0) - dur); s += d <= 2 ? 4 : d <= 5 ? 3 : d <= 12 ? 1 : d <= 30 ? -1 : -4; }
    if (t < 0.3) s -= 6;
    return s;
  };
  const best = cands.filter((o) => !o.instrumental).sort((a, b) => score(b) - score(a))[0];
  const result = best && score(best) > 0
    ? { synced: parseLrc(best.syncedLyrics), plain: best.plainLyrics && best.plainLyrics !== "null" ? best.plainLyrics : null }
    : null;
  if (result && !result.synced.length && !result.plain) { cache.set(key, null); return null; }
  cache.set(key, result);
  return result;
}
