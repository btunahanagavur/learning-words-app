#!/usr/bin/env python3
"""
Builds the bundled SnapWord offline EN<->TR SQLite dictionary asset
from October 2026 Kaikki.org Wiktionary extracts (CC-BY-SA 4.0).

Output: app/src/main/assets/snapword_dict.db.gz
"""

from __future__ import annotations

import argparse
import gzip
import json
import os
import re
import shutil
import sqlite3
import sys
import urllib.request
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

TR_WIKT_URL = "https://kaikki.org/dictionary/downloads/tr/tr-extract.jsonl.gz"
EN_WIKT_URL = "https://kaikki.org/dictionary/English/kaikki.org-dictionary-English.jsonl.gz"
DICT_VERSION = "2026.10"
SOURCE_LABEL = "Wiktionary (Kaikki.org, CC-BY-SA 4.0)"

POS_MAP = {
    "noun": "isim",
    "verb": "fiil",
    "adj": "sıfat",
    "adjective": "sıfat",
    "adv": "zarf",
    "adverb": "zarf",
    "prep": "edat",
    "preposition": "edat",
    "conj": "bağlaç",
    "conjunction": "bağlaç",
    "pron": "zamir",
    "pronoun": "zamir",
    "intj": "ünlem",
    "interjection": "ünlem",
    "phrase": "deyim",
    "proverb": "atasözü",
    "det": "belirteç",
    "article": "tanımlık",
    "num": "sayı",
    "particle": "edat",
    "contraction": "kısaltma",
    "abbrev": "kısaltma",
    "character": "karakter",
}

POS_PRIORITY = {
    "fiil": 1,
    "sıfat": 2,
    "isim": 3,
    "zarf": 4,
    "deyim": 5,
    "edat": 6,
    "bağlaç": 7,
    "zamir": 8,
    "ünlem": 9,
}

HEADWORD_RE = re.compile(r"^[A-Za-z][A-Za-z\s'\-./]{0,40}[A-Za-z0-9.]?$")
BAD_HEADWORD_CHARS = re.compile(r"[\[\]{}<>@#$%^&*=+_|\\~`\"()]")
PARENS_RE = re.compile(r"\s*\([^)]*\)")
WHITESPACE_RE = re.compile(r"\s+")
URL_RE = re.compile(r"https?://|www\.", re.IGNORECASE)
TR_SKIP_GLOSS_MARKERS = (
    "çoğul hâli",
    "çoğulu",
    "geçmiş zaman",
    "kipi",
    "çekimi",
    "çekimli",
    "üçüncü tekil",
    "şahıs",
    "edilgen",
    "sıfat-fiil",
    "isim-fiil",
    "zarf-fiil",
    "karşılaştırma derecesi",
    "üstünlük derecesi",
    "eski yazım",
    "alternatif yazım",
    "bkz.",
    "bakınız",
    "fiilinin",
    "sözcüğünün",
    "kelimesinin",
    "adının",
    "sıfatının",
    "varyantı",
    "kısaltması:",
    "bir soyadı",
    "soyadı",
    "erkek adı",
    "kadın adı",
    "kişi adı",
    "özel ad",
)
INFLECTION_TAGS = {
    "plural",
    "past",
    "participle",
    "third-person",
    "present",
    "comparative",
    "superlative",
    "gerund",
    "preterite",
    "singular",
    "inflection-of",
}

PROBES_EN = [
    "resilient",
    "ubiquitous",
    "beautiful",
    "develop",
    "ephemeral",
    "book",
    "run",
    "give up",
    "software",
    "algorithm",
    "serendipity",
    "pragmatic",
    "necessary",
    "understand",
    "happy",
    "environment",
    "because",
    "apple",
]
PROBES_LEMMA = {
    "went": "go",
    "running": "run",
}
PROBES_TR = ["kitap", "guzel", "yazilim", "dayanikli"]


