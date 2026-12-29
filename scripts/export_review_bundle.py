#!/usr/bin/env python3
"""
Exports the core VocaBolt (:core, :app, :desktop) architectural & source files into a single
lightweight Markdown bundle suitable for external AI reviewers without repo access.

Strictly excludes app/debug.keystore, local.properties, and binary assets.
"""

from __future__ import annotations

import argparse
from pathlib import Path

CORE_FILES = [
    ("gradle", "settings.gradle.kts"),
    ("gradle", "build.gradle.kts"),
    ("gradle", "core/build.gradle.kts"),
    ("gradle", "core-test/build.gradle.kts"),
    ("gradle", "ui/build.gradle.kts"),
    ("gradle", "app/build.gradle.kts"),
    ("gradle", "desktop/build.gradle.kts"),
    ("xml", "app/src/main/AndroidManifest.xml"),
    ("xml", "app/src/main/res/values/strings.xml"),
    ("xml", "app/src/main/res/values-en/strings.xml"),
    ("xml", "app/src/main/res/values-de/strings.xml"),
    ("xml", "app/src/main/res/xml/backup_rules.xml"),
    ("xml", "app/src/main/res/xml/data_extraction_rules.xml"),
    ("text", "app/proguard-rules.pro"),
    # :core (KMP)
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/design/DesignTokens.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/platform/Platform.kt"),
    ("kotlin", "core/src/jvmMain/kotlin/com/snapword/app/platform/Platform.jvm.kt"),
    ("kotlin", "core/src/iosMain/kotlin/com/snapword/app/platform/Platform.ios.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/AppLanguage.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/i18n/AppStrings.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/WordEntry.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/WordStatus.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/FunctionWords.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/Srs.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/SearchFold.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/TurkishRanker.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/WordFormat.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/JsonExt.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/TextTokenizer.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/CopiedText.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/SpellSuggester.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/PackModels.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/PackTextParser.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/BackupManager.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/StudyModels.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/StudySource.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/PackStudySource.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/SessionPlanner.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/ClozeBuilder.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/AnswerChecker.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/domain/study/QuestionFactory.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/local/DictModels.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/local/DictionaryQueries.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/local/WordStore.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/local/PackStore.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/repository/WordRepository.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/repository/PackRepository.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/repository/TranslationPipeline.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/remote/ModelCatalog.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/remote/HttpTransport.kt"),
    ("kotlin", "core/src/jvmMain/kotlin/com/snapword/app/data/remote/HttpClientFactory.kt"),
    ("kotlin", "core/src/jvmMain/kotlin/com/snapword/app/data/remote/OkHttpTransport.kt"),
    ("kotlin", "core/src/iosMain/kotlin/com/snapword/app/data/remote/IosHttpTransport.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/remote/OkHttpExt.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/remote/FreeServerCooldown.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/remote/GeminiTranslator.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/data/remote/FreeTranslator.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/worker/EnrichExecutor.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/ui/screens/DailySessionController.kt"),
    ("kotlin", "core/src/commonMain/kotlin/com/snapword/app/ui/popup/LookupController.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/BackupManagerVocaboltTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/CopiedTextTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/SpellSuggesterTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/WordStatusTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/FunctionWordsAndBulkTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/DesignTokensTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/I18nCatalogTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/PackTextParserTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/PackStudySessionTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/PlatformParityTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/study/StudyEngineTest.kt"),
    ("kotlin", "core/src/commonTest/kotlin/com/snapword/app/TranslationPipelineSentenceTest.kt"),
    ("kotlin", "core/src/jvmTest/kotlin/com/snapword/app/CoreNoAndroidImportsTest.kt"),
    ("kotlin", "core/src/jvmTest/kotlin/com/snapword/app/GeminiTranslatorTest.kt"),
    # :core-test
    ("kotlin", "core-test/src/commonMain/kotlin/com/snapword/app/data/local/WordStoreContractTest.kt"),
    ("kotlin", "core-test/src/commonMain/kotlin/com/snapword/app/data/local/PackStoreContractTest.kt"),
    # :ui + iosApp (iOS)
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/theme/VocaIosTheme.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/theme/IosFonts.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/components/VbIcons.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/components/VbComponents.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/IosUiContracts.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/VocaBoltIosApp.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/screens/TodayScreen.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/screens/LookupSheet.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/screens/LibraryScreen.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/screens/PacksScreen.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/screens/StatsScreen.kt"),
    ("kotlin", "ui/src/commonMain/kotlin/com/vocabolt/ui/screens/SettingsScreen.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/data/IosDatabase.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/data/IosOfflineDictionary.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/platform/IosSecretStore.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/platform/IosPrefsStore.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/platform/IosSpeaker.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/platform/IosReminderScheduler.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/platform/IosClipboard.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/platform/IosBackupService.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/IosAppController.kt"),
    ("kotlin", "ui/src/iosMain/kotlin/com/vocabolt/ui/MainViewController.kt"),
    ("kotlin", "ui/src/iosTest/kotlin/com/vocabolt/ui/IosWordStoreContractTest.kt"),
    ("kotlin", "ui/src/iosTest/kotlin/com/vocabolt/ui/IosPackStoreContractTest.kt"),
    ("swift", "iosApp/iosApp/VocaBoltApp.swift"),
    ("xml", "iosApp/iosApp/Info.plist"),
    ("text", "iosApp/iosApp.xcodeproj/project.pbxproj"),
    # :app
    ("kotlin", "app/src/main/java/com/snapword/app/SnapWordApp.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/di/AppContainer.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/util/CrashLog.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordEntity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordFtsEntity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/ReviewLogEntity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/PackEntities.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/PackDao.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/RoomPackStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/SnapWordDatabase.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/WordDao.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/RoomWordStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/OfflineDictionary.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/SecretStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/local/PrefsStore.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/data/repository/AndroidTranslationPipeline.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/EnrichWordWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/EnrichSweepWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/DailyReminderWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/worker/AutoBackupWorker.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/widget/WordWidgetProvider.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/theme/Color.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/theme/Type.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/theme/Theme.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/components/VbComponents.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/MainActivity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/DailySessionViewModel.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/MainViewModels.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/StudyHomeScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/LibraryScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/PacksScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/DailySessionScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/StatsScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/SettingsScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/FlashcardScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/QuizScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/screens/StoryScreen.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/LookupViewModel.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/ProcessTextActivity.kt"),
    ("kotlin", "app/src/main/java/com/snapword/app/ui/popup/SnapWordTileService.kt"),
    ("kotlin", "app/src/test/java/com/snapword/app/SnapWordDatabaseMigrationTest.kt"),
    ("kotlin", "app/src/test/java/com/snapword/app/RoomWordStoreContractTest.kt"),
    ("kotlin", "app/src/test/java/com/snapword/app/RoomPackStoreContractTest.kt"),
    # :desktop
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/Main.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/util/DesktopCrashLog.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopPaths.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/data/SqliteWordStore.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopOfflineDictionary.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopSecretStore.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/data/DesktopPrefsStore.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/HotkeySpec.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/FrameHitTest.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsFrameStyler.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsHotkeyManager.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsSelectionCapturer.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/PopupPositioner.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/DesktopSpeaker.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/WindowsAutostart.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/platform/SingleInstanceGuard.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/service/DesktopEnrichScheduler.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/service/DesktopBackupService.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/theme/DesktopTheme.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/components/VbComponents.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/DesktopAppState.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/MainWindow.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/popup/LookupPopupWindow.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/TodayDesktopScreen.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/LibraryDesktopScreen.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/PacksDesktopScreen.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/StatsDesktopScreen.kt"),
    ("kotlin", "desktop/src/main/kotlin/com/vocabolt/desktop/ui/screens/SettingsDesktopScreen.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/SqliteWordStoreContractTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/SqlitePackStoreContractTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/SqliteWordStoreTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/WindowsSelectionCapturerTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/PopupPositionerTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/DesktopBackupServiceTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/DesktopOfflineDictionaryTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/DesktopPrefsAndSecretStoreTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/DesktopEnrichSchedulerTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/HotkeySpecTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/SingleInstanceGuardTest.kt"),
    ("kotlin", "desktop/src/test/kotlin/com/vocabolt/desktop/platform/FrameHitTestTest.kt"),
]


