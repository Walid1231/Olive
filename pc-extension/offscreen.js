// Olive for Chrome — the player. Lives in an offscreen document so music keeps playing
// when the side panel is closed. Owns the queue; the panel only sends commands.
import { streamUrl, forgetLink, matchTrack } from "./yt.js";

const audio = new Audio();
audio.preload = "auto";

let queue = [];
let index = -1;
let loading = false;
let loadedIndex = -1;     // which queue item is in <audio>
let restorePos = 0;       // resume point after Chrome closed the player while paused
let retried = false;
let lastEmit = 0;

const cur = () => queue[index] || null;

function state() {
  const t = cur();
  return {
    queue, index, track: t, loading,
    playing: !audio.paused && !audio.ended,
    pos: loadedIndex === index ? audio.currentTime * 1000 : restorePos,
    dur: (isFinite(audio.duration) && loadedIndex === index ? audio.duration * 1000 : 0) || t?.durationMs || 0,
    volume: audio.volume,
    at: Date.now(),
  };
}

function emit(force = false) {
  const now = Date.now();
  if (!force && now - lastEmit < 450) return;
  lastEmit = now;
  chrome.runtime.sendMessage({ type: "state", state: state() }).catch(() => {});
}

function toast(text) { chrome.runtime.sendMessage({ type: "toast", text }).catch(() => {}); }

async function resolveId(t) {
  if (t.videoId) return t.videoId;
  const m = await matchTrack(t);           // songs from the phone without a YouTube id
  if (!m) return null;
  t.videoId = m.videoId;
  t.art = t.art || m.art;
  t.durationMs = t.durationMs || m.durationMs;
  return t.videoId;
}

async function load(i, { autoplay = true, startMs = 0, fresh = false } = {}) {
  if (i < 0 || i >= queue.length) return;
  index = i;
  loading = true;
  emit(true);
  const t = queue[i];
  try {
    const id = await resolveId(t);
    if (!id) throw new Error("not found");
    const url = await streamUrl(id, { fresh });
    if (index !== i) return;                 // the user already moved on
    audio.src = url;
    loadedIndex = i;
    if (startMs > 0) audio.currentTime = startMs / 1000;
    setMediaSession(t);
    if (autoplay) await audio.play();
    prefetch(i + 1);
  } catch (e) {
    if (index !== i) return;
    if (e?.name === "AbortError" || e?.name === "NotAllowedError") return;
    skipBroken(t);
  } finally {
    if (index === i) { loading = false; emit(true); }
  }
}

/** Get the next song's link while this one plays — it then starts without a wait. */
function prefetch(i) {
  const t = queue[i];
  if (!t) return;
  resolveId(t).then((id) => id && streamUrl(id)).catch(() => {});
}

function skipBroken(t) {
  loading = false;
  if (index < queue.length - 1) {
    toast(`Skipped “${t?.title || "a song"}” — not available right now`);
    retried = false;
    load(index + 1);
  } else {
    toast(`“${t?.title || "This song"}” isn't available right now`);
    emit(true);
  }
}

audio.addEventListener("error", () => {
  const t = cur();
  if (!t || loadedIndex !== index) return;
  if (!retried) {                            // an expired link: fetch a fresh one quietly
    retried = true;
    forgetLink(t.videoId);
    load(index, { startMs: audio.currentTime * 1000, fresh: true });
  } else skipBroken(t);
});
audio.addEventListener("playing", () => { retried = false; loading = false; emit(true); });
audio.addEventListener("waiting", () => { loading = true; emit(true); });
audio.addEventListener("pause", () => emit(true));
audio.addEventListener("timeupdate", () => emit());
audio.addEventListener("ended", () => { if (index < queue.length - 1) load(index + 1); else emit(true); });

function setMediaSession(t) {
  if (!("mediaSession" in navigator)) return;
  navigator.mediaSession.metadata = new MediaMetadata({
    title: t.title, artist: t.artist || "",
    artwork: t.art ? [{ src: t.art, sizes: "544x544" }] : [],
  });
}
if ("mediaSession" in navigator) {
  navigator.mediaSession.setActionHandler("play", () => toggle(true));
  navigator.mediaSession.setActionHandler("pause", () => toggle(false));
  navigator.mediaSession.setActionHandler("nexttrack", () => next());
  navigator.mediaSession.setActionHandler("previoustrack", () => prev());
}

function toggle(force) {
  if (!cur()) return;
  const play = force ?? audio.paused;
  if (play) {
    if (loadedIndex !== index) load(index, { startMs: restorePos });
    else audio.play().catch(() => {});
  } else audio.pause();
}
function next() { if (index < queue.length - 1) load(index + 1); }
function prev() {
  if (audio.currentTime > 3 || index === 0) { audio.currentTime = 0; emit(true); }
  else load(index - 1);
}

chrome.runtime.onMessage.addListener((msg, _sender, reply) => {
  if (msg?.to !== "engine") return;
  switch (msg.cmd) {
    case "play-queue":
      queue = msg.queue.map((t) => ({ ...t }));
      retried = false;
      load(msg.index ?? 0);
      break;
    case "play-next": {
      const at = Math.max(index + 1, 0);
      queue.splice(at, 0, { ...msg.track });
      if (index < 0) load(0); else { emit(true); toast("Playing next"); }
      break;
    }
    case "jump": load(msg.index); break;
    case "toggle": toggle(); break;
    case "next": next(); break;
    case "prev": prev(); break;
    case "seek":
      if (loadedIndex === index) audio.currentTime = Math.max(0, msg.ms / 1000);
      else restorePos = msg.ms;
      emit(true);
      break;
    case "volume": audio.volume = Math.min(1, Math.max(0, msg.value)); emit(true); break;
    case "restore":
      if (msg.state?.queue?.length && !queue.length) {
        queue = msg.state.queue; index = msg.state.index; restorePos = msg.state.pos || 0;
        if (typeof msg.state.volume === "number") audio.volume = msg.state.volume;
      }
      emit(true);
      break;
    case "get-state": reply(state()); return true;
  }
});

// Ask for the last session (Chrome closes this page after a long pause)
chrome.runtime.sendMessage({ to: "background", type: "engine-ready" }).catch(() => {});