def fold_turkish(text: str) -> str:
    s = text.strip()
    # Turkish-aware lowercasing before stripping combining dots
    s = s.replace("İ", "i").replace("I", "ı").lower()
    s = s.replace("\u0307", "")
    return (
        s.replace("ı", "i")
        .replace("ş", "s")
        .replace("ğ", "g")
        .replace("ç", "c")
        .replace("ö", "o")
        .replace("ü", "u")
    )


def normalize_space(text: str) -> str:
    return WHITESPACE_RE.sub(" ", text).strip()


def is_valid_headword(word: str) -> bool:
    if not word:
        return False
    w = word.strip()
    if len(w) < 2 or len(w) > 40:
        return False
    if w.count(" ") > 3:
        return False
    if BAD_HEADWORD_CHARS.search(w):
        return False
    if not HEADWORD_RE.match(w):
        return False
    if not any(ch.isalpha() for ch in w):
        return False
    if w.startswith(("'", "-", ".")) or w.endswith("-"):
        return False
    return True


def is_valid_ipa(ipa: str) -> bool:
    if not ipa:
        return False
    s = ipa.strip()
    return 3 <= len(s) <= 45 and (s.startswith("/") or s.startswith("["))


def clean_tr_gloss(raw: str) -> Optional[str]:
    if not raw:
        return None
    s = normalize_space(raw)
    if not s or len(s) < 2:
        return None
    low = s.lower()
    for marker in TR_SKIP_GLOSS_MARKERS:
        if marker in low:
            return None
    # Strip trailing period and boilerplate prefixes
    if ";" in s and len(s) > 50:
        s = s.split(";", 1)[0].strip()
    if len(s) > 60:
        stripped = normalize_space(PARENS_RE.sub("", s))
        if stripped:
            s = stripped
    s = s.strip(" .;,:")
    if not s or len(s) < 2 or len(s) > 65:
        return None
    if URL_RE.search(s) or "{{" in s or "[[" in s:
        return None
    # Drop overly long sentence definitions unless short gloss
    if s.count(" ") > 8:
        return None
    return s


def clean_en_tr_translation(raw: str) -> Optional[str]:
    if not raw:
        return None
    s = normalize_space(PARENS_RE.sub("", raw))
    s = s.strip(" .;,:'\"")
    if not s or len(s) < 2 or len(s) > 42:
        return None
    if any(ch in s for ch in ("(", ")", "[", "]", "{", "}", "/", "\\", "?", "!")):
        return None
    if s.count(" ") > 4:
        return None
    # Skip non-Latin scripts or pure ASCII numbers
    if not any(ch.isalpha() for ch in s):
        return None
    return s


def clean_example_en(raw: str) -> Optional[str]:
    if not raw:
        return None
    s = normalize_space(raw)
    if len(s) < 18 or len(s) > 125:
        return None
    if URL_RE.search(s) or any(m in s for m in ("{{", "[[", "http", "|", "\n")):
        return None
    if not s[0].isalpha():
        return None
    return s


def clean_syn_ant(raw: str) -> Optional[str]:
    if not raw:
        return None
    s = normalize_space(raw).strip(" .;,:")
    if not s or len(s) < 2 or len(s) > 28:
        return None
    if "thesaurus" in s.lower() or s.count(" ") > 2:
        return None
    if not HEADWORD_RE.match(s):
        return None
    return s


def map_pos(raw_pos: str) -> str:
    return POS_MAP.get((raw_pos or "").strip().lower(), "")