def discover_extra_files(root: Path) -> list[tuple[str, str]]:
    extras: list[tuple[str, str]] = []
    wf_dir = root / ".github" / "workflows"
    if wf_dir.is_dir():
        for p in sorted(wf_dir.glob("*.yml")):
            extras.append(("yaml", p.relative_to(root).as_posix()))
    tools_dir = root / "tools"
    if tools_dir.is_dir():
        lang_map = {".py": "python", ".json": "json", ".sh": "bash", ".md": "markdown", ".csv": "csv"}
        for p in sorted(tools_dir.rglob("*")):
            if p.is_file() and p.suffix.lower() in lang_map and p.stat().st_size < 200_000:
                extras.append((lang_map[p.suffix.lower()], p.relative_to(root).as_posix()))
    return extras


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo-root", default=".")
    parser.add_argument("--out", default="docs/snapword_review_bundle.md")
    args = parser.parse_args()

    root = Path(args.repo_root).resolve()
    out = Path(args.out)

    all_files = CORE_FILES + discover_extra_files(root)

    sections = [
        "# VocaBolt (Android v5.1, Windows PC v1.0 & iOS v1.0) — Architecture & Core Source Bundle",
        "",
        "> Bu dosya yalnızca mimari inceleme için çekirdek kaynak kodlarını içerir.",
        "> `app/debug.keystore`, `local.properties` ve ikili sözlük verisi (`snapword_dict.db.bin`) hariç tutulmuştur.",
        "",
        "## Included Files",
    ]

    for _, rel in all_files:
        if (root / rel).exists():
            sections.append(f"- `{rel}`")
    sections.append("")

    included_count = 0
    for lang, rel in all_files:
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
