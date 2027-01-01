import { find } from "./lookup.js";

const BRIDGE_BASE = "http://127.0.0.1:47831";
const TIMEOUT_MS = 250;
const SAVE_TIMEOUT_MS = 2000;
const ONLINE_TIMEOUT_MS = 4000;
let bridgeDownUntil = 0;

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
dictionary().catch(() => {});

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

async function fetchWithTimeout(url, options = {}, timeoutMs = TIMEOUT_MS) {
  const controller = new AbortController();
  const id = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(id);
  }
}

async function fetchMyMemory(query, langpair) {
  try {
    const url = `https://api.mymemory.translated.net/get?q=${encodeURIComponent(query)}&langpair=${encodeURIComponent(langpair)}`;
    const res = await fetchWithTimeout(url, {}, ONLINE_TIMEOUT_MS);
    if (!res.ok) return "";
    const json = await res.json();
    const raw = (json?.responseData?.translatedText || "").trim();
    if (!raw || /MYMEMORY WARNING|INVALID TARGET|NO QUERY SPECIFIED/i.test(raw)) return "";
    return raw;
  } catch (_e) {
    return "";
  }
}

async function fetchFreeDict(word) {
  try {
    if (!/^[A-Za-z-]+$/.test(word)) return null;
    const url = `https://api.dictionaryapi.dev/api/v2/entries/en/${encodeURIComponent(word.toLowerCase())}`;
    const res = await fetchWithTimeout(url, {}, ONLINE_TIMEOUT_MS);
    if (!res.ok) return null;
    const arr = await res.json();
    if (!Array.isArray(arr) || arr.length === 0) return null;
    const item = arr[0];
    const phonetic = item.phonetic || (Array.isArray(item.phonetics) ? (item.phonetics.find((p) => p?.text)?.text || "") : "");
    let partOfSpeech = "";
    let exampleEn = "";
    if (Array.isArray(item.meanings)) {
      for (const m of item.meanings) {
        if (!partOfSpeech && m?.partOfSpeech) partOfSpeech = m.partOfSpeech;
        if (!exampleEn && Array.isArray(m?.definitions)) {
          const defWithEx = m.definitions.find((d) => d?.example);
          if (defWithEx) exampleEn = defWithEx.example;
        }
      }
    }
    return { word: item.word || word, phonetic, partOfSpeech, exampleEn };
  } catch (_e) {
    return null;
  }
}

