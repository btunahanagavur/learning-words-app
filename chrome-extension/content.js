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
@media (prefers-reduced-motion: reduce) { * { transition: none !important; } }`;

  function mount() {
    if (hostEl?.isConnected) return root;
    if (!hostEl) {
      hostEl = document.createElement("div");
      hostEl.style.cssText = "all:initial!important;position:fixed!important;top:0!important;left:0!important;z-index:2147483647!important";
      root = hostEl.attachShadow({ mode: "closed" });
      const sheet = new CSSStyleSheet();
      sheet.replaceSync(CSS);
      root.adoptedStyleSheets = [sheet];
    }
    document.documentElement.appendChild(hostEl);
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
    if (text.length < 2 || text.length > 120) return "";
    const words = text.split(" ");
    if (words.length > 8) return "";
    if (!/\p{L}/u.test(text)) return "";
    if (/https?:\/\//i.test(text)) return "";
    return text;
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
    const closeBtn = createEl("button", "bf-icon-btn", "✕");
    closeBtn.type = "button";
    closeBtn.title = "Kapat";
    closeBtn.addEventListener("click", removePopup);
    actionsTop.append(speakBtn, closeBtn);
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

  function openLookupPopup(word, context, rect) {
    removePopup();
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

    renderPopupContent(box, { word, loading: true });
    mount().appendChild(box);
    popupEl = box;

    const place = () => {
      const adjusted = clampPosition(baseLeft, baseTop, box.offsetWidth || 300, box.offsetHeight || 160);
      box.style.left = `${adjusted.left}px`;
      box.style.top = `${adjusted.top}px`;
    };

    const search = (online) => ask({ type: "lookup", word, online }, (res) => {
      if (!popupEl || popupEl !== box) return;
      if (res?.ok && res.data?.found) {
        const d = res.data;
        renderPopupContent(box, {
          word: d.word || word,
          meta: [d.phonetic, d.partOfSpeech, d.level, d.onlineFallback ? "Çevrimiçi" : ""].filter(Boolean).join(" · "),
          meaning: d.turkish || "",
          exampleEn: d.exampleEn || "",
          exampleTr: d.exampleTr || "",
          trLink: d.trLink || null,
          fromForm: d.fromForm || "",
          context,
          canSave: true
        });
      } else if (res?.error === "sensitive") {
        renderPopupContent(box, { word, note: "Hassas bilgi algılandı. Hiçbir yere gönderilmedi.", canSave: false });
      } else if (res?.ok) {
        const tried = Boolean(res.data?.onlineAttempted);
        renderPopupContent(box, {
          word,
          note: tried
            ? "Çevrimiçi kaynaklarda da bulunamadı. İnternet bağlantını kontrol et veya kelimeyi yine de kaydet."
            : "Dahili sözlükte yok. İstersen internette ara; seçtiğin metin çeviri sitelerine gönderilir.",
          onOnline: tried ? null : () => {
            renderPopupContent(box, { word, loading: true });
            search(true);
          },
          context,
          canSave: tried
        });
      } else {
        renderPopupContent(box, { word, note: "Eklenti yenilendi. Sayfayı yeniden yükleyip tekrar dene.", canSave: false });
      }
      place();
    });
    search(false);
  }

  function handleSelectionEvent(e) {
    if (!isActive()) return;
    if (isOwnEvent(e)) return;
    setTimeout(() => {
      const sel = window.getSelection();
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
      const range = sel.rangeCount > 0 ? sel.getRangeAt(0) : null;
      const rect = range ? range.getBoundingClientRect() : null;
      if (!rect || (rect.width === 0 && rect.height === 0)) return;
      showFab(rect, word, extractContext(sel));
    }, 0);
  }

  document.addEventListener("mouseup", (e) => {
    if (!e.isTrusted || e.button !== 0) return;
    handleSelectionEvent(e);
  }, true);
  document.addEventListener("dblclick", (e) => {
    if (!e.isTrusted) return;
    handleSelectionEvent(e);
  }, true);
  document.addEventListener("keyup", (e) => {
    if (e.key === "Escape") {
      removeAll();
      return;
    }
    if (e.shiftKey) handleSelectionEvent(e);
  }, true);
  document.addEventListener("mousedown", (e) => {
    if (isOwnEvent(e)) return;
    removePopup();
  }, true);
  window.addEventListener("scroll", removeFab, { passive: true });
})();
