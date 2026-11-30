// Olive for Chrome — sign in with Google (same Olive account as the phone) and read the
// library the phone synced (users/{uid}/library). Firebase is used through its REST API.
import { CONFIG } from "./config.js";

export const accountReady = Boolean(CONFIG.apiKey && CONFIG.webClientId && CONFIG.projectId);

async function saved() { return (await chrome.storage.local.get("account")).account || null; }
async function save(a) { await chrome.storage.local.set({ account: a }); }

export async function currentUser() {
  const a = await saved();
  return a ? { uid: a.uid, name: a.name, photo: a.photo } : null;
}

export async function signIn() {
  if (!accountReady) throw new Error("Sign-in isn't set up in this build");
  const redirect = chrome.identity.getRedirectURL();
  const nonce = crypto.randomUUID();
  const url = new URL("https://accounts.google.com/o/oauth2/v2/auth");
  url.search = new URLSearchParams({
    client_id: CONFIG.webClientId, response_type: "id_token", redirect_uri: redirect,
    scope: "openid email profile", nonce, prompt: "select_account",
  });
  const back = await chrome.identity.launchWebAuthFlow({ url: url.href, interactive: true });
  const idToken = new URLSearchParams(new URL(back).hash.slice(1)).get("id_token");
  if (!idToken) throw new Error("Google sign-in was cancelled");
  const r = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=${CONFIG.apiKey}`, {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ postBody: `id_token=${idToken}&providerId=google.com`, requestUri: "http://localhost", returnSecureToken: true }),
  });
  const j = await r.json();
  if (!r.ok) throw new Error(j?.error?.message || "Sign-in failed");
  const a = {
    uid: j.localId, name: j.displayName || j.email || "You", photo: j.photoUrl || null,
    idToken: j.idToken, refreshToken: j.refreshToken, expires: Date.now() + (Number(j.expiresIn) - 60) * 1000,
  };
  await save(a);
  return { uid: a.uid, name: a.name, photo: a.photo };
}

export async function signOut() { await chrome.storage.local.remove("account"); }

async function token() {
  const a = await saved();
  if (!a) throw new Error("Not signed in");
  if (Date.now() < a.expires) return a;
  const r = await fetch(`https://securetoken.googleapis.com/v1/token?key=${CONFIG.apiKey}`, {
    method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "refresh_token", refresh_token: a.refreshToken }),
  });
  const j = await r.json();
  if (!r.ok) { await signOut(); throw new Error("Please sign in again"); }
  Object.assign(a, { idToken: j.id_token, refreshToken: j.refresh_token, expires: Date.now() + (Number(j.expires_in) - 60) * 1000 });
  await save(a);
  return a;
}

const val = (v) => v?.stringValue ?? (v?.integerValue != null ? Number(v.integerValue) : v?.booleanValue ?? null);

/** [{ id, name, kind, tracks: [{ title, artist, art, videoId, durationMs, audiobook }] }] */
export async function library() {
  const a = await token();
  const url = `https://firestore.googleapis.com/v1/projects/${CONFIG.projectId}/databases/(default)/documents/users/${a.uid}/library?pageSize=100`;
  const r = await fetch(url, { headers: { Authorization: `Bearer ${a.idToken}` } });
  if (!r.ok) throw new Error(r.status === 403 ? "Library access was refused — publish the new Firestore rules" : "Couldn't load your library");
  const j = await r.json();
  return (j.documents || []).map((d) => {
    const f = d.fields || {};
    const tracks = (f.tracks?.arrayValue?.values || []).map((v) => {
      const m = v.mapValue?.fields || {};
      return {
        title: val(m.t) || "", artist: val(m.a) || "", art: val(m.art) || null,
        videoId: val(m.v) || null, durationMs: val(m.d) || 0, audiobook: Boolean(val(m.b)),
      };
    }).filter((t) => t.title);
    return { id: d.name.split("/").pop(), name: val(f.name) || "Playlist", kind: val(f.kind), order: val(f.order) ?? 99, tracks };
  }).sort((x, y) => x.order - y.order);
}
