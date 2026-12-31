#!/usr/bin/env python3
"""
Checks offline v4 dictionary coverage against tools/dictionary/sik_ingilizce.txt
and curated term CSVs using exact WordForms.candidates() rules from DictionaryQueries.kt.
Also runs v4 regression checks (aviation acronym removals, Turkish tr_index ranks,
multi-word/British forms, and proper-name negative checks).
"""

from __future__ import annotations

import argparse
import csv
import gzip
import re
import sqlite3
import sys
import tempfile
from pathlib import Path

DEFAULT_DB = "app/src/main/assets/snapword_dict.db.bin"
DEFAULT_FREQ = "tools/dictionary/sik_ingilizce.txt"
DEFAULT_TERMS = (
    "tools/dictionary/vocabolt_sik_kelimeler.csv",
    "tools/dictionary/vocabolt_sinav_kelimeleri.csv",
    "tools/dictionary/vocabolt_bilim_terimleri.csv",
    "tools/dictionary/vocabolt_alan_terimleri.csv",
)

REQUIRED_PROBES = (
    "involve", "involves", "require", "provide", "although",
    "cell membranes", "amino acids", "black holes", "cell's", "sulphate",
    "clothed", "gaping", "cats", "ate", "mild", "gate", "prey", "compound",
)

# Mirrors core/src/commonMain/kotlin/com/snapword/app/domain/WordForms.kt
IRREGULAR: dict[str, str] = dict(
    pair.split("=")
    for pair in (
        "mitochondria=mitochondrion bacteria=bacterium fungi=fungus nuclei=nucleus nucleoli=nucleolus algae=alga larvae=larva "
        "vertebrae=vertebra stimuli=stimulus alveoli=alveolus villi=villus cilia=cilium flagella=flagellum ova=ovum bronchi=bronchus "
        "stomata=stoma phyla=phylum genera=genus testes=testis data=datum criteria=criterion phenomena=phenomenon spectra=spectrum "
        "quanta=quantum media=medium radii=radius foci=focus indices=index matrices=matrix vertices=vertex appendices=appendix formulae=formula "
        "used=use children=child men=man women=woman people=person mice=mouse feet=foot teeth=tooth geese=goose oxen=ox "
        "leaves=leaf lives=life knives=knife wives=wife wolves=wolf shelves=shelf thieves=thief halves=half calves=calf loaves=loaf "
        "selves=self hooves=hoof scarves=scarf elves=elf "
        "better=good best=good worse=bad worst=bad"
    ).split()
)

NAME_LIKE = {
    "conner", "forrest", "webber", "oliver", "homer", "parker", "walker", "turner",
    "miller", "hunter", "potter", "tucker", "fischer", "becker", "spencer", "comer",
}

SPELLING = (
    ("haem", "hem"), ("sulph", "sulf"), ("oestr", "estr"), ("foet", "fet"), ("oesoph", "esoph"), ("leuco", "leuko"),
    ("aluminium", "aluminum"), ("colour", "color"), ("tumour", "tumor"), ("vapour", "vapor"), ("behaviour", "behavior"),
    ("fibre", "fiber"), ("litre", "liter"), ("metre", "meter"), ("centre", "center"), ("mollusc", "mollusk"), ("isation", "ization"),
)

ISE = (
    ("ised", "ize"), ("ising", "ize"), ("ises", "ize"), ("ise", "ize"),
    ("yse", "yze"), ("ysed", "yze"), ("ysing", "yze"),
)

TR_FOLD_MAP = str.maketrans("çğıöşüÇĞİÖŞÜıİâîûÂÎÛ", "cgiosucgiosuiiaiuaiu")


def fold_tr(s: str) -> str:
    return s.strip().translate(TR_FOLD_MAP).lower()


def _singular(w: str) -> list[str]:
    out: list[str] = []
    if w in IRREGULAR:
        out.append(IRREGULAR[w])
    if len(w) > 4 and w.endswith("ies"):
        out.append(w[:-3] + "y")
    if len(w) > 4 and w.endswith("yses"):
        out.append(w[:-2] + "is")
    if len(w) > 5 and (w.endswith("eses") or w.endswith("oses") or w.endswith("ases")):
        out.append(w[:-2] + "is")
    if len(w) > 4 and any(w.endswith(s) for s in ("sses", "shes", "ches", "xes", "zes", "oes")):
        out.append(w[:-2])
    if len(w) > 3 and w.endswith("s") and not w.endswith(("ss", "us", "is")):
        out.append(w[:-1])
    if len(w) > 4 and w.endswith("es"):
        out.append(w[:-2])
    if len(w) > 3 and (w.endswith("us") or w.endswith("is")):
        out.append(w[:-1])
    return out


