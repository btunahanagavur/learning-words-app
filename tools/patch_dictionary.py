#!/usr/bin/env python3
"""
Patches app/src/main/assets/snapword_dict.db.bin by preserving every existing Kaikki+Tatoeba row
and inserting missing English headwords from:
  1) Curated static glosses (tools/static_missing_en_tr.json)
  2) WikDict en-tr SQLite (CC-BY-SA 4.0)

Uses INSERT OR IGNORE so existing curated entries, IPA, examples, and Turkish rankings stay intact.
"""

from __future__ import annotations

import argparse
import gzip
import json
import re
import sqlite3
import tempfile
from pathlib import Path

POS_MAP = {
    "noun": "isim",
    "proper_noun": "özel isim",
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
    "det": "belirteç",
    "determiner": "belirteç",
    "art": "tanımlık",
    "article": "tanımlık",
    "num": "sayı",
    "numeral": "sayı",
    "particle": "edat",
    "contraction": "kısaltma",
    "abbrev": "kısaltma",
}

LEXENTRY_POS_RE = re.compile(r"__([A-Za-z]+)__")
HEADWORD_RE = re.compile(r"^[A-Za-z][A-Za-z\s'\-./]{0,40}[A-Za-z0-9.]?$")


def fold_turkish(text: str) -> str:
    s = text.strip().replace("İ", "i").replace("I", "ı").lower().replace("\u0307", "")
    return (
        s.replace("ı", "i")
        .replace("ş", "s")
        .replace("ğ", "g")
        .replace("ç", "c")
        .replace("ö", "o")
        .replace("ü", "u")
    )


def clean_wikdict_gloss(raw: str) -> str:
    parts: list[str] = []
    for piece in raw.split("|"):
        g = re.sub(r"\s+", " ", piece).strip(" ,;-")
        if not g or len(g) > 60:
            continue
        if g.lower() not in {p.lower() for p in parts}:
            parts.append(g)
        if len(parts) >= 4:
            break
    return ", ".join(parts)