async function lookupOnlineFallback(rawWord) {
  const clean = rawWord.trim();
  if (!clean || isSensitiveText(clean)) return { found: false };
  const hasTurkishChars = /[çğıöşüÇĞİÖŞÜ]/.test(clean);
  if (hasTurkishChars) {
    const en = await fetchMyMemory(clean, "tr|en");
    if (en && en.toLowerCase() !== clean.toLowerCase()) {
      const primaryEn = en.split(",")[0].trim();
      const dict = await fetchFreeDict(primaryEn);
      return {
        found: true,
        onlineFallback: true,
        word: dict?.word || primaryEn,
        phonetic: dict?.phonetic || "",
        partOfSpeech: dict?.partOfSpeech || "",
        turkish: clean,
        exampleEn: dict?.exampleEn || "",
        exampleTr: ""
      };
    }
    return { found: false, onlineAttempted: true };
  }

  const [dict, trRaw] = await Promise.all([
    fetchFreeDict(clean),
    fetchMyMemory(clean, "en|tr")
  ]);
  const usableTr = trRaw && trRaw.toLowerCase() !== clean.toLowerCase() ? trRaw : "";
  if (usableTr) {
    return {
      found: true,
      onlineFallback: true,
      word: dict?.word || clean,
      phonetic: dict?.phonetic || "",
      partOfSpeech: dict?.partOfSpeech || "",
      turkish: usableTr,
      exampleEn: dict?.exampleEn || "",
      exampleTr: ""
    };
  }
  if (!dict) {
    const reverseEn = await fetchMyMemory(clean, "tr|en");
    if (reverseEn && reverseEn.toLowerCase() !== clean.toLowerCase()) {
      const primaryEn = reverseEn.split(",")[0].trim();
      const revDict = await fetchFreeDict(primaryEn);
      return {
        found: true,
        onlineFallback: true,
        word: revDict?.word || primaryEn,
        phonetic: revDict?.phonetic || "",
        partOfSpeech: revDict?.partOfSpeech || "",
        turkish: clean,
        exampleEn: revDict?.exampleEn || "",
        exampleTr: ""
      };
    }
  }
  return { found: false, onlineAttempted: true };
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

function bridgePost(path, body, timeoutMs) {
  return fetchWithTimeout(`${BRIDGE_BASE}${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
  }, timeoutMs);
}

// Uygulama kapalıyken eklentiye kaydedilenler, uygulama açılınca deftere aktarılır
let flushing = null;
function flushPending() {
  flushing ??= (async () => {
    const { pendingWords = [] } = await chrome.storage.local.get("pendingWords");
    for (const item of pendingWords) {
      const res = await bridgePost("/save", { word: item.word, turkish: item.meaning || "", context: "" }, SAVE_TIMEOUT_MS);
      if (!res.ok) continue;
      await mutatePendingWords((list) => ({
        nextList: list.filter((w) => w.word !== item.word || w.savedAt !== item.savedAt),
        result: true
      }));
    }
  })().catch(() => {}).finally(() => { flushing = null; });
  return flushing;
}

chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
  if (sender.id !== chrome.runtime.id || !msg) return false;
  (async () => {
    try {
      if (msg.type === "health") {
        const res = await fetchWithTimeout(`${BRIDGE_BASE}/health`);
        if (!res.ok) return sendResponse({ ok: false });
        bridgeDownUntil = 0;
        const json = await res.json();
        flushPending();
        return sendResponse({ ok: Boolean(json.ok), app: json.app || "Boltfolio", version: json.version || "" });
      }

      if (msg.type === "lookup") {
        const word = (msg.word || "").trim();
        if (!word || isSensitiveText(word)) {
          return sendResponse({ ok: false, error: "sensitive" });
        }
        // Önce dahili sözlük: en hızlısı ve hiçbir yere istek göndermez
        const hit = find(await dictionary(), word.slice(0, 200));
        if (hit) {
          return sendResponse({
            ok: true,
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
        if (msg.offlineOnly === true) {
          return sendResponse({ ok: true, data: { found: false } });
        }
        // Türkçe kelimeyi yalnızca bilgisayardaki uygulama çevirebilir
        if (Date.now() >= bridgeDownUntil) {
          try {
            const res = await bridgePost("/lookup", { word }, TIMEOUT_MS);
            const json = res.ok ? await res.json() : null;
            if (json?.found) return sendResponse({ ok: true, data: json });
          } catch (_offlineErr) {
            bridgeDownUntil = Date.now() + 30_000;
          }
        }
        // İnternete yalnızca kullanıcı düğmeye basınca veya ayarı kendisi açtıysa çıkılır
        const prefs = await chrome.storage.local.get({ boltfolio_online_fallback: false });
        if (msg.online === true || prefs.boltfolio_online_fallback === true) {
          const online = await lookupOnlineFallback(word.slice(0, 120));
          return sendResponse({ ok: true, data: online.found ? online : { found: false, onlineAttempted: true } });
        }
        return sendResponse({ ok: true, data: { found: false } });
      }

      if (msg.type === "translateSentence") {
        const text = (msg.text || "").trim().slice(0, 450);
        if (!text || isSensitiveText(text)) {
          return sendResponse({ ok: false, error: "sensitive" });
        }
        const langpair = /[çğıöşüÇĞİÖŞÜ]/.test(text) ? "tr|en" : "en|tr";
        const translation = await fetchMyMemory(text, langpair);
        if (translation && translation.toLowerCase() !== text.toLowerCase()) {
          return sendResponse({ ok: true, translation });
        }
        return sendResponse({ ok: false, error: "unavailable" });
      }

      if (msg.type === "save") {
        const word = (msg.word || "").trim();
        const turkish = (msg.turkish || "").trim();
        const context = (msg.context || "").trim();
        if (!word || isSensitiveText(word) || isSensitiveText(turkish) || isSensitiveText(context)) {
          return sendResponse({ ok: false, error: "sensitive" });
        }
        try {
          const res = await bridgePost("/save", { word, turkish, context }, SAVE_TIMEOUT_MS);
          if (res.ok) {
            bridgeDownUntil = 0;
            const json = await res.json();
            flushPending();
            return sendResponse({ ok: true, mode: "desktop", alreadyExisted: Boolean(json.alreadyExisted) });
          }
          const errJson = await res.json().catch(() => ({}));
          if (res.status === 400 && errJson.error === "sensitive") {
            return sendResponse({ ok: false, error: "sensitive" });
          }
        } catch (_offlineErr) {
          bridgeDownUntil = Date.now() + 30_000;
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
