// Olive for Chrome — background: opens the side panel, keeps the player page alive,
// remembers the queue, media keys, and the header rules YouTube needs.

const VR_UA = "com.google.android.apps.youtube.vr.oculus/1.62.27 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip";

// Only Olive's own requests (not your tabs) get these headers — tabIds: [-1]
const RULES = [
  {
    id: 1, priority: 1,
    action: { type: "modifyHeaders", requestHeaders: [
      { header: "origin", operation: "set", value: "https://music.youtube.com" },
      { header: "referer", operation: "set", value: "https://music.youtube.com/" },
    ] },
    condition: { requestDomains: ["music.youtube.com"], tabIds: [-1] },
  },
  {
    id: 2, priority: 1,
    action: { type: "modifyHeaders", requestHeaders: [
      { header: "user-agent", operation: "set", value: VR_UA },
      { header: "origin", operation: "remove" },
      { header: "referer", operation: "remove" },
    ] },
    condition: { urlFilter: "||www.youtube.com/youtubei/v1/player", tabIds: [-1] },
  },
  {
    id: 3, priority: 1,
    action: { type: "modifyHeaders", requestHeaders: [
      { header: "user-agent", operation: "set", value: VR_UA },
      { header: "origin", operation: "remove" },
      { header: "referer", operation: "remove" },
    ] },
    condition: { requestDomains: ["googlevideo.com"], tabIds: [-1] },
  },
];

async function setupRules() {
  await chrome.declarativeNetRequest.updateSessionRules({
    removeRuleIds: RULES.map((r) => r.id),
    addRules: RULES,
  });
}
setupRules().catch((e) => console.warn("rules", e));
chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: true }).catch(() => {});

let creating = null;
async function ensureEngine() {
  const has = await chrome.runtime.getContexts({ contextTypes: ["OFFSCREEN_DOCUMENT"] });
  if (has.length) return;
  creating ??= chrome.offscreen.createDocument({
    url: "offscreen.html",
    reasons: ["AUDIO_PLAYBACK"],
    justification: "Plays your music while the Olive panel is closed",
  }).finally(() => { creating = null; });
  await creating;
}

// Remember the queue so it survives Chrome closing the player while paused
let saveTimer = null;
function saveState(s) {
  clearTimeout(saveTimer);
  saveTimer = setTimeout(() => {
    chrome.storage.local.set({ lastState: { queue: s.queue.slice(0, 300), index: s.index, pos: s.pos, volume: s.volume } });
  }, 800);
}

chrome.runtime.onMessage.addListener((msg, _sender, reply) => {
  if (msg?.type === "state") { saveState(msg.state); return; }
  if (msg?.to !== "background") return;
  if (msg.type === "ensure-engine") {
    ensureEngine().then(() => reply({ ok: true }), (e) => reply({ ok: false, error: String(e) }));
    return true;
  }
  if (msg.type === "engine-ready") {
    chrome.storage.local.get("lastState").then(({ lastState }) => {
      chrome.runtime.sendMessage({ to: "engine", cmd: "restore", state: lastState || null }).catch(() => {});
    });
  }
});

chrome.commands.onCommand.addListener(async (command) => {
  await ensureEngine();
  const cmd = { "play-pause": "toggle", "next-track": "next", "previous-track": "prev" }[command];
  if (cmd) chrome.runtime.sendMessage({ to: "engine", cmd }).catch(() => {});
});
