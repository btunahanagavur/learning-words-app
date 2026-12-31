import { find } from "./lookup.js";

const BRIDGE_BASE = "http://127.0.0.1:47831";
const TIMEOUT_MS = 450;

let dictPromise = null;
function dictionary() {
  dictPromise ??= (async () => {
    const res = await fetch(chrome.runtime.getURL("dict.json.gz"));
    return new Response(res.body.pipeThrough(new DecompressionStream("gzip"))).json();
  })().catch((e) => {
    dictPromise = null;
    throw e;
  });
  return dictPromise;
}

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

let writeQueue = Promise.resolve();
function mutatePendingWords(fn) {
  writeQueue = writeQueue.catch(() => {}).then(async () => {
    const data = await chrome.storage.local.get({ pendingWords: [] });
    const list = Array.isArray(data.pendingWords) ? data.pendingWords : [];
    const { nextList, result } = fn(list);
    await chrome.storage.local.set({ pendingWords: nextList });
    return result;
  });
  return writeQueue;
}

function savePendingWord(item) {
  return mutatePendingWords((list) => {
    const key = item.word.trim().toLowerCase();
    const existingIdx = list.findIndex((x) => (x.word || "").trim().toLowerCase() === key);
    const record = {
      word: item.word.trim(),
      meaning: (item.turkish || "").trim(),
      example: (item.exampleEn || "").trim(),
      exampleMeaning: (item.exampleTr || "").trim(),
      savedAt: Date.now()
    };
    const nextList = list.slice();
    if (existingIdx >= 0) {
      nextList[existingIdx] = { ...nextList[existingIdx], ...record };
    } else {
      nextList.unshift(record);
    }
    return { nextList: nextList.slice(0, 5000), result: existingIdx >= 0 };
  });
}

chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
  if (sender.id !== chrome.runtime.id || !msg) return false;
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
        let bridgeOnline = false;
        try {
          const res = await fetchWithTimeout(`${BRIDGE_BASE}/lookup`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ word })
          });
          if (res.ok) {
            bridgeOnline = true;
            const json = await res.json();
            if (json && json.found) {
              return sendResponse({ ok: true, bridgeOnline: true, offlineDict: false, data: json });
            }
          }
        } catch (_offlineErr) {
          // PC koprusu kapaliysa dahili sozluge dus.
        }
        const hit = find(await dictionary(), word.slice(0, 200));
        if (hit) {
          return sendResponse({
            ok: true,
            bridgeOnline,
            offlineDict: true,
            data: {
              found: true,
              word: hit.word,
              phonetic: hit.ipa || "",
              turkish: hit.turkish,
              exampleEn: (hit.en || "").split("\n")[0] || "",
              exampleTr: (hit.tr || "").split("\n")[0] || "",
              trLink: hit.link || null,
              fromForm: hit.from || ""
            }
          });
        }
        return sendResponse({ ok: true, bridgeOnline, offlineDict: true, data: { found: false } });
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

      if (msg.type === "clear" && !sender.tab) {
        await mutatePendingWords(() => ({ nextList: [], result: true }));
        return sendResponse({ ok: true });
      }

      return sendResponse({ ok: false, error: "unknown_message" });
    } catch (_err) {
      return sendResponse({ ok: false, bridgeOnline: false, error: "offline" });
    }
  })();
  return true;
});
