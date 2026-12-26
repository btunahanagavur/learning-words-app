#!/usr/bin/env python3
"""
Exports the core SnapWord architectural & source files into a single lightweight
Markdown bundle suitable for pasting or uploading to another AI reviewer (e.g., Claude).

Strictly excludes app/debug.keystore, local.properties, and binary assets.
"""

from __future__ import annotations

import argparse
from pathlib import Path

CORE_FILES = [
    ("gradle", "app/build.gradle.kts"),
    ("xml", "app/src/main/AndroidManifest.xml"),
    ("kotlin", "app/src/main/java/com/snapword/app/SnapWordApp.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/di/AppContainer.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/Srs.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/SearchFold.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/WordFormat.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/TextTokenizer.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordDao.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/SecretStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/PrefsStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/repository/WordRepository.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/repository/TranslationPipeline.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/remote/GeminiTranslator.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/remote/FreeTranslator.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/theme/Theme.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/MainActivity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt"),
]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo-root", default=".")
    parser.add_argument("--out", default="snapword_review_bundle.md")
    args = parser.parse_args()

    root = Path(args.repo_root).resolve()
    out = Path(args.out)

    sections = [
        "# SnapWord v4.1 — Architecture & Core Source Bundle",
        "",
        "> Bu dosya yalnızca mimari inceleme ve tavsiye almak için çekirdek kaynak kodlarını içerir.",
        "> `app/debug.keystore`, `local.properties` ve ikili sözlük verisi (`snapword_dict.db.bin`) güvenlik ve boyut nedeniyle hariç tutulmuştur.",
        "",
        "## Stack Summary",
        "- **Package:** `com.snapword.app` (Android minSdk 26, compileSdk/targetSdk 35)",
        "- **UI:** Jetpack Compose + Material 3 (4-tab NavigationBar, SYSTEM/LIGHT/DARK/AMOLED themes)",
        "- **Persistence:** Room + FTS4 (`words`, `words_fts`, `reviews`) + Read-only offline SQLite dictionary (`Wiktionary CC-BY-SA 4.0` + `Tatoeba CC-BY 2.0`)",
        "- **Network:** OkHttp + Kotlinx Serialization (`GeminiTranslator` 2026 free-tier models with fallback + parallel `FreeTranslator`)",
        "- **Security:** Android Keystore AES-256-GCM (`SecretStore`) + backup exclusion rules",
        "- **Background:** WorkManager (`DailyReminderWorker`), Quick Settings Tile (`SnapWordTileService`), Home Widget (`WordWidgetProvider`)",
        "",
        "## Included Files",
    ]

    for _, rel in CORE_FILES:
        if (root / rel).exists():
            sections.append(f"- `{rel}`")
    sections.append("")

    included_count = 0
    for lang, rel in CORE_FILES:
        p = root / rel
        if not p.exists():
            continue
        included_count += 1
        content = p.read_text(encoding="utf-8")
        sections.append(f"## `{rel}`")
        sections.append(f"```{lang}")
        sections.append(content.rstrip())
        sections.append("```")
        sections.append("")

    final_text = "\n".join(sections)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(final_text, encoding="utf-8")
    size_kb = out.stat().st_size / 1024.0
    print(f"[bundle] Wrote {included_count} files -> {out} ({size_kb:.1f} KB, {len(final_text.splitlines())} lines)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
