(() => {
  const HOST = location.hostname;
  let enabled = true;
  let blockedHosts = [];
  // Kapalı gölge kökü: site ne kartın içini okuyabilir ne de görünümünü bozabilir
  let hostEl = null;
  let root = null;
  let fabEl = null;
  let popupEl = null;
  let currentWord = "";
  let currentContext = "";
  let lastRect = null;
  let pointerDown = false;
  let lastPointer = null;
  let fabScrollX = 0;
  let fabScrollY = 0;
  let selTimer = null;

  const CSS = `
:host { all: initial; }
* { box-sizing: border-box; }
button { font-family: inherit; }
:focus-visible { outline: 2px solid #ffc531; outline-offset: 2px; }
.fab {
  position: fixed;
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #141414;
  color: #ffc531;
  border: 1px solid #ffc531;
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
  cursor: pointer;
  user-select: none;
  pointer-events: auto;
  padding: 0;
  transition: transform 0.12s ease, background 0.12s ease;
}

.fab svg {
  width: 22px;
  height: 22px;
  display: block;
  border-radius: 4px;
  pointer-events: none;
}

.fab:hover {
  transform: scale(1.1);
  background: #1f1f1f;
}

.card {
  position: fixed;
  width: 300px;
  max-width: calc(100vw - 24px);
  background: #141414;
  color: #f4f4f5;
  border: 1px solid #2e2e32;
  border-radius: 14px;
  box-shadow: 0 14px 36px rgba(0, 0, 0, 0.55);
  padding: 14px 16px;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  font-size: 13px;
  line-height: 1.45;
  box-sizing: border-box;
  pointer-events: auto;
}

.bf-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.bf-word {
  font-size: 18px;
  font-weight: 700;
  color: #ffffff;
  margin: 0;
  word-break: break-word;
}

.bf-meta {
  font-size: 11.5px;
  color: #a1a1aa;
  margin-top: 2px;
}

.bf-actions-top {
  display: flex;
  gap: 4px;
}

.bf-icon-btn {
  background: transparent;
  color: #a1a1aa;
  border: none;
  border-radius: 6px;
  padding: 4px 6px;
  cursor: pointer;
  font-size: 14px;
}

.bf-icon-btn:hover {
  background: #27272a;
  color: #ffc531;
}

.bf-meaning {
  margin-top: 10px;
  font-size: 15px;
  font-weight: 600;
  color: #ffc531;
}

.bf-from,
.bf-same {
  margin-top: 6px;
  font-size: 11.5px;
  color: #a1a1aa;
}

.bf-trap {
  margin-top: 8px;
  padding: 7px 10px;
  border-radius: 8px;
  background: #3a2410;
  color: #ffd08a;
  font-size: 12px;
  font-weight: 500;
}

.bf-example {
  margin-top: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #1e1e22;
  font-size: 12px;
  color: #e4e4e7;
}

.bf-example-tr {
  color: #a1a1aa;
  margin-top: 4px;
  font-style: italic;
}

.bf-note {
  margin-top: 8px;
  font-size: 11.5px;
  color: #a1a1aa;
}

.bf-footer {
  margin-top: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.bf-save-btn {
  flex: 1;
  background: #ffc531;
  color: #141414;
  border: none;
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
}

.bf-save-btn:hover {
  background: #ffd15c;
}

.bf-save-btn.bf-saved {
  background: #1f3b28;
  color: #86efac;
  cursor: default;
}

.bf-brand {
  font-size: 11px;
  color: #71717a;
}

.bf-online-btn { margin-top: 10px; background: #27272a; color: #f4f4f5; border: 1px solid #3f3f46; border-radius: 8px; padding: 7px 12px; font-size: 12.5px; font-weight: 600; cursor: pointer; }
.bf-online-btn:hover { border-color: #ffc531; }
.card.bf-multi { width: 340px; max-height: min(440px, calc(100vh - 24px)); overflow-y: auto; }
.bf-multi-bar { display: flex; align-items: center; justify-content: space-between; gap: 6px; margin-bottom: 8px; }
.bf-multi-actions { display: flex; align-items: center; gap: 4px; }
.bf-toggle-words { background: transparent; border: none; color: #d4d4d8; font-size: 12px; font-weight: 600; padding: 4px 2px; cursor: pointer; text-align: left; }
.bf-toggle-words:hover { color: #ffc531; }
.bf-sentence-btn { background: transparent; border: none; color: #ffc531; font-size: 12px; font-weight: 600; padding: 4px 6px; border-radius: 6px; cursor: pointer; white-space: nowrap; }
.bf-sentence-btn:hover { background: #27272a; }
.bf-chips { display: flex; flex-wrap: wrap; gap: 6px; max-height: 185px; overflow-y: auto; padding-bottom: 2px; }
.bf-chips-strip { display: flex; flex-wrap: nowrap; gap: 6px; overflow-x: auto; padding-bottom: 4px; scrollbar-width: thin; scrollbar-color: #3f3f46 transparent; }
.bf-chips-strip::-webkit-scrollbar { height: 4px; }
.bf-chips-strip::-webkit-scrollbar-thumb { background: #3f3f46; border-radius: 99px; }
.bf-chip { flex: 0 0 auto; background: #1e1e22; color: #f4f4f5; border: 1px solid #333338; border-radius: 999px; padding: 5px 10px; font-size: 12px; font-weight: 500; cursor: pointer; white-space: nowrap; }
.bf-chip:hover { border-color: #ffc531; }
.bf-chip.bf-chip-active { background: #ffc531; color: #141414; border-color: #ffc531; font-weight: 700; }
.bf-divider { height: 1px; background: #2e2e32; margin: 10px 0; }
.bf-sentence-box { font-size: 13.5px; line-height: 1.5; color: #f4f4f5; }
.bf-sentence-label { font-size: 11px; color: #a1a1aa; margin-bottom: 4px; }
@media (prefers-reduced-motion: reduce) { * { transition: none !important; } }`;

  function mount() {
    const target = document.fullscreenElement || document.documentElement;
    if (!hostEl) {
      hostEl = document.createElement("div");
      hostEl.style.cssText = "all:initial!important;position:fixed!important;top:0!important;left:0!important;width:0!important;height:0!important;pointer-events:none!important;z-index:2147483647!important";
      root = hostEl.attachShadow({ mode: "closed" });
      try {
        const sheet = new CSSStyleSheet();
        sheet.replaceSync(CSS);
        root.adoptedStyleSheets = [sheet];
      } catch (_e) {
        const styleEl = document.createElement("style");
        styleEl.textContent = CSS;
        root.appendChild(styleEl);
      }
    }
    if (!hostEl.isConnected || hostEl.parentNode !== target) {
      target.appendChild(hostEl);
    }
    return root;
  }

  const isOwnEvent = (e) => Boolean(hostEl) && e.composedPath().includes(hostEl);

  function ask(message, done) {
    try {
      chrome.runtime.sendMessage(message, (res) => {
        void chrome.runtime.lastError;
        done(res);
      });
    } catch (_e) {
      done(null); // Eklenti yenilendi, sayfa eski kopyayı çalıştırıyor
    }
  }

  function isActive() {
    return enabled && !blockedHosts.includes(HOST);
  }

  chrome.storage.local.get({ boltfolio_enabled: true, blocked_hosts: [] }, (data) => {
    enabled = data.boltfolio_enabled !== false;
    blockedHosts = Array.isArray(data.blocked_hosts) ? data.blocked_hosts : [];
  });
  chrome.storage.onChanged.addListener((changes, area) => {
    if (area !== "local") return;
    if (changes.boltfolio_enabled) {
      enabled = changes.boltfolio_enabled.newValue !== false;
    }
    if (changes.blocked_hosts) {
      blockedHosts = Array.isArray(changes.blocked_hosts.newValue) ? changes.blocked_hosts.newValue : [];
    }
    if (!isActive()) removeAll();
  });

  function isEditableTarget(node) {
    if (!node) return false;
    const el = node.nodeType === Node.ELEMENT_NODE ? node : node.parentElement;
    if (!el) return false;
    const tag = el.tagName ? el.tagName.toLowerCase() : "";
    if (tag === "input" || tag === "textarea" || tag === "select") return true;
    return Boolean(el.isContentEditable || el.closest("[contenteditable='true'], input, textarea, [type='password']"));
  }

  function cleanSelectionText(raw) {
    if (!raw) return "";
    const text = raw
      .normalize("NFKC")
      .replace(/\[\d+\]/g, "")
      .replace(/[’‘]/g, "'")
      .replace(/\s+/g, " ")
      .replace(/^[^\p{L}\p{N}]+|[^\p{L}\p{N}]+$/gu, "")
      .trim();
    if (text.length < 2 || text.length > 600) return "";
    if (!/\p{L}/u.test(text)) return "";
    if (/^(?:https?:\/\/|www\.)\S+$/i.test(text)) return "";
    return text;
  }

  function extractPickableWords(raw, maxCount = 28) {
    if (!raw) return [];
    const cleaned = String(raw)
      .replace(/(?:https?:\/\/|www\.)\S+/gi, " ")
      .replace(/[\w.+-]+@[\w.-]+\.[a-z]{2,}/gi, " ");
    const seen = new Set();
    const out = [];
    const matches = cleaned.match(/[\p{L}]+(?:'[A-Za-z]+)?/gu) || [];
    for (const rawTok of matches) {
      const tok = rawTok.replace(/^'+|'+$/g, "");
      if (tok.length < 2) continue;
      const key = tok.toLocaleLowerCase("tr-TR");
      if (seen.has(key)) continue;
      seen.add(key);
      out.push(tok);
      if (out.length >= maxCount) break;
    }
    return out;
  }

  function sentenceForToken(raw, token, maxLen = 180) {
    if (!raw || !token) return "";
    const cleaned = String(raw)
      .replace(/(?:https?:\/\/|www\.)\S+/gi, "[…]")
      .replace(/[\w.+-]+@[\w.-]+\.[a-z]{2,}/gi, "[…]")
      .replace(/\+?\d[\d\s-]{4,}\d/g, "[…]");
    const sentences = cleaned.split(/(?<=[.!?…])\s+|\r?\n+/).map((s) => s.replace(/\s+/g, " ").trim()).filter(Boolean);
    const esc = token.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
    const re = new RegExp(`(^|[^\\p{L}])${esc}($|[^\\p{L}])`, "iu");
    const matched = sentences.find((s) => re.test(s)) || "";
    if (!matched) return "";
    if (matched.length <= maxLen) return matched;
    const idx = matched.toLowerCase().indexOf(token.toLowerCase());
    const start = Math.max(0, Math.min(matched.length - maxLen, idx - Math.floor(maxLen / 2)));
    const end = Math.min(matched.length, start + maxLen);
    return `${start > 0 ? "…" : ""}${matched.slice(start, end).trim()}${end < matched.length ? "…" : ""}`;
  }

  function removeFab() {
    if (fabEl && fabEl.parentNode) fabEl.parentNode.removeChild(fabEl);
    fabEl = null;
  }

  function removePopup() {
    if (popupEl && popupEl.parentNode) popupEl.parentNode.removeChild(popupEl);
    popupEl = null;
  }

  function removeAll() {
    removeFab();
    removePopup();
  }

  function extractContext(selection) {
    try {
      const node = selection.anchorNode;
      if (!node || !node.textContent) return "";
      const full = node.textContent.trim().replace(/\s+/g, " ");
      return full.length <= 220 ? full : "";
    } catch (_e) {
      return "";
    }
  }

  function clampPosition(left, top, width, height) {
    const pad = 10;
    const maxL = Math.max(pad, window.innerWidth - width - pad);
    const maxT = Math.max(pad, window.innerHeight - height - pad);
    return {
      left: Math.min(Math.max(pad, left), maxL),
      top: Math.min(Math.max(pad, top), maxT)
    };
  }

  function showFab(rect, word, context) {
    removeFab();
    currentWord = word;
    currentContext = context;
    lastRect = rect;
    fabScrollX = window.scrollX;
    fabScrollY = window.scrollY;

    const btn = document.createElement("button");
    btn.className = "fab";
    btn.type = "button";
    btn.title = "Boltfolio ile çevir";
    btn.setAttribute("aria-label", btn.title);
    const NS = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(NS, "svg");
    svg.setAttribute("viewBox", "44 29 39 39");
    const path = document.createElementNS(NS, "path"); // Uygulama ikonundaki V şimşeği
    path.setAttribute("d", "M46.4 47.8 52.4 43.6 58.1 50.8 71.6 31.6 80.6 31.6 73.1 43 78.5 43 57.8 65.2z");
    path.setAttribute("fill", "#ffc531");
    svg.appendChild(path);
    btn.appendChild(svg);
    const preferredTop = rect.top < 46 ? rect.bottom + 6 : rect.top - 38;
    const pos = clampPosition(rect.right - 22, preferredTop, 30, 30);
    btn.style.left = `${pos.left}px`;
    btn.style.top = `${pos.top}px`;

    btn.addEventListener("mousedown", (e) => {
      e.preventDefault();
      e.stopPropagation();
    });
    btn.addEventListener("click", (e) => {
      if (!e.isTrusted) return;
      e.preventDefault();
      e.stopPropagation();
      removeFab();
      openLookupPopup(currentWord, currentContext, lastRect);
    });

    mount().appendChild(btn);
    fabEl = btn;
  }

  function speakEnglish(text) {
    try {
      window.speechSynthesis.cancel();
      const u = new SpeechSynthesisUtterance(text);
      u.lang = "en-US";
      u.rate = 0.92;
      window.speechSynthesis.speak(u);
    } catch (_e) {
      // Seslendirme desteklenmiyorsa sessiz gec.
    }
  }

  function createEl(tag, className, text) {
    const el = document.createElement(tag);
    if (className) el.className = className;
    if (text !== undefined) el.textContent = text;
    return el;
  }

  function renderPopupContent(container, payload) {
    container.textContent = "";

    const header = createEl("div", "bf-header");
    const titleWrap = createEl("div");
    titleWrap.appendChild(createEl("div", "bf-word", payload.word));
    if (payload.meta) {
      titleWrap.appendChild(createEl("div", "bf-meta", payload.meta));
    }
    const actionsTop = createEl("div", "bf-actions-top");
    const speakBtn = createEl("button", "bf-icon-btn", "🔊");
    speakBtn.type = "button";
    speakBtn.title = "Seslendir";
    speakBtn.addEventListener("click", () => speakEnglish(payload.word));
    actionsTop.appendChild(speakBtn);
    if (!payload.hideClose) {
      const closeBtn = createEl("button", "bf-icon-btn", "✕");
      closeBtn.type = "button";
      closeBtn.title = "Kapat";
      closeBtn.addEventListener("click", removePopup);
      actionsTop.appendChild(closeBtn);
    }
    header.append(titleWrap, actionsTop);
    container.appendChild(header);

    if (payload.loading) {
      container.appendChild(createEl("div", "bf-note", "Çevriliyor…"));
      return;
    }

    if (payload.fromForm) {
      container.appendChild(createEl("div", "bf-from", `"${payload.fromForm}" biçiminin kökü`));
    }
    if (payload.meaning) {
      container.appendChild(createEl("div", "bf-meaning", payload.meaning));
    }
    if (Array.isArray(payload.trLink) && payload.trLink.length >= 2) {
      if (payload.trLink[0] === "trap") {
        container.appendChild(
          createEl("div", "bf-trap", `Dikkat: "${payload.trLink[1]}" değil — ${payload.trLink[2] || payload.meaning || ""}`)
        );
      } else if (payload.trLink[0] === "same") {
        container.appendChild(
          createEl("div", "bf-same", `Türkçedeki "${payload.trLink[1]}" ile aynı`)
        );
      }
    }
    if (payload.exampleEn) {
      const ex = createEl("div", "bf-example");
      ex.appendChild(createEl("div", "", payload.exampleEn));
      if (payload.exampleTr) {
        ex.appendChild(createEl("div", "bf-example-tr", payload.exampleTr));
      }
      container.appendChild(ex);
    }
    if (payload.note) {
      container.appendChild(createEl("div", "bf-note", payload.note));
    }

    if (payload.onPickWords) {
      const pickBtn = createEl("button", "bf-online-btn", "Kelimeleri seç");
      pickBtn.type = "button";
      pickBtn.addEventListener("click", (e) => {
        if (e.isTrusted) payload.onPickWords();
      });
      container.appendChild(pickBtn);
    }

    if (payload.onOnline) {
      const onlineBtn = createEl("button", "bf-online-btn", "İnternette ara");
      onlineBtn.type = "button";
      onlineBtn.addEventListener("click", (e) => {
        if (e.isTrusted) payload.onOnline();
      });
      container.appendChild(onlineBtn);
    }

    if (payload.canSave) {
      const footer = createEl("div", "bf-footer");
      const saveBtn = createEl("button", "bf-save-btn", "Deftere Kaydet ⚡");
      saveBtn.type = "button";
      saveBtn.addEventListener("click", (e) => {
        if (!e.isTrusted) return;
        saveBtn.disabled = true;
        saveBtn.textContent = "Kaydediliyor…";
        ask(
          {
            type: "save",
            word: payload.word,
            turkish: payload.meaning || "",
            exampleEn: payload.exampleEn || "",
            exampleTr: payload.exampleTr || "",
            context: payload.context || ""
          },
          (res) => {
            if (res && res.ok) {
              saveBtn.classList.add("bf-saved");
              if (res.mode === "desktop") {
                saveBtn.textContent = res.alreadyExisted ? "Defterde ✓" : "Kaydedildi ✓";
              } else {
                saveBtn.textContent = "Eklentiye kaydedildi ✓";
              }
            } else {
              saveBtn.disabled = false;
              saveBtn.textContent = res && res.error === "sensitive" ? "Hassas metin engellendi" : "Kaydedilemedi";
            }
          }
        );
      });
      footer.append(saveBtn, createEl("span", "bf-brand", "Boltfolio"));
      container.appendChild(footer);
    }
  }

  function runWordSearch(container, word, context, options, onRendered) {
    let requestSeq = (container._bfReqSeq || 0) + 1;
    container._bfReqSeq = requestSeq;
    const hideClose = Boolean(options?.hideClose);
    const onPickWords = options?.onPickWords || null;
    const search = (online) => {
      renderPopupContent(container, { word, loading: true, hideClose });
      ask({ type: "lookup", word, online }, (res) => {
        if (!popupEl || container._bfReqSeq !== requestSeq) return;
        if (res?.ok && res.data?.found) {
          const d = res.data;
          renderPopupContent(container, {
            word: d.word || word,
            meta: [d.phonetic, d.partOfSpeech, d.level, d.onlineFallback ? "Çevrimiçi" : ""].filter(Boolean).join(" · "),
            meaning: d.turkish || "",
            exampleEn: d.exampleEn || "",
            exampleTr: d.exampleTr || "",
            trLink: d.trLink || null,
            fromForm: d.fromForm || "",
            context,
            canSave: true,
            hideClose,
            onPickWords
          });
        } else if (res?.error === "sensitive") {
          renderPopupContent(container, { word, note: "Hassas bilgi algılandı. Hiçbir yere gönderilmedi.", canSave: false, hideClose });
        } else if (res?.ok) {
          const tried = Boolean(res.data?.onlineAttempted);
          renderPopupContent(container, {
            word,
            note: tried
              ? "Çevrimiçi kaynaklarda da bulunamadı. İnternet bağlantını kontrol et veya kelimeyi yine de kaydet."
              : "Dahili sözlükte yok. İstersen internette ara; seçtiğin metin çeviri sitelerine gönderilir.",
            onOnline: tried ? null : () => search(true),
            context,
            canSave: tried,
            hideClose
          });
        } else {
          renderPopupContent(container, { word, note: "Eklenti yenilendi. Sayfayı yeniden yükleyip tekrar dene.", canSave: false, hideClose });
        }
        if (onRendered) onRendered();
      });
    };
    search(false);
  }

  function openMultiWordPopup(rawText, tokens, rect) {
    removePopup();
    const box = document.createElement("div");
    box.className = "card bf-multi";
    box.setAttribute("role", "dialog");
    box.setAttribute("aria-label", "Boltfolio");
    const baseLeft = rect ? rect.left : window.innerWidth / 2 - 170;
    const baseTop = rect ? rect.bottom + 8 : 80;
    const pos = clampPosition(baseLeft, baseTop, 340, 240);
    box.style.left = `${pos.left}px`;
    box.style.top = `${pos.top}px`;

    box.addEventListener("mousedown", (e) => e.stopPropagation());
    box.addEventListener("click", (e) => e.stopPropagation());

    const bar = createEl("div", "bf-multi-bar");
    const toggleBtn = createEl("button", "bf-toggle-words", "");
    toggleBtn.type = "button";
    const actions = createEl("div", "bf-multi-actions");
    const sentenceBtn = createEl("button", "bf-sentence-btn", "Cümleyi çevir");
    sentenceBtn.type = "button";
    const closeBtn = createEl("button", "bf-icon-btn", "✕");
    closeBtn.type = "button";
    closeBtn.title = "Kapat";
    closeBtn.addEventListener("click", removePopup);
    actions.append(sentenceBtn, closeBtn);
    bar.append(toggleBtn, actions);

    const chipsWrap = createEl("div", "bf-chips");
    const divider = createEl("div", "bf-divider");
    divider.style.display = "none";
    const resultArea = createEl("div");
    box.append(bar, chipsWrap, divider, resultArea);

    mount().appendChild(box);
    popupEl = box;

    let wordsExpanded = true;
    let activeWord = "";
    let sentenceMode = false;
    let sentenceSeq = 0;

    const place = () => {
      const adjusted = clampPosition(baseLeft, baseTop, box.offsetWidth || 340, box.offsetHeight || 220);
      box.style.left = `${adjusted.left}px`;
      box.style.top = `${adjusted.top}px`;
    };

    const syncBarAndChips = () => {
      const hasResult = Boolean(activeWord || sentenceMode);
      toggleBtn.textContent = hasResult
        ? (wordsExpanded ? `Kelimeleri gizle (${tokens.length}) ▴` : `Kelimeler (${tokens.length}) ▾`)
        : `Bir kelime seç (${tokens.length})`;
      chipsWrap.className = wordsExpanded ? "bf-chips" : "bf-chips-strip";
      divider.style.display = hasResult ? "block" : "none";
      chipsWrap.textContent = "";
      let activeEl = null;
      for (const tok of tokens) {
        const isAct = !sentenceMode && activeWord.toLowerCase() === tok.toLowerCase();
        const chip = createEl("button", isAct ? "bf-chip bf-chip-active" : "bf-chip", tok);
        chip.type = "button";
        chip.addEventListener("click", (e) => {
          if (!e.isTrusted) return;
          activeWord = tok;
          sentenceMode = false;
          wordsExpanded = false;
          sentenceSeq += 1;
          box.scrollTop = 0;
          syncBarAndChips();
          runWordSearch(resultArea, tok, sentenceForToken(rawText, tok), { hideClose: true }, place);
          place();
        });
        if (isAct) activeEl = chip;
        chipsWrap.appendChild(chip);
      }
      if (!wordsExpanded && activeEl) {
        activeEl.scrollIntoView({ block: "nearest", inline: "center" });
      }
    };

    toggleBtn.addEventListener("click", (e) => {
      if (!e.isTrusted) return;
      if (!activeWord && !sentenceMode) return;
      wordsExpanded = !wordsExpanded;
      syncBarAndChips();
      place();
    });

    sentenceBtn.addEventListener("click", (e) => {
      if (!e.isTrusted) return;
      wordsExpanded = false;
      activeWord = "";
      sentenceMode = true;
      resultArea._bfReqSeq = (resultArea._bfReqSeq || 0) + 1;
      const mySeq = ++sentenceSeq;
      box.scrollTop = 0;
      syncBarAndChips();
      resultArea.textContent = "";
      resultArea.appendChild(createEl("div", "bf-note", "Cümle çevriliyor…"));
      place();
      ask({ type: "translateSentence", text: rawText }, (res) => {
        if (!popupEl || popupEl !== box || mySeq !== sentenceSeq || !sentenceMode) return;
        resultArea.textContent = "";
        if (res?.ok && res.translation) {
          resultArea.appendChild(createEl("div", "bf-sentence-label", "Çevrimiçi cümle çevirisi (MyMemory)"));
          resultArea.appendChild(createEl("div", "bf-sentence-box", res.translation));
        } else if (res?.error === "sensitive") {
          resultArea.appendChild(createEl("div", "bf-note", "Hassas bilgi algılandı. Hiçbir yere gönderilmedi."));
        } else {
          resultArea.appendChild(createEl("div", "bf-note", "Cümle çevrilemedi. İnternet bağlantını kontrol edip tekrar dene."));
        }
        place();
      });
    });

    syncBarAndChips();
    place();
  }

  function openLookupPopup(word, context, rect) {
    removePopup();
    const tokens = extractPickableWords(word);
    if (tokens.length >= 3) {
      if (tokens.length <= 4 && word.length <= 50) {
        ask({ type: "lookup", word, online: false, offlineOnly: true }, (res) => {
          if (res?.ok && res.data?.found) {
            const box = document.createElement("div");
            box.className = "card";
            box.setAttribute("role", "dialog");
            box.setAttribute("aria-label", "Boltfolio");
            const baseLeft = rect ? rect.left : window.innerWidth / 2 - 150;
            const baseTop = rect ? rect.bottom + 8 : 80;
            const pos = clampPosition(baseLeft, baseTop, 300, 180);
            box.style.left = `${pos.left}px`;
            box.style.top = `${pos.top}px`;
            box.addEventListener("mousedown", (e) => e.stopPropagation());
            box.addEventListener("click", (e) => e.stopPropagation());
            const d = res.data;
            renderPopupContent(box, {
              word: d.word || word,
              meta: [d.phonetic, d.partOfSpeech, d.level].filter(Boolean).join(" · "),
              meaning: d.turkish || "",
              exampleEn: d.exampleEn || "",
              exampleTr: d.exampleTr || "",
              trLink: d.trLink || null,
              fromForm: d.fromForm || "",
              context,
              canSave: true,
              onPickWords: () => openMultiWordPopup(word, tokens, rect)
            });
            mount().appendChild(box);
            popupEl = box;
            const adjusted = clampPosition(baseLeft, baseTop, box.offsetWidth || 300, box.offsetHeight || 160);
            box.style.left = `${adjusted.left}px`;
            box.style.top = `${adjusted.top}px`;
          } else {
            openMultiWordPopup(word, tokens, rect);
          }
        });
      } else {
        openMultiWordPopup(word, tokens, rect);
      }
      return;
    }

    const box = document.createElement("div");
    box.className = "card";
    box.setAttribute("role", "dialog");
    box.setAttribute("aria-label", "Boltfolio");
    const baseLeft = rect ? rect.left : window.innerWidth / 2 - 150;
    const baseTop = rect ? rect.bottom + 8 : 80;
    const pos = clampPosition(baseLeft, baseTop, 300, 180);
    box.style.left = `${pos.left}px`;
    box.style.top = `${pos.top}px`;

    box.addEventListener("mousedown", (e) => e.stopPropagation());
    box.addEventListener("click", (e) => e.stopPropagation());

    mount().appendChild(box);
    popupEl = box;

    const place = () => {
      const adjusted = clampPosition(baseLeft, baseTop, box.offsetWidth || 300, box.offsetHeight || 160);
      box.style.left = `${adjusted.left}px`;
      box.style.top = `${adjusted.top}px`;
    };
    runWordSearch(box, word, context, {}, place);
  }

  function getActiveSelection(event) {
    try {
      const winSel = window.getSelection();
      if (winSel && !winSel.isCollapsed) return winSel;
    } catch (_e) {
      // ignore
    }
    const candidates = [];
    if (event && typeof event.composedPath === "function") {
      for (const node of event.composedPath()) {
        if (node && node.shadowRoot && typeof node.shadowRoot.getSelection === "function") {
          candidates.push(node.shadowRoot);
        } else if (node && typeof node.getSelection === "function" && node !== window && node !== document) {
          candidates.push(node);
        }
      }
    }
    let active = document.activeElement;
    while (active && active.shadowRoot) {
      if (typeof active.shadowRoot.getSelection === "function") {
        candidates.push(active.shadowRoot);
      }
      active = active.shadowRoot.activeElement;
    }
    for (const sr of candidates) {
      try {
        const s = sr.getSelection();
        if (s && !s.isCollapsed) return s;
      } catch (_e) {
        // ignore
      }
    }
    return null;
  }

  function isUsableRect(r) {
    return Boolean(r && Number.isFinite(r.left) && Number.isFinite(r.top) && (r.width > 0 || r.height > 0));
  }

  function getSelectionRect(sel, fallbackPt) {
    const range = sel && sel.rangeCount > 0 ? sel.getRangeAt(0) : null;
    if (range) {
      try {
        const rects = Array.from(range.getClientRects ? range.getClientRects() : []).filter(isUsableRect);
        if (rects.length > 0) {
          let left = rects[0].left;
          let top = rects[0].top;
          let right = rects[0].right;
          let bottom = rects[0].bottom;
          for (let i = 1; i < rects.length; i++) {
            left = Math.min(left, rects[i].left);
            top = Math.min(top, rects[i].top);
            right = Math.max(right, rects[i].right);
            bottom = Math.max(bottom, rects[i].bottom);
          }
          return { left, top, right, bottom, width: right - left, height: bottom - top };
        }
      } catch (_e) {
        // ignore
      }
      try {
        const br = range.getBoundingClientRect();
        if (isUsableRect(br)) return br;
      } catch (_e) {
        // ignore
      }
    }
    if (fallbackPt && Number.isFinite(fallbackPt.x) && Number.isFinite(fallbackPt.y)) {
      const x = fallbackPt.x;
      const y = fallbackPt.y;
      return { left: x - 16, right: x + 16, top: y - 18, bottom: y + 4, width: 32, height: 22 };
    }
    return null;
  }

  function evaluateSelection(event, fromSelectionChange) {
    if (!isActive()) return;
    if (fromSelectionChange && (pointerDown || popupEl)) return;
    if (event && isOwnEvent(event)) return;
    const sel = getActiveSelection(event);
    if (!sel || sel.isCollapsed) {
      removeFab();
      return;
    }
    if (isEditableTarget(sel.anchorNode)) {
      removeFab();
      return;
    }
    const word = cleanSelectionText(sel.toString());
    if (!word) {
      removeFab();
      return;
    }
    if (fromSelectionChange && fabEl?.isConnected && word === currentWord) {
      return;
    }
    const fallbackPt = (event && Number.isFinite(event.clientX) && Number.isFinite(event.clientY) && (event.clientX !== 0 || event.clientY !== 0))
      ? { x: event.clientX, y: event.clientY }
      : lastPointer;
    const rect = getSelectionRect(sel, fallbackPt);
    if (!rect) return;
    showFab(rect, word, extractContext(sel));
  }

  window.addEventListener("mousedown", (e) => {
    if (e.button === 0) pointerDown = true;
    if (!isOwnEvent(e)) removePopup();
  }, true);
  window.addEventListener("mouseup", (e) => {
    if (e.button === 0) pointerDown = false;
    if (Number.isFinite(e.clientX) && Number.isFinite(e.clientY)) {
      lastPointer = { x: e.clientX, y: e.clientY };
    }
    if (!e.isTrusted || e.button !== 0 || isOwnEvent(e)) return;
    setTimeout(() => evaluateSelection(e, false), 10);
  }, true);
  window.addEventListener("pointerup", (e) => {
    pointerDown = false;
    if (Number.isFinite(e.clientX) && Number.isFinite(e.clientY)) {
      lastPointer = { x: e.clientX, y: e.clientY };
    }
    if (!e.isTrusted || e.pointerType === "mouse" || isOwnEvent(e)) return;
    setTimeout(() => evaluateSelection(e, false), 10);
  }, true);
  window.addEventListener("blur", () => {
    pointerDown = false;
  });
  window.addEventListener("dblclick", (e) => {
    if (!e.isTrusted || isOwnEvent(e)) return;
    lastPointer = { x: e.clientX, y: e.clientY };
    setTimeout(() => evaluateSelection(e, false), 10);
  }, true);
  document.addEventListener("selectionchange", () => {
    clearTimeout(selTimer);
    if (!isActive() || popupEl) return;
    const sel = getActiveSelection(null);
    if (!sel || sel.isCollapsed) {
      removeFab();
      return;
    }
    if (pointerDown) return;
    selTimer = setTimeout(() => evaluateSelection(null, true), 120);
  });
  document.addEventListener("keyup", (e) => {
    if (e.key === "Escape") {
      removeAll();
      return;
    }
    if (e.shiftKey) setTimeout(() => evaluateSelection(e, false), 10);
  }, true);
  window.addEventListener("scroll", () => {
    if (!fabEl) return;
    if (Math.abs(window.scrollY - fabScrollY) > 6 || Math.abs(window.scrollX - fabScrollX) > 6) {
      removeFab();
    }
  }, { passive: true });
})();
