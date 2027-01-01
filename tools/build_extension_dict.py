#!/usr/bin/env python3
"""Uygulama sözlüğünden chrome-extension/dict.json.gz dosyasını üretir. Sözlük değişince yeniden çalıştır."""
import gzip, json, sqlite3, tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def senses(text):
    out, depth, cur = [], 0, ""
    for ch in text:
        depth += (ch == "(") - (ch == ")")
        if ch == "," and depth <= 0:
            out.append(cur.strip()); cur = ""
        else:
            cur += ch
    return out + [cur.strip()]


def main():
    with tempfile.TemporaryDirectory() as tmp:
        raw = Path(tmp) / "dict.db"
        raw.write_bytes(gzip.decompress((ROOT / "app/src/main/assets/snapword_dict.db.bin").read_bytes()))
        db = sqlite3.connect(raw)
        entries = {}
        for key, word, ipa, tr, en, ex in db.execute("SELECT word_lower, word, ipa, turkish, example_en, example_tr FROM entries ORDER BY word_lower"):
            row = [word, ipa, ", ".join(senses(tr)[:6])]
            if en and ex and len(en) < 120:
                row += [en, ex]
            entries[key] = row
        lemmas = {f: l for f, l in db.execute("SELECT form_lower, lemma_lower FROM lemmas ORDER BY form_lower") if f not in entries}
        links = {w: [k, l, m] for w, k, l, m in db.execute("SELECT word_lower, kind, lookalike, real_meaning FROM tr_links ORDER BY word_lower")}
        db.close()
    data = json.dumps({"entries": entries, "lemmas": lemmas, "links": links}, ensure_ascii=False, separators=(",", ":")).encode()
    out = ROOT / "chrome-extension/dict.json.gz"
    out.write_bytes(gzip.compress(data, 9, mtime=0))
    print(f"{out.name}: {len(entries)} kelime, {out.stat().st_size} bayt")


if __name__ == "__main__":
    main()