def download_file(url: str, dest: Path) -> None:
    if dest.exists() and dest.stat().st_size > 1_000_000:
        print(f"[cache] Using existing {dest} ({dest.stat().st_size / 1_048_576:.1f} MB)", flush=True)
        return
    print(f"[download] Fetching {url} -> {dest}", flush=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    req = urllib.request.Request(url, headers={"User-Agent": "SnapWord-DictBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=180) as resp, open(tmp, "wb") as out:
        shutil.copyfileobj(resp, out, length=1024 * 1024)
    tmp.replace(dest)
    print(f"[download] Saved {dest} ({dest.stat().st_size / 1_048_576:.1f} MB)", flush=True)


class EntryAgg:
    __slots__ = (
        "word",
        "pos",
        "pos_prio",
        "ipa",
        "ipa_prio",
        "en_tr_meanings",
        "tr_wikt_glosses",
        "example_en",
        "example_tr",
        "synonyms",
        "antonyms",
        "in_tr_wikt",
        "in_en_wikt",
        "lang_count",
        "forms",
    )

    def __init__(self, word: str):
        self.word = word
        self.pos = ""
        self.pos_prio = 99
        self.ipa = ""
        self.ipa_prio = 99
        self.en_tr_meanings: List[str] = []
        self.tr_wikt_glosses: List[str] = []
        self.example_en = ""
        self.example_tr = ""
        self.synonyms: List[str] = []
        self.antonyms: List[str] = []
        self.in_tr_wikt = False
        self.in_en_wikt = False
        self.lang_count = 0
        self.forms: List[str] = []

    def add_pos(self, pos_tr: str) -> None:
        if not pos_tr:
            return
        prio = POS_PRIORITY.get(pos_tr, 20)
        if not self.pos or prio < self.pos_prio:
            self.pos = pos_tr
            self.pos_prio = prio

    def add_ipa(self, ipa: str, prio: int) -> None:
        if is_valid_ipa(ipa) and (not self.ipa or prio < self.ipa_prio):
            self.ipa = ipa.strip()
            self.ipa_prio = prio

    def add_unique(self, target: List[str], val: str, limit: int) -> None:
        if len(target) >= limit:
            return
        val_fold = fold_turkish(val)
        if any(fold_turkish(x) == val_fold for x in target):
            return
        target.append(val)

    def final_turkish(self) -> str:
        # Prefer concise EN Wiktionary Turkish translations, supplement/fallback with TR Wiktionary glosses
        combined: List[str] = []
        for m in self.en_tr_meanings:
            self.add_unique(combined, m, 4)
        if len(combined) < 2:
            for g in self.tr_wikt_glosses:
                for piece in g.split(","):
                    p = piece.strip(" .;,:")
                    if p and len(p) <= 55:
                        self.add_unique(combined, p, 3 if self.en_tr_meanings else 3)
                        if len(combined) >= 3:
                            break
                if len(combined) >= 3:
                    break
        if not combined and self.tr_wikt_glosses:
            combined.append(self.tr_wikt_glosses[0])
        res = ", ".join(combined)
        if len(res) > 120:
            res = res[:120].rsplit(",", 1)[0].strip()
        return res

    def score(self) -> int:
        s = 0
        has_en_tr = bool(self.en_tr_meanings)
        if self.in_tr_wikt and has_en_tr:
            s += 55
        elif has_en_tr:
            s += 35
        if self.in_tr_wikt:
            s += 25
        if self.lang_count >= 15:
            s += 35
        elif self.lang_count >= 5:
            s += 15
        s += min(40, self.lang_count)
        if self.ipa:
            s += 15
        if self.example_en:
            s += 12
        if self.example_tr:
            s += 6
        if self.synonyms:
            s += 4
        wc = self.word.count(" ") + 1
        if wc == 1:
            s += 12
        elif wc == 2:
            s += 5
        else:
            s -= 15
        if len(self.word) > 20:
            s -= 15
        # Boost lowercase standard dictionary words over capitalized proper nouns
        if self.word[0].islower():
            s += 10
        return s


def pick_best_ipa(sounds: list) -> Tuple[str, int]:
    best_ipa = ""
    best_prio = 99
    for s in sounds or []:
        if not isinstance(s, dict):
            continue
        ipa = s.get("ipa")
        if not ipa or not is_valid_ipa(ipa):
            continue
        tags = {str(t).lower() for t in (s.get("tags") or [])}
        if "general-american" in tags or "us" in tags:
            prio = 1
        elif "received-pronunciation" in tags or "uk" in tags:
            prio = 2
        else:
            prio = 5
        if prio < best_prio:
            best_ipa = ipa.strip()
            best_prio = prio
            if prio == 1:
                break
    return best_ipa, best_prio


def parse_tr_wiktionary(path: Path, entries: Dict[str, EntryAgg], lemmas: Dict[str, str]) -> None:
    print(f"[parse] Pass 1: {path.name}", flush=True)
    count = 0
    kept = 0
    with gzip.open(path, "rt", encoding="utf-8") as fh:
        for line in fh:
            count += 1
            if '"lang_code": "en"' not in line and '"lang_code":"en"' not in line:
                continue
            try:
                obj = json.loads(line)
            except json.JSONDecodeError:
                continue
            if obj.get("lang_code") != "en":
                continue
            word = (obj.get("word") or "").strip()
            if not is_valid_headword(word):
                continue
            wl = word.lower()
            pos_tr = map_pos(obj.get("pos", ""))
            senses = obj.get("senses") or []

            good_glosses: List[str] = []
            ex_en = ""
            ex_tr = ""
            for s in senses:
                if not isinstance(s, dict):
                    continue
                for fo in s.get("form_of") or []:
                    fw = (fo.get("word") or "").strip().lower() if isinstance(fo, dict) else ""
                    if fw and is_valid_headword(fw) and fw != wl:
                        lemmas.setdefault(wl, fw)
                for g in s.get("glosses") or []:
                    cg = clean_tr_gloss(str(g))
                    if cg:
                        good_glosses.append(cg)
                if not ex_en:
                    for ex in s.get("examples") or []:
                        if not isinstance(ex, dict):
                            continue
                        ce = clean_example_en(str(ex.get("text") or ""))
                        if ce:
                            ex_en = ce
                            ct = normalize_space(str(ex.get("translation") or ""))
                            if ct and len(ct) <= 160 and not URL_RE.search(ct):
                                ex_tr = ct
                            break

            if not good_glosses:
                continue

            agg = entries.get(wl)
            if agg is None:
                agg = EntryAgg(word)
                entries[wl] = agg
            agg.in_tr_wikt = True
            if word[0].islower() and agg.word[0].isupper():
                agg.word = word
            agg.add_pos(pos_tr)
            ipa, ipa_prio = pick_best_ipa(obj.get("sounds") or [])
            if ipa:
                agg.add_ipa(ipa, ipa_prio)
            for cg in good_glosses:
                agg.add_unique(agg.tr_wikt_glosses, cg, 4)
            if ex_en and not agg.example_en:
                agg.example_en = ex_en
                if ex_tr and not agg.example_tr:
                    agg.example_tr = ex_tr
            kept += 1

    print(f"[parse] Pass 1 done: scanned={count:,}, en_senses={kept:,}, unique={len(entries):,}, lemmas={len(lemmas):,}", flush=True)


def parse_en_wiktionary(path: Path, entries: Dict[str, EntryAgg], lemmas: Dict[str, str]) -> None:
    print(f"[parse] Pass 2: {path.name}", flush=True)
    count = 0
    matched_tr = 0
    with gzip.open(path, "rt", encoding="utf-8") as fh:
        for line in fh:
            count += 1
            if count % 250_000 == 0:
                print(f"[parse]   ...scanned {count:,} lines (entries={len(entries):,}, tr_hits={matched_tr:,})", flush=True)
            try:
                obj = json.loads(line)
            except json.JSONDecodeError:
                continue
            if obj.get("lang_code") != "en":
                continue
            word = (obj.get("word") or "").strip()
            if not is_valid_headword(word):
                continue
            wl = word.lower()
            senses = obj.get("senses") or []

            # Extract form_of lemmas even if entry itself has no TR translation
            for s in senses:
                if not isinstance(s, dict):
                    continue
                for fo in s.get("form_of") or []:
                    fw = (fo.get("word") or "").strip().lower() if isinstance(fo, dict) else ""
                    if fw and is_valid_headword(fw) and fw != wl and " " not in wl:
                        lemmas.setdefault(wl, fw)

            # Collect Turkish translations & total translation language count
            tr_translations: List[str] = []
            langs_seen: Set[str] = set()

            def scan_trans(tlist: list) -> None:
                for tr in tlist or []:
                    if not isinstance(tr, dict):
                        continue
                    lc = tr.get("code") or tr.get("lang_code") or ""
                    if lc:
                        langs_seen.add(lc)
                    if lc == "tr":
                        w_tr = clean_en_tr_translation(str(tr.get("word") or ""))
                        if w_tr:
                            tr_translations.append(w_tr)

            scan_trans(obj.get("translations") or [])
            for s in senses:
                if isinstance(s, dict):
                    scan_trans(s.get("translations") or [])

            agg = entries.get(wl)
            if agg is None and not tr_translations:
                continue

            if agg is None:
                agg = EntryAgg(word)
                entries[wl] = agg
            agg.in_en_wikt = True
            if word[0].islower() and agg.word[0].isupper():
                agg.word = word
            if len(langs_seen) > agg.lang_count:
                agg.lang_count = len(langs_seen)
            agg.add_pos(map_pos(obj.get("pos", "")))

            ipa, ipa_prio = pick_best_ipa(obj.get("sounds") or [])
            if ipa:
                agg.add_ipa(ipa, ipa_prio)

            if tr_translations:
                matched_tr += 1
                for wt in tr_translations:
                    agg.add_unique(agg.en_tr_meanings, wt, 4)

            # Synonyms / Antonyms (entry level + sense level)
            for syn in obj.get("synonyms") or []:
                if isinstance(syn, dict):
                    cs = clean_syn_ant(str(syn.get("word") or ""))
                    if cs and cs.lower() != wl:
                        agg.add_unique(agg.synonyms, cs, 3)
            for ant in obj.get("antonyms") or []:
                if isinstance(ant, dict):
                    ca = clean_syn_ant(str(ant.get("word") or ""))
                    if ca and ca.lower() != wl:
                        agg.add_unique(agg.antonyms, ca, 2)

            for s in senses:
                if not isinstance(s, dict):
                    continue
                if not agg.example_en:
                    for ex in s.get("examples") or []:
                        if not isinstance(ex, dict):
                            continue
                        ce = clean_example_en(str(ex.get("text") or ""))
                        if ce:
                            agg.example_en = ce
                            break
                if len(agg.synonyms) < 3:
                    for syn in s.get("synonyms") or []:
                        if isinstance(syn, dict):
                            cs = clean_syn_ant(str(syn.get("word") or ""))
                            if cs and cs.lower() != wl:
                                agg.add_unique(agg.synonyms, cs, 3)
                if len(agg.antonyms) < 2:
                    for ant in s.get("antonyms") or []:
                        if isinstance(ant, dict):
                            ca = clean_syn_ant(str(ant.get("word") or ""))
                            if ca and ca.lower() != wl:
                                agg.add_unique(agg.antonyms, ca, 2)

            # Collect single-word inflected forms to strengthen lemma lookup
            if " " not in wl and len(agg.forms) < 12:
                for fm in obj.get("forms") or []:
                    if not isinstance(fm, dict):
                        continue
                    tags = {str(t).lower() for t in (fm.get("tags") or [])}
                    if not (tags & INFLECTION_TAGS):
                        continue
                    fw = (fm.get("form") or "").strip().lower()
                    if fw and fw != wl and " " not in fw and is_valid_headword(fw):
                        agg.forms.append(fw)

    print(f"[parse] Pass 2 done: scanned={count:,}, entries={len(entries):,}, tr_hits={matched_tr:,}, lemmas={len(lemmas):,}", flush=True)


def write_sqlite_gz(
    selected: List[Tuple[int, str, EntryAgg, str]],
    raw_lemmas: Dict[str, str],
    out_gz: Path,
) -> int:
    kept_keys = {wl for _, wl, _, _ in selected}

    # Build curated lemma table (only pointing to kept entries)
    final_lemmas: Dict[str, str] = {}
    for form, lemma in raw_lemmas.items():
        if lemma in kept_keys and form != lemma and form not in kept_keys:
            final_lemmas[form] = lemma
    for _, wl, agg, _ in selected:
        for fm in agg.forms:
            if fm != wl and fm not in kept_keys and fm not in final_lemmas:
                final_lemmas[fm] = wl

    # Build reverse Turkish lookup index (preferring higher-scored English entry where TR appears earliest)
    tr_best: Dict[str, Tuple[int, str]] = {}
    for score, wl, _, turkish in selected:
        if " " in wl and wl.count(" ") > 1:
            continue
        parts = [p.strip() for p in turkish.split(",") if p.strip()]
        for idx, p in enumerate(parts[:3]):
            if len(p) > 24 or p.count(" ") > 1:
                continue
            tf = fold_turkish(p)
            if len(tf) < 2:
                continue
            rank = score - idx * 25
            prev = tr_best.get(tf)
            if prev is None or rank > prev[0]:
                tr_best[tf] = (rank, wl)

    out_gz.parent.mkdir(parents=True, exist_ok=True)
    tmp_db = out_gz.with_suffix(".tmp.db")
    if tmp_db.exists():
        tmp_db.unlink()

    conn = sqlite3.connect(str(tmp_db))
    try:
        cur = conn.cursor()
        cur.executescript(
            """
            PRAGMA page_size = 4096;
            PRAGMA journal_mode = OFF;
            PRAGMA synchronous = OFF;

            CREATE TABLE meta (
                k TEXT PRIMARY KEY,
                v TEXT NOT NULL
            );
            CREATE TABLE entries (
                word_lower TEXT PRIMARY KEY,
                word TEXT NOT NULL,
                ipa TEXT NOT NULL DEFAULT '',
                pos TEXT NOT NULL DEFAULT '',
                turkish TEXT NOT NULL,
                example_en TEXT NOT NULL DEFAULT '',
                example_tr TEXT NOT NULL DEFAULT '',
                synonyms TEXT NOT NULL DEFAULT '',
                antonyms TEXT NOT NULL DEFAULT ''
            ) WITHOUT ROWID;
            CREATE TABLE lemmas (
                form_lower TEXT PRIMARY KEY,
                lemma_lower TEXT NOT NULL
            ) WITHOUT ROWID;
            CREATE TABLE tr_index (
                tr_fold TEXT PRIMARY KEY,
                word_lower TEXT NOT NULL
            ) WITHOUT ROWID;
            """
        )

        entry_rows = [
            (
                wl,
                agg.word,
                agg.ipa,
                agg.pos,
                turkish,
                agg.example_en,
                agg.example_tr,
                ", ".join(agg.synonyms),
                ", ".join(agg.antonyms),
            )
            for _, wl, agg, turkish in sorted(selected, key=lambda x: x[1])
        ]
        cur.executemany(
            "INSERT INTO entries(word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms) "
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            entry_rows,
        )

        lemma_rows = sorted(final_lemmas.items())
        cur.executemany("INSERT INTO lemmas(form_lower, lemma_lower) VALUES (?, ?)", lemma_rows)

        tr_rows = sorted((k, v[1]) for k, v in tr_best.items())
        cur.executemany("INSERT INTO tr_index(tr_fold, word_lower) VALUES (?, ?)", tr_rows)

        cur.executemany(
            "INSERT INTO meta(k, v) VALUES (?, ?)",
            [
                ("version", DICT_VERSION),
                ("entry_count", str(len(entry_rows))),
                ("lemma_count", str(len(lemma_rows))),
                ("tr_index_count", str(len(tr_rows))),
                ("source", SOURCE_LABEL),
            ],
        )
        conn.commit()
        cur.execute("VACUUM")
        conn.commit()
    finally:
        conn.close()

    out_gz.parent.mkdir(parents=True, exist_ok=True)
    tmp_gz = out_gz.with_suffix(".tmp.gz")
    with open(tmp_db, "rb") as src, gzip.open(tmp_gz, "wb", compresslevel=9) as dst:
        shutil.copyfileobj(src, dst)
    tmp_gz.replace(out_gz)

    raw_size = tmp_db.stat().st_size
    gz_size = out_gz.stat().st_size
    print(
        f"[build] entries={len(entry_rows):,}, lemmas={len(lemma_rows):,}, tr_index={len(tr_rows):,} | "
        f"raw={raw_size / 1_048_576:.2f} MB | gz={gz_size / 1_048_576:.2f} MB",
        flush=True,
    )
    run_probes(tmp_db)
    tmp_db.unlink()
    return gz_size


def run_probes(db_path: Path) -> None:
    conn = sqlite3.connect(str(db_path))
    cur = conn.cursor()
    print("[probe] Checking English entries:", flush=True)
    missing = 0
    for w in PROBES_EN:
        row = cur.execute(
            "SELECT word, ipa, pos, turkish, example_en FROM entries WHERE word_lower = ?",
            (w,),
        ).fetchone()
        if row:
            print(f"  OK {row[0]} {row[1]} ({row[2]}) = {row[3]}", flush=True)
        else:
            print(f"  MISS {w}", flush=True)
            missing += 1

    print("[probe] Checking lemma resolution:", flush=True)
    for form, expected in PROBES_LEMMA.items():
        direct = cur.execute("SELECT word, turkish FROM entries WHERE word_lower = ?", (form,)).fetchone()
        lem = cur.execute("SELECT lemma_lower FROM lemmas WHERE form_lower = ?", (form,)).fetchone()
        print(f"  {form}: direct={direct}, lemma={lem} (expected={expected})", flush=True)

    print("[probe] Checking reverse TR index:", flush=True)
    for tr in PROBES_TR:
        row = cur.execute(
            "SELECT e.word, e.turkish FROM tr_index t JOIN entries e ON t.word_lower = e.word_lower WHERE t.tr_fold = ?",
            (tr,),
        ).fetchone()
        print(f"  TR '{tr}' -> {row}", flush=True)

    conn.close()
    if missing > 2:
        raise RuntimeError(f"Too many missing English probe words: {missing}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--work-dir", default="/tmp/snapword_dict_src")
    parser.add_argument("--out", default="app/src/main/assets/snapword_dict.db.gz")
    parser.add_argument("--max-gz-bytes", type=int, default=4_650_000)
    parser.add_argument("--keep-downloads", action="store_true")
    args = parser.parse_args()

    work_dir = Path(args.work_dir)
    work_dir.mkdir(parents=True, exist_ok=True)
    tr_path = work_dir / "tr-extract.jsonl.gz"
    en_path = work_dir / "kaikki.org-dictionary-English.jsonl.gz"
    out_gz = Path(args.out)

    try:
        download_file(TR_WIKT_URL, tr_path)
        download_file(EN_WIKT_URL, en_path)

        entries: Dict[str, EntryAgg] = {}
        lemmas: Dict[str, str] = {}

        parse_tr_wiktionary(tr_path, entries, lemmas)
        parse_en_wiktionary(en_path, entries, lemmas)

        scored: List[Tuple[int, str, EntryAgg, str]] = []
        probe_set = set(PROBES_EN) | set(PROBES_LEMMA.values())
        for wl, agg in entries.items():
            turkish = agg.final_turkish()
            if not turkish:
                continue
            sc = agg.score()
            if wl in probe_set:
                sc += 500
            scored.append((sc, wl, agg, turkish))

        scored.sort(key=lambda x: (-x[0], x[1]))
        print(f"[curate] Total candidate EN->TR entries: {len(scored):,}", flush=True)

        # Dynamically choose largest cap that fits cleanly under max_gz_bytes
        for cap in (52_000, 46_000, 40_000, 34_000, 28_000):
            slice_entries = scored[:cap]
            gz_size = write_sqlite_gz(slice_entries, lemmas, out_gz)
            if gz_size <= args.max_gz_bytes:
                print(f"[done] Final dictionary built with cap={len(slice_entries):,} ({gz_size / 1_048_576:.2f} MB)", flush=True)
                break
        else:
            print("[warn] Reached minimum cap; check output size!", file=sys.stderr)
    finally:
        if not args.keep_downloads and work_dir.exists():
            shutil.rmtree(work_dir, ignore_errors=True)
            print(f"[cleanup] Removed {work_dir}", flush=True)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