def main() -> int:
    import sys
    print(
        "[DEPRECATED] tools/patch_dictionary.py targets the old v3 dictionary schema and must not be run on v4. "
        "Update CSV files under tools/dictionary/ and run tools/dictionary/dict_upgrade.py --base tools/dictionary/base_v3.db.bin instead.",
        file=sys.stderr,
    )
    return 1
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-db", default="app/src/main/assets/snapword_dict.db.bin")
    parser.add_argument("--wikdict", required=True, help="Path to WikDict en-tr.sqlite3 (CC-BY-SA 4.0)")
    parser.add_argument("--static-json", default="tools/static_missing_en_tr.json")
    parser.add_argument("--out", default="app/src/main/assets/snapword_dict.db.bin")
    args = parser.parse_args()

    base_path = Path(args.base_db)
    raw_bytes = base_path.read_bytes()
    if raw_bytes[:2] == b"\x1f\x8b":
        raw_bytes = gzip.decompress(raw_bytes)

    with tempfile.NamedTemporaryFile(suffix=".db", delete=False) as tmp:
        tmp_path = Path(tmp.name)
        tmp.write(raw_bytes)

    try:
        con = sqlite3.connect(str(tmp_path))
        cur = con.cursor()
        before_entries = cur.execute("SELECT COUNT(*) FROM entries").fetchone()[0]

        static_added = 0
        static_path = Path(args.static_json)
        if static_path.exists():
            data = json.loads(static_path.read_text(encoding="utf-8"))
            for item in data.get("entries", []):
                word = item["word"].strip()
                word_lower = word.lower()
                pos = item.get("pos", "").strip()
                turkish = item["turkish"].strip()
                cur.execute(
                    """
                    INSERT OR IGNORE INTO entries (word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms)
                    VALUES (?, ?, '', ?, ?, '', '', '', '')
                    """,
                    (word_lower, word, pos, turkish),
                )
                if cur.rowcount > 0:
                    static_added += 1
                    first_gloss = turkish.split(",")[0].strip()
                    if first_gloss:
                        cur.execute(
                            "INSERT OR IGNORE INTO tr_index (tr_fold, word_lower) VALUES (?, ?)",
                            (fold_turkish(first_gloss), word_lower),
                        )
                for form in item.get("lemmas", []):
                    cur.execute(
                        "INSERT OR IGNORE INTO lemmas (form_lower, lemma_lower) VALUES (?, ?)",
                        (form.strip().lower(), word_lower),
                    )

        # Build best POS + combined Turkish glosses from WikDict en-tr
        wd = sqlite3.connect(args.wikdict)
        try:
            has_lex = {
                r[0].strip().lower()
                for r in wd.execute(
                    "SELECT written_rep FROM translation WHERE lexentry IS NOT NULL AND written_rep IS NOT NULL"
                )
            }
            pos_by_word: dict[str, str] = {}
            for lexentry, written_rep in wd.execute(
                """
                SELECT lexentry, written_rep
                FROM translation
                WHERE written_rep IS NOT NULL AND lexentry IS NOT NULL
                ORDER BY written_rep, is_good DESC, score DESC, importance DESC
                """
            ):
                w = written_rep.strip()
                wl = w.lower()
                if not w or wl.startswith("-") or wl.endswith("-") or not HEADWORD_RE.match(w):
                    continue
                if wl not in pos_by_word:
                    m = LEXENTRY_POS_RE.search(lexentry)
                    if m:
                        mapped = POS_MAP.get(m.group(1).lower(), "")
                        if mapped:
                            pos_by_word[wl] = mapped

            extra_glosses_by_word: dict[str, list[str]] = {}
            for written_rep, trans_list in wd.execute(
                """
                SELECT written_rep, trans_list
                FROM translation
                WHERE written_rep IS NOT NULL AND trans_list IS NOT NULL
                  AND lexentry IS NOT NULL
                  AND (is_good = 1 OR score >= 10)
                ORDER BY written_rep, is_good DESC, score DESC, importance DESC
                """
            ):
                w = written_rep.strip()
                wl = w.lower()
                if not w or wl.startswith("-") or wl.endswith("-") or not HEADWORD_RE.match(w):
                    continue
                bucket = extra_glosses_by_word.setdefault(wl, [])
                if len(bucket) >= 4:
                    continue
                for g in clean_wikdict_gloss(trans_list).split(", "):
                    if g and g.lower() not in {x.lower() for x in bucket}:
                        bucket.append(g)
                    if len(bucket) >= 4:
                        break

            wd_added = 0
            for written_rep, trans_list, max_score in wd.execute(
                "SELECT written_rep, trans_list, COALESCE(max_score, 0) FROM simple_translation ORDER BY rel_importance DESC, max_score DESC"
            ):
                w = (written_rep or "").strip()
                wl = w.lower()
                if not w or wl not in has_lex or wl.startswith("-") or wl.endswith("-") or not HEADWORD_RE.match(w):
                    continue
                gloss_list: list[str] = []
                for g in clean_wikdict_gloss(trans_list or "").split(", "):
                    if g and g.lower() not in {x.lower() for x in gloss_list}:
                        gloss_list.append(g)
                    if len(gloss_list) >= 4:
                        break
                for g in extra_glosses_by_word.get(wl, []):
                    if g and g.lower() not in {x.lower() for x in gloss_list}:
                        gloss_list.append(g)
                    if len(gloss_list) >= 4:
                        break
                if not gloss_list:
                    continue
                turkish = ", ".join(gloss_list)
                pos = pos_by_word.get(wl, "")
                cur.execute(
                    """
                    INSERT OR IGNORE INTO entries (word_lower, word, ipa, pos, turkish, example_en, example_tr, synonyms, antonyms)
                    VALUES (?, ?, '', ?, ?, '', '', '', '')
                    """,
                    (wl, w, pos, turkish),
                )
                if cur.rowcount > 0:
                    wd_added += 1
                    if max_score >= 10:
                        first_gloss = turkish.split(",")[0].strip()
                        if first_gloss:
                            cur.execute(
                                "INSERT OR IGNORE INTO tr_index (tr_fold, word_lower) VALUES (?, ?)",
                                (fold_turkish(first_gloss), wl),
                            )
        finally:
            wd.close()

        entry_count = cur.execute("SELECT COUNT(*) FROM entries").fetchone()[0]
        lemma_count = cur.execute("SELECT COUNT(*) FROM lemmas").fetchone()[0]
        tr_index_count = cur.execute("SELECT COUNT(*) FROM tr_index").fetchone()[0]
        example_count = cur.execute("SELECT COUNT(*) FROM entries WHERE example_en != ''").fetchone()[0]
        bi_count = cur.execute(
            "SELECT COUNT(*) FROM entries WHERE example_en != '' AND example_tr != ''"
        ).fetchone()[0]

        meta_updates = {
            "version": "2026.12.3",
            "entry_count": str(entry_count),
            "lemma_count": str(lemma_count),
            "tr_index_count": str(tr_index_count),
            "example_count": str(example_count),
            "bilingual_example_count": str(bi_count),
            "source": "Wiktionary (Kaikki.org, CC-BY-SA 4.0), WikDict (CC-BY-SA 4.0) & Tatoeba (CC-BY 2.0)",
        }
        for k, v in meta_updates.items():
            cur.execute("INSERT OR REPLACE INTO meta (k, v) VALUES (?, ?)", (k, v))

        con.commit()
        con.execute("VACUUM")
        con.close()

        out_path = Path(args.out)
        with tmp_path.open("rb") as src, gzip.open(out_path, "wb", compresslevel=9) as dst:
            dst.write(src.read())

        size_mb = out_path.stat().st_size / (1024 * 1024)
        print(
            f"[patch] entries: {before_entries} -> {entry_count} "
            f"(+{static_added} static, +{wd_added} WikDict), "
            f"lemmas={lemma_count}, tr_index={tr_index_count}, size={size_mb:.2f} MB"
        )
    finally:
        tmp_path.unlink(missing_ok=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
