#!/usr/bin/env python3
"""
Checks offline dictionary coverage against hermitdave/FrequencyWords en_50k.txt
using the exact lookup rules from DictionaryQueries.kt (entries -> lemmas -> candidateStems).

Source frequency list: https://github.com/hermitdave/FrequencyWords (MIT / CC-BY-SA-4.0)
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

REQUIRED_PROBES = ("involve", "involves", "require", "provide", "although")

# Minimal, transparent set of non-lexicon tokens occurring in OpenSubtitles en_50k.txt
# (first/last names, cities, contraction fragments, OCR artifacts, pure vocalizations).
PROPER_AND_NON_LEXICON_TOKENS = {
    # Contraction fragments from subtitle tokenization
    "don", "didn", "doesn", "isn", "wasn", "wouldn", "couldn", "shouldn", "hasn", "hadn",
    "ain", "mustn", "aren", "weren", "haven", "won", "ll", "ve", "re", "nt",
    # Non-word vocalizations / subtitle OCR artifacts
    "ls", "ln", "ii", "iike", "aii", "chffffff", "le", "von", "del", "bo", "mo", "li",
    "um", "mmm", "aah", "ahh", "ohh", "uhh", "erm", "hm", "hmm",
    # Proper names & places appearing in top 5,000 subtitles
    "adrian", "alex", "alicia", "allen", "allison", "amanda", "amy", "anderson", "andrew",
    "andy", "anne", "antonio", "arthur", "ashley", "bailey", "barney", "barry", "ben",
    "benny", "billy", "blake", "brandon", "brian", "bruce", "cameron", "carl", "carlos",
    "carrie", "carson", "casey", "catherine", "chan", "charlie", "chris", "claire", "colin",
    "connie", "connor", "craig", "curtis", "dan", "dana", "danny", "dave", "davis", "diana",
    "diego", "donald", "doug", "duncan", "dylan", "eddie", "edward", "elena", "eli", "elliot",
    "ethan", "evan", "felix", "francisco", "franklin", "freddy", "gary", "gibbs", "gina",
    "gordon", "graham", "greg", "gus", "hannah", "harold", "harry", "harvey", "hollywood",
    "holmes", "howard", "ivan", "jackie", "jackson", "jake", "jamie", "jane", "jeff",
    "jenny", "jeremy", "jerry", "jesse", "jim", "jimmy", "joe", "johnny", "johnson", "jon",
    "jonathan", "josh", "juan", "judy", "julia", "julie", "justin", "kang", "karl", "keith",
    "kelly", "kenny", "kevin", "kong", "kurt", "kyle", "larry", "lauren", "lawrence", "leslie",
    "lewis", "liam", "lincoln", "linda", "lloyd", "logan", "louise", "lucy", "malcolm", "marco",
    "marcus", "mario", "marshall", "martin", "marty", "matt", "mitchell", "morgan", "murphy",
    "natalie", "nate", "nathan", "neil", "nelson", "nicole", "nina", "nora", "oliver", "owen",
    "paige", "patrick", "paul", "pete", "phil", "philip", "pierre", "quinn", "ralph",
    "raymond", "rex", "richard", "rick", "ricky", "riley", "robert", "rosa", "roy", "russell",
    "ryan", "scott", "sebastian", "shane", "shawn", "simon", "singh", "spencer", "stan",
    "stanley", "steve", "steven", "stuart", "tara", "ted", "terry", "tim", "tina", "toby",
    "todd", "tommy", "tony", "tracy", "travis", "trevor", "tyler", "vegas", "victor",
    "victoria", "vince", "vincent", "walt", "walter", "watson", "wayne", "william", "williams",
    "yang", "york",
}


def candidate_stems(lower: str) -> list[str]:
    if " " in lower or len(lower) < 4:
        return []
    stems: list[str] = []
    if lower.endswith("ies") and len(lower) > 4:
        stems.append(lower[:-3] + "y")
    if lower.endswith("es") and len(lower) > 4:
        stems.append(lower[:-2])
    if lower.endswith("s") and not lower.endswith("ss"):
        stems.append(lower[:-1])
    if lower.endswith("ied") and len(lower) > 4:
        stems.append(lower[:-3] + "y")
    if lower.endswith("ed") and len(lower) > 4:
        base = lower[:-2]
        stems.append(base)
        stems.append(base + "e")
        if len(base) >= 3 and base[-1] == base[-2]:
            stems.append(base[:-1])
    if lower.endswith("ing") and len(lower) > 5:
        base = lower[:-3]
        stems.append(base)
        stems.append(base + "e")
        if len(base) >= 3 and base[-1] == base[-2]:
            stems.append(base[:-1])
    if lower.endswith("er") and len(lower) > 4:
        stems.append(lower[:-2])
    if lower.endswith("est") and len(lower) > 5:
        stems.append(lower[:-3])
    if lower.endswith("ly") and len(lower) > 4:
        stems.append(lower[:-2])
    return stems


def open_dict_db(path: Path) -> tuple[set[str], dict[str, str]]:
    raw = path.read_bytes()
    if raw[:2] == b"\x1f\x8b":
        raw = gzip.decompress(raw)
    with tempfile.NamedTemporaryFile(suffix=".db") as tmp:
        tmp.write(raw)
        tmp.flush()
        con = sqlite3.connect(tmp.name)
        try:
            entries = {r[0] for r in con.execute("SELECT word_lower FROM entries")}
            lemmas = dict(con.execute("SELECT form_lower, lemma_lower FROM lemmas"))
        finally:
            con.close()
    return entries, lemmas


def lookup_exists(word: str, entries: set[str], lemmas: dict[str, str]) -> bool:
    lower = word.strip().lower()
    if not lower:
        return False
    if lower in entries:
        return True
    base = lemmas.get(lower)
    if base and base in entries:
        return True
    return any(stem in entries for stem in candidate_stems(lower))


def is_checked_lexicon_token(word: str) -> bool:
    if not re.match(r"^[a-z]+$", word):
        return False
    if len(word) == 1 and word not in ("a", "i"):
        return False
    if word in PROPER_AND_NON_LEXICON_TOKENS:
        return False
    return True


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", default="app/src/main/assets/snapword_dict.db.bin")
    parser.add_argument("--freq", required=True, help="Path to hermitdave/FrequencyWords en_50k.txt")
    parser.add_argument("--missing-out", default="", help="Optional CSV output path for unfound top-10,000 words")
    parser.add_argument("--min-coverage", type=float, default=98.0)
    args = parser.parse_args()

    entries, lemmas = open_dict_db(Path(args.db))
    print(f"[coverage] Loaded {len(entries)} entries, {len(lemmas)} lemmas from {args.db}")

    freq_rows: list[tuple[int, str, int]] = []
    with open(args.freq, encoding="utf-8") as fh:
        for line in fh:
            parts = line.strip().split()
            if len(parts) < 2:
                continue
            freq_rows.append((len(freq_rows) + 1, parts[0].lower(), int(parts[1])))
            if len(freq_rows) >= 10_000:
                break

    missing_10k: list[tuple[int, str, int]] = []
    top5_total = 0
    top5_found = 0
    top5_missing: list[str] = []

    for rank, word, count in freq_rows:
        if not is_checked_lexicon_token(word):
            continue
        ok = lookup_exists(word, entries, lemmas)
        if not ok:
            missing_10k.append((rank, word, count))
        if rank <= 5_000:
            top5_total += 1
            if ok:
                top5_found += 1
            else:
                top5_missing.append(word)

    if args.missing_out:
        out_path = Path(args.missing_out)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        with out_path.open("w", encoding="utf-8", newline="") as fh:
            writer = csv.writer(fh)
            writer.writerow(["rank", "word", "frequency"])
            writer.writerows(missing_10k)
        print(f"[coverage] Wrote {len(missing_10k)} missing top-10k rows -> {out_path}")

    pct = (top5_found * 100.0 / top5_total) if top5_total else 0.0
    print(f"[coverage] Top-5,000 lexicon coverage: {top5_found}/{top5_total} ({pct:.2f}%), missing={len(top5_missing)}")
    if top5_missing:
        print(f"[coverage] Sample top-5k missing: {top5_missing[:40]}")

    probe_failures = [p for p in REQUIRED_PROBES if not lookup_exists(p, entries, lemmas)]
    for p in REQUIRED_PROBES:
        status = "OK" if p not in probe_failures else "MISSING"
        print(f"[probe] {p}: {status}")

    failed = False
    if pct < args.min_coverage:
        print(f"[FAIL] Top-5,000 coverage {pct:.2f}% is below threshold {args.min_coverage:.2f}%", file=sys.stderr)
        failed = True
    if probe_failures:
        print(f"[FAIL] Missing required probes: {probe_failures}", file=sys.stderr)
        failed = True
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
