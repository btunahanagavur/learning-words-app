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
    ("xml", "app/src/main/res/xml/backup_rules.xml"),
    ("xml", "app/src/main/res/xml/data_extraction_rules.xml"),
    ("text", "app/proguard-rules.pro"),
    ("kotlin", "app/src/main/java/com/snapword/app/SnapWordApp.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/di/AppContainer.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/util/CrashLog.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/WordEntry.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/Srs.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/SearchFold.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/TurkishRanker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/WordFormat.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/JsonExt.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/TextTokenizer.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/BackupManager.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/study/StudyModels.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/study/SessionPlanner.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/study/ClozeBuilder.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/study/AnswerChecker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/domain/study/QuestionFactory.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordEntity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordFtsEntity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/ReviewLogEntity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordDao.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/SecretStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/PrefsStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/repository/WordRepository.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/repository/TranslationPipeline.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/remote/HttpClientFactory.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/remote/OkHttpExt.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/remote/GeminiTranslator.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/remote/FreeTranslator.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/EnrichWordWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/EnrichSweepWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/DailyReminderWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/AutoBackupWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/widget/WordWidgetProvider.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/theme/Theme.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/MainActivity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/components/AddEditWordSheet.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/components/V5Cards.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/MainViewModels.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/StudyHomeScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/DailySessionViewModel.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/DailySessionScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/SettingsScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/FlashcardScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/ClipboardReader.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/LookupViewModel.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt"),
    ("kotlin", "app/src/test/java/com/snapword/app/SnapWordDatabaseMigrationTest.kt"),
]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo-root", default=".")
    parser.add_argument("--out", default="snapword_review_bundle.md")
    args = parser.parse_args()

    root = Path(args.repo_root).resolve()
    out = Path(args.out)

    sections = [
        "# SnapWord v5.0 — Architecture & Core Source Bundle",
        "",
        "> Bu dosya yalnızca mimari inceleme ve tavsiye almak için çekirdek kaynak kodlarını içerir.",
        "> `app/debug.keystore`, `local.properties` ve ikili sözlük verisi (`snapword_dict.db.bin`) güvenlik ve boyut nedeniyle hariç tutulmuştur.",
        "",
        "## Stack Summary",
        "- **Package:** `com.snapword.app` (Android minSdk 26, compileSdk/targetSdk 35, R8 enabled on release, `SourceFile,LineNumberTable` kept for `CrashLog`)",
        "- **UI:** Jetpack Compose + Material 3 (4-tab NavigationBar, SYSTEM/LIGHT/DARK/AMOLED themes, `Bugünkü 5 dakikan` `DailySessionScreen`, compact `StudyHomeScreen`, `TurkishChoices`, `AutoBackupCard`, `CrashLogCard`)",
        "- **Study Engine:** Pure-Kotlin `domain/study/` (`SessionPlanner`, `QuestionFactory`, `ClozeBuilder`, `AnswerChecker`), `DailySessionViewModel`, 6 question modes (meaning/word/cloze choice, typed cloze/word, self fallback)",
        "- **Persistence:** Room v3 with exported schemas (`1.json`, `2.json`, `3.json`) + `MIGRATION_1_2` + `MIGRATION_2_3` + FTS4 + lossless `BackupManager` JSON v4 + weekly verified SAF `AutoBackupWorker` (keeps last 4)",
        "- **Dictionary:** Bundled Wiktionary + Tatoeba SQLite (`OfflineDictionary`), <5 ms English lookup unchanged, Turkish multi-candidate `turkishCandidates` boundary search + `TurkishRanker`",
        "- **Network & Security:** Cancellable OkHttp `await()` + `GeminiTranslator`, Android Keystore AES-256-GCM (`SecretStore`), privacy-safe `ClipboardReader`, local-only `CrashLog`",
        "- **Background:** WorkManager (`DailyReminderWorker` targeting `ROUTE_SESSION`, `EnrichWordWorker`, chained `EnrichSweepWorker`, `AutoBackupWorker`), Quick Settings Tile, Home Widget",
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
