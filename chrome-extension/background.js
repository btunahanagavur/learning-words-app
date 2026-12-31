const BRIDGE_BASE = "http://127.0.0.1:47831";
const TIMEOUT_MS = 1800;

function isSensitiveText(text) {
  if (!text) return false;
  const s = String(text);
  // E-posta
  if (/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/.test(s)) return true;
  // TR IBAN
  if (/\bTR\d{2}[\s-]?(?:\d{4}[\s-]?){5}\d{2}\b/i.test(s)) return true;
  // Kredi karti (13-19 rakam) veya TCKN (11 rakam)
  const digitsOnly = s.replace(/[\s-]/g, "");
  if (/^\d{11}$/.test(digitsOnly) || /\d{13,19}/.test(digitsOnly)) return true;
  // Yaygin API / gizli anahtar on ekleri
  if (/\b(AIza[0-9A-Za-z_-]{20,}|sk-[0-9A-Za-z_-]{20,}|ghp_[0-9A-Za-z]{20,}|xox[baprs]-[0-9A-Za-z-]{10,})\b/.test(s)) return true;
  return false;
}

async function fetchWithTimeout(url, options = {}) {
  const controller = new AbortController();
  const id = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(id);
  }
}

async function getPendingWords() {
  const data = await chrome.storage.local.get({ pendingWords: [] });
  return Array.isArray(data.pendingWords) ? data.pendingWords : [];
}

async function savePendingWord(item) {
  const list = await getPendingWords();
  const key = item.word.trim().toLowerCase();
  const existingIdx = list.findIndex((x) => (x.word || "").trim().toLowerCase() === key);
  const record = {
    word: item.word.trim(),
    meaning: (item.turkish || "").trim(),
    example: (item.exampleEn || "").trim(),
    exampleMeaning: (item.exampleTr || "").trim(),
    savedAt: Date.now()
  };
  if (existingIdx >= 0) {
    list[existingIdx] = { ...list[existingIdx], ...record };
  } else {
    list.unshift(record);
  }
  await chrome.storage.local.set({ pendingWords: list.slice(0, 500) });
  return existingIdx >= 0;
}

chrome.runtime.onMessage.addListener((msg, _sender, sendResponse) => {
  (async () => {
    try {
      if (msg.type === "health") {
        const res = await fetchWithTimeout(`${BRIDGE_BASE}/health`);
        if (!res.ok) return sendResponse({ ok: false });
        const json = await res.json();
        return sendResponse({ ok: Boolean(json.ok), app: json.app || "Boltfolio", version: json.version || "" });
      }

      if (msg.type === "lookup") {
        const word = (msg.word || "").trim();
        if (!word || isSensitiveText(word)) {
          return sendResponse({ ok: false, error: "sensitive" });
        }
        const res = await fetchWithTimeout(`${BRIDGE_BASE}/lookup`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ word })
        });
        const json = await res.json();
        if (!res.ok) {
          return sendResponse({ ok: false, error: json.error || "lookup_failed" });
        }
        return sendResponse({ ok: true, bridgeOnline: true, data: json });
      }

      if (msg.type === "save") {
        const word = (msg.word || "").trim();
        const turkish = (msg.turkish || "").trim();
        const context = (msg.context || "").trim();
        if (!word || isSensitiveText(word) || isSensitiveText(turkish) || isSensitiveText(context)) {
          return sendResponse({ ok: false, error: "sensitive" });
        }
        try {
          const res = await fetchWithTimeout(`${BRIDGE_BASE}/save`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ word, turkish, context })
          });
          if (res.ok) {
            const json = await res.json();
            return sendResponse({ ok: true, mode: "desktop", alreadyExisted: Boolean(json.alreadyExisted) });
          }
          const errJson = await res.json().catch(() => ({}));
          if (res.status === 400 && errJson.error === "sensitive") {
            return sendResponse({ ok: false, error: "sensitive" });
          }
        } catch (_offlineErr) {
          // PC uygulamasi kapaliysa yerel eklenti deposuna kaydet.
        }
        const alreadyExisted = await savePendingWord({
          word,
          turkish,
          exampleEn: msg.exampleEn || "",
          exampleTr: msg.exampleTr || ""
        });
        return sendResponse({ ok: true, mode: "local", alreadyExisted });
      }

      return sendResponse({ ok: false, error: "unknown_message" });
    } catch (_err) {
      return sendResponse({ ok: false, bridgeOnline: false, error: "offline" });
    }
  })();
  return true;
});
