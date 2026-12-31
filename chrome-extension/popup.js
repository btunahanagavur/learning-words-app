const statusBadge = document.getElementById("status-badge");
const toggleEnabled = document.getElementById("toggle-enabled");
const pendingCount = document.getElementById("pending-count");
const exportBtn = document.getElementById("export-btn");
const clearBtn = document.getElementById("clear-btn");

function refreshHealth() {
  chrome.runtime.sendMessage({ type: "health" }, (res) => {
    if (res && res.ok) {
      statusBadge.textContent = "Bağlı ✓";
      statusBadge.classList.add("online");
    } else {
      statusBadge.textContent = "Çevrimdışı";
      statusBadge.classList.remove("online");
    }
  });
}

function refreshState() {
  chrome.storage.local.get({ boltfolio_enabled: true, pendingWords: [] }, (data) => {
    toggleEnabled.checked = data.boltfolio_enabled !== false;
    const words = Array.isArray(data.pendingWords) ? data.pendingWords : [];
    pendingCount.textContent = String(words.length);
    exportBtn.disabled = words.length === 0;
    clearBtn.hidden = words.length === 0;
  });
}

toggleEnabled.addEventListener("change", () => {
  chrome.storage.local.set({ boltfolio_enabled: toggleEnabled.checked });
});

exportBtn.addEventListener("click", () => {
  chrome.storage.local.get({ pendingWords: [] }, (data) => {
    const words = Array.isArray(data.pendingWords) ? data.pendingWords : [];
    if (words.length === 0) return;
    const payload = {
      format: "vocabolt-pack",
      version: 1,
      name: "Tarayıcı Kelimeleri",
      words: words.map((w) => ({
        word: w.word,
        meaning: w.meaning || "",
        example: w.example || "",
        exampleMeaning: w.exampleMeaning || ""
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

clearBtn.addEventListener("click", () => {
  chrome.storage.local.set({ pendingWords: [] }, refreshState);
});

refreshHealth();
refreshState();