def _prefers_bare(b: str) -> bool:
    if b.endswith("th") or len(b) < 3:
        return False
    if len(b) > 4 and b.endswith("er"):
        return True
    v1 = b[-1] in "aeiou"
    v2 = b[-2] in "aeiou"
    v3 = b[-3] in "aeiou"
    return (not v1) and ((not v2) or v3)


def _stems(w: str) -> list[str]:
    out: list[str] = list(_singular(w))

    def strip(suffix: str, min_len: int) -> None:
        if len(w) <= min_len or not w.endswith(suffix):
            return
        b = w[:-len(suffix)]
        if b[-1] == "i" and suffix != "ing":
            out.append(b[:-1] + "y")
        if len(b) >= 3 and b[-1] == b[-2]:
            if b[-1] in "lsfz" or len(b) == 3:
                out.append(b)
                out.append(b[:-1])
            else:
                out.append(b[:-1])
                out.append(b)
        elif _prefers_bare(b):
            out.append(b)
            out.append(b + "e")
        else:
            out.append(b + "e")
            out.append(b)

    strip("ed", 4)
    strip("ing", 5)
    strip("er", 4)
    strip("est", 5)
    if w in NAME_LIKE:
        out.clear()
    if len(w) == 5 and w.endswith("ying"):
        out.append(w[:-4] + "ie")
    if len(w) > 5 and w.endswith("ily"):
        out.append(w[:-3] + "y")
    if len(w) > 4 and w.endswith("ly"):
        out.append(w[:-2])
        out.append(w[:-1] + "e")
    if len(w) > 6 and w.endswith("ically"):
        out.append(w[:-4])
    return out


def word_form_candidates(raw: str) -> list[str]:
    w = re.sub(r"\s+", " ", raw.strip().lower().replace("\u2019", "'"))
    if len(w) < 3:
        return []
    out: dict[str, None] = {}
    base = w
    if base.endswith("'s"):
        base = base[:-2]
    elif base.endswith("'"):
        base = base[:-1]
    out[base] = None
    if " " in base:
        head, tail = base.rsplit(" ", 1)
        for s in _singular(tail):
            out[f"{head} {s}"] = None
        out[base.replace(" ", "-")] = None
    else:
        for s in _stems(base):
            out[s] = None
        if "-" in base:
            out[base.replace("-", " ")] = None
            out[base.replace("-", "")] = None
    for c in list(out.keys()):
        for a, b in ISE:
            if len(c) > 6 and c.endswith(a):
                out[c[:-len(a)] + b] = None
    for c in list(out.keys()):
        for a, b in SPELLING:
            if a in c:
                out[c.replace(a, b)] = None
            elif b in c:
                out[c.replace(b, a)] = None
    return [c for c in out.keys() if c != w and len(c) >= 2]


def open_dict_db(path: Path) -> tuple[dict[str, str], dict[str, str], dict[str, list[str]]]:
    raw = path.read_bytes()
    if raw[:2] == b"\x1f\x8b":
        raw = gzip.decompress(raw)
    with tempfile.NamedTemporaryFile(suffix=".db") as tmp:
        tmp.write(raw)
        tmp.flush()
        con = sqlite3.connect(tmp.name)
        try:
            entries = dict(con.execute("SELECT word_lower, turkish FROM entries"))
            lemmas = dict(con.execute("SELECT form_lower, lemma_lower FROM lemmas"))
            tr_index: dict[str, list[str]] = {}
            for tr_fold, word_lower in con.execute(
                "SELECT tr_fold, word_lower FROM tr_index ORDER BY tr_fold, rank"
            ):
                tr_index.setdefault(tr_fold, []).append(word_lower)
        finally:
            con.close()
    return entries, lemmas, tr_index


