(() => {
  const FAB_ID = "boltfolio-ext-fab";
  const POPUP_ID = "boltfolio-ext-popup";
  const HOST = location.hostname;
  let enabled = true;
  let blockedHosts = [];
  let fabEl = null;
  let popupEl = null;
  let currentWord = "";
  let currentContext = "";
  let lastRect = null;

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
    btn.id = FAB_ID;
    btn.type = "button";
    btn.title = "Boltfolio ile çevir";
    const img = document.createElement("img");
    img.src = chrome.runtime.getURL("icons/48.png");
    img.alt = "Boltfolio";
    img.draggable = false;
    btn.appendChild(img);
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

    document.documentElement.appendChild(btn);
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

    if (payload.canSave) {
      const footer = createEl("div", "bf-footer");
      const saveBtn = createEl("button", "bf-save-btn", "Deftere Kaydet ⚡");
      saveBtn.type = "button";
      saveBtn.addEventListener("click", (e) => {
        if (!e.isTrusted) return;
        saveBtn.disabled = true;
        saveBtn.textContent = "Kaydediliyor…";
        chrome.runtime.sendMessage(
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
    box.id = POPUP_ID;
    const baseLeft = rect ? rect.left : window.innerWidth / 2 - 150;
    const baseTop = rect ? rect.bottom + 8 : 80;
    const pos = clampPosition(baseLeft, baseTop, 300, 180);
    box.style.left = `${pos.left}px`;
    box.style.top = `${pos.top}px`;

    box.addEventListener("mousedown", (e) => e.stopPropagation());
    box.addEventListener("click", (e) => e.stopPropagation());

    renderPopupContent(box, { word, loading: true });
    document.documentElement.appendChild(box);
    popupEl = box;

    chrome.runtime.sendMessage({ type: "lookup", word }, (res) => {
      if (!popupEl || popupEl !== box) return;
      if (res && res.ok && res.data && res.data.found) {
        const d = res.data;
        const meta = [d.phonetic, d.partOfSpeech, d.level, d.onlineFallback ? "Çevrimiçi" : ""].filter(Boolean).join(" · ");
        renderPopupContent(box, {
          word: d.word || word,
          meta,
          meaning: d.turkish || "",
          exampleEn: d.exampleEn || "",
          exampleTr: d.exampleTr || "",
          trLink: d.trLink || null,
          fromForm: d.fromForm || "",
          context,
          canSave: true
        });
      } else if (res && res.error === "sensitive") {
        renderPopupContent(box, {
          word,
          note: "Hassas bilgi algılandı. Güvenlik için gönderilmedi.",
          canSave: false
        });
      } else if (res && res.ok && res.data && !res.data.found) {
        const notFoundNote = res.data.onlineDisabled
          ? "Çevrimdışı sözlükte bulunamadı. Çevrimiçi aramayı eklenti penceresinden açabilirsin."
          : "Çevrimdışı sözlükte ve çevrimiçi kaynaklarda bulunamadı (internet bağlantını kontrol et). İstersen yine de kaydedebilirsin.";
        renderPopupContent(box, {
          word,
          note: notFoundNote,
          context,
          canSave: true
        });
      } else {
        renderPopupContent(box, {
          word,
          note: "Eklenti yenilendi. Sayfayı yeniden yükleyip tekrar dene.",
          canSave: false
        });
      }
      const adjusted = clampPosition(baseLeft, baseTop, box.offsetWidth || 300, box.offsetHeight || 160);
      box.style.left = `${adjusted.left}px`;
      box.style.top = `${adjusted.top}px`;
    });
  }

  function handleSelectionEvent(e) {
    if (!isActive()) return;
    if (e.target && (e.target.id === FAB_ID || e.target.closest(`#${POPUP_ID}`))) return;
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
    }, 10);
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
    if (e.target && (e.target.id === FAB_ID || e.target.closest(`#${POPUP_ID}`))) return;
    removePopup();
  }, true);
  window.addEventListener("scroll", removeFab, { passive: true });
})();
