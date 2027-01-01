const statusBadge = document.getElementById("status-badge");
const toggleEnabled = document.getElementById("toggle-enabled");
const siteRow = document.getElementById("site-row");
const siteNameEl = document.getElementById("site-name");
const toggleSite = document.getElementById("toggle-site");
const toggleOnlineFallback = document.getElementById("toggle-online-fallback");
const pendingCount = document.getElementById("pending-count");
const exportBtn = document.getElementById("export-btn");
const copyBtn = document.getElementById("copy-btn");
const clearBtn = document.getElementById("clear-btn");

let currentHost = "";
let clearArmed = false;
let clearTimer = null;

function flashButton(btn, text) {
  const prev = btn.textContent;
  btn.textContent = text;
  setTimeout(() => {
    btn.textContent = prev;
  }, 1500);
}

function resetClearArm() {
  clearArmed = false;
  if (clearTimer) {
    clearTimeout(clearTimer);
    clearTimer = null;
  }
  clearBtn.textContent = "Yerel listeyi temizle";
}

function refreshHealth() {
  chrome.runtime.sendMessage({ type: "health" }, (res) => {
    if (res && res.ok) {
      statusBadge.textContent = "PC Bağlı ✓";
      statusBadge.classList.add("online");
    } else {
      statusBadge.textContent = "Dahili sözlük ✓";
      statusBadge.classList.add("online");
    }
  });
}

function refreshState() {
  chrome.storage.local.get({ boltfolio_enabled: true, boltfolio_online_fallback: false, blocked_hosts: [], pendingWords: [] }, (data) => {
    toggleEnabled.checked = data.boltfolio_enabled !== false;
    toggleOnlineFallback.checked = data.boltfolio_online_fallback === true;
    const blocked = Array.isArray(data.blocked_hosts) ? data.blocked_hosts : [];
    if (currentHost) {
      siteRow.hidden = false;
      siteNameEl.textContent = currentHost;
      toggleSite.checked = !blocked.includes(currentHost);
    } else {
      siteRow.hidden = true;
    }
    const words = Array.isArray(data.pendingWords) ? data.pendingWords : [];
    pendingCount.textContent = String(words.length);
    exportBtn.disabled = words.length === 0;
    copyBtn.disabled = words.length === 0;
    clearBtn.hidden = words.length === 0;
  });
}

toggleEnabled.addEventListener("change", () => {
  chrome.storage.local.set({ boltfolio_enabled: toggleEnabled.checked });
});

toggleOnlineFallback.addEventListener("change", () => {
  chrome.storage.local.set({ boltfolio_online_fallback: toggleOnlineFallback.checked });
});

toggleSite.addEventListener("change", () => {
  if (!currentHost) return;
  chrome.storage.local.get({ blocked_hosts: [] }, (data) => {
    const blocked = Array.isArray(data.blocked_hosts) ? data.blocked_hosts : [];
    const next = toggleSite.checked
      ? blocked.filter((h) => h !== currentHost)
      : [...new Set([...blocked, currentHost])];
    chrome.storage.local.set({ blocked_hosts: next });
  });
});

exportBtn.addEventListener("click", () => {
  chrome.storage.local.get({ pendingWords: [] }, (data) => {
    const words = Array.isArray(data.pendingWords) ? data.pendingWords : [];
    if (words.length === 0) return;
    const payload = {
      type: "pack",
      version: 1,
      name: "Tarayıcı Kelimeleri",
      srcLang: "en",
      dstLang: "tr",
      words: words.map((w) => ({
        word: w.word,
        meaning: w.meaning || "",
        exampleSource: w.example || "",
        exampleTarget: w.exampleMeaning || ""
      }))
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "boltfolio_tarayici_kelimeleri.vocabolt";
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  });
});

copyBtn.addEventListener("click", () => {
  chrome.storage.local.get({ pendingWords: [] }, async (data) => {
    const words = Array.isArray(data.pendingWords) ? data.pendingWords : [];
    if (words.length === 0) return;
    const text = words.map((w) => `${w.word} = ${w.meaning || ""}`.trim()).join("\n");
    try {
      await navigator.clipboard.writeText(text);
      flashButton(copyBtn, "Kopyalandı ✓");
    } catch (_e) {
      flashButton(copyBtn, "Kopyalanamadı");
    }
  });
});

clearBtn.addEventListener("click", () => {
  if (!clearArmed) {
    clearArmed = true;
    clearBtn.textContent = "Emin misin? Silmek için tekrar tıkla";
    clearTimer = setTimeout(resetClearArm, 3000);
    return;
  }
  resetClearArm();
  chrome.runtime.sendMessage({ type: "clear" }, () => refreshState());
});

(async () => {
  try {
    const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
    if (tab && tab.url) {
      const u = new URL(tab.url);
      if (u.protocol === "http:" || u.protocol === "https:") {
        currentHost = u.hostname;
      }
    }
  } catch (_e) {
    // Ozel sayfa (chrome:// vb.)
  }
  refreshHealth();
  refreshState();
})();