def lookup_word(word: str, entries: dict[str, str], lemmas: dict[str, str]) -> str | None:
    lower = word.strip().lower()
    if not lower:
        return None
    if lower in entries:
        return lower
    base = lemmas.get(lower)
    if base and base in entries:
        return base
    for cand in word_form_candidates(lower):
        if cand in entries:
            return cand
    return None


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", default=DEFAULT_DB)
    parser.add_argument("--freq", default=DEFAULT_FREQ)
    parser.add_argument("--terms", action="append", default=[])
    parser.add_argument("--missing-out", default="")
    parser.add_argument("--min-coverage", type=float, default=95.0)
    args = parser.parse_args()

    term_files = args.terms if args.terms else list(DEFAULT_TERMS)
    entries, lemmas, tr_index = open_dict_db(Path(args.db))
    print(f"[coverage] Loaded {len(entries)} entries, {len(lemmas)} lemmas, {len(tr_index)} tr keys from {args.db}")

    failed = False

    # 1. Frequency top-5,000 coverage (supports 1-col and 2-col files)
    freq_words: list[tuple[int, str]] = []
    with open(args.freq, encoding="utf-8") as fh:
        for line in fh:
            parts = line.strip().split()
            if not parts:
                continue
            w = parts[0].lower()
            if re.match(r"^[a-z]+$", w) and (len(w) > 1 or w in ("a", "i")):
                freq_words.append((len(freq_words) + 1, w))
            if len(freq_words) >= 10_000:
                break

    top5 = [item for item in freq_words if item[0] <= 5_000]
    top5_missing = [w for _, w in top5 if lookup_word(w, entries, lemmas) is None]
    top5_found = len(top5) - len(top5_missing)
    pct = (top5_found * 100.0 / len(top5)) if top5 else 0.0
    print(f"[coverage] Top-5,000 freq coverage: {top5_found}/{len(top5)} ({pct:.2f}%), missing={len(top5_missing)}")
    if pct < args.min_coverage:
        print(f"[FAIL] Top-5,000 coverage {pct:.2f}% < threshold {args.min_coverage:.2f}%", file=sys.stderr)
        failed = True

    if args.missing_out:
        out_path = Path(args.missing_out)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        with out_path.open("w", encoding="utf-8", newline="") as fh:
            writer = csv.writer(fh)
            writer.writerow(["rank", "word"])
            for r, w in freq_words:
                if lookup_word(w, entries, lemmas) is None:
                    writer.writerow([r, w])

    # 2. 100% coverage on curated science, field, and common term CSVs
    total_terms = 0
    missing_terms: list[str] = []
    for tf in term_files:
        p = Path(tf)
        if not p.exists():
            print(f"[FAIL] Missing terms CSV: {tf}", file=sys.stderr)
            failed = True
            continue
        with p.open(encoding="utf-8-sig", newline="") as fh:
            for row in csv.DictReader(fh):
                term = (row.get("word") or "").strip()
                if not term:
                    continue
                total_terms += 1
                if lookup_word(term, entries, lemmas) is None:
                    missing_terms.append(f"{p.name}:{term}")
    print(f"[coverage] Curated term CSVs: {total_terms - len(missing_terms)}/{total_terms} found")
    if missing_terms:
        print(f"[FAIL] Missing curated terms ({len(missing_terms)}): {missing_terms[:20]}", file=sys.stderr)
        failed = True

    # 3. v4 regression checks (acronyms, forms, Turkish index, proper-name negatives)
    expected_maps = {
        "cats": "cat",
        "ate": "eat",
        "cell membranes": "cell membrane",
        "amino acids": "amino acid",
        "black holes": "black hole",
        "cell's": "cell",
        "sulphate": "sulfate",
        "clothed": "clothe",
        "gaping": "gape",
        "involves": "involve",
    }
    for query, exp in expected_maps.items():
        got = lookup_word(query, entries, lemmas)
        if got != exp:
            print(f"[FAIL] Lookup '{query}' -> {got!r} (expected {exp!r})", file=sys.stderr)
            failed = True

    for probe in REQUIRED_PROBES:
        if lookup_word(probe, entries, lemmas) is None:
            print(f"[FAIL] Missing required probe: {probe}", file=sys.stderr)
            failed = True

    if "hafif" not in entries.get("mild", "") or "missile" in entries.get("mild", "").lower():
        print(f"[FAIL] Bad 'mild' meaning: {entries.get('mild')!r}", file=sys.stderr)
        failed = True
    if "kapı" not in entries.get("gate", "") or "aviation" in entries.get("gate", "").lower():
        print(f"[FAIL] Bad 'gate' meaning: {entries.get('gate')!r}", file=sys.stderr)
        failed = True
    if "av" not in entries.get("prey", "") or entries.get("prey", "").strip() == "baraj":
        print(f"[FAIL] Bad 'prey' meaning: {entries.get('prey')!r}", file=sys.stderr)
        failed = True
    if "bileşik" not in entries.get("compound", ""):
        print(f"[FAIL] Bad 'compound' meaning: {entries.get('compound')!r}", file=sys.stderr)
        failed = True

    for tr_q, exp_en in (("ev", "home"), ("koşmak", "run"), ("kosmak", "run")):
        top = (tr_index.get(fold_tr(tr_q)) or [None])[0]
        if top != exp_en:
            print(f"[FAIL] Turkish top-1 '{tr_q}' -> {top!r} (expected {exp_en!r})", file=sys.stderr)
            failed = True

    for name in ("conner", "forrest", "webber", "oliver"):
        cands = [c for c in word_form_candidates(name) if c in entries]
        if cands:
            print(f"[FAIL] Proper name '{name}' unexpectedly matched stems: {cands}", file=sys.stderr)
            failed = True

    if not failed:
        print("[coverage] All v4 dictionary coverage and regression checks PASSED.")
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
