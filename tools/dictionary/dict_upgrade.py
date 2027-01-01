#!/usr/bin/env python3
"""VocaBolt sözlüğünü temizler ve genişletir. Aynı girdiden her zaman aynı sonucu üretir.

  python3 dict_upgrade.py --base base_v3.db.bin --out snapword_dict.db.bin --version 2027.1.1 \
      --terms vocabolt_sik_kelimeler.csv --terms vocabolt_sinav_kelimeleri.csv --terms vocabolt_bilim_terimleri.csv --terms vocabolt_alan_terimleri.csv \\
      --fixes boltfolio_duzeltmeler.csv --links vocabolt_turk_baglari.csv --freq sik_ingilizce.txt

1. Yalnızca İngilizce açılımı olan kısaltmaları ve kaba anlamları temizler.
2. Terimleri ekler. Var olan kelimeye anlam eklerken alanı parantez içinde yazar.
3. tr_links ve word_fields tablolarını kurar, tr_index'i bire çok hâle getirir.
"""
import argparse, csv, gzip, os, re, sqlite3, sys, tempfile

VULGAR = {"taşak", "taşaklar", "sik", "sikim", "sikmek", "yarak", "amcık", "am", "göt", "göt deliği", "götveren", "orospu", "orospu çocuğu",
          "kaltak", "siktir", "siktir git", "ibne", "puşt", "piç", "piçler", "sürtük", "fahişe", "amına koymak",
          "amına koyayım"}
# Tek başına normal anlamı da olan sözcükler: yalnızca yanında kaba bir anlam varsa silinir ("manage = becermek" kalır)
VULGAR_MAYBE = {"düzmek", "becermek", "kancık", "aşüfte", "koymak", "yollu", "orta malı", "kahpe", "deneme", "kobra", "sık"}
ROOT = VULGAR - VULGAR_MAYBE
OVERRIDE = {"bastard": "evlilik dışı çocuk, piç kurusu (kaba söz)", "bitch": "dişi köpek, kaba bir hakaret sözü", "dick": "erkeklik organı (kaba söz)", "slut": "ağır bir hakaret sözü",
            "fag": "sigara (İngiltere), ağır bir hakaret sözü", "faggot": "çalı çırpı demeti, ağır bir hakaret sözü", "fuck": "(çok kaba söz)", "whore": "hayat kadını (kaba söz)",
            "gay": "eşcinsel", "transplant": "organ nakli, nakletmek"}
VULGAR_OK = {("prostitute", "fahişe")}
# Bilinen yanlış veya çok yanıltıcı anlamlar: kelime -> silinecek anlamlar
WRONG = {"prey": ["baraj"], "compound": ["karışım", "mahlut"], "polarity": ["göbek"], "sublimation": ["yüceltme"], "stress": ["sıkıntıfeşer"],
         "budding": ["gelerek"], "autotroph": ["yapımcı"], "extradition": ["sevkiyat"], "inert": ["uyuz"], "endosperm": ["albumin"],
         "heat capacity": ["isi kapasitesi"], "specific heat": ["ısınma ısısı"], "cellular respiration": ["aerobik solunum", "oksijenli solunum"]}
# Yeni anlam, var olan genel anlamın arkasına yazılır; diğer bilim terimlerinde öne geçer
APPEND = {"host", "valve", "bond", "conductor", "mole", "yield", "fuse", "induction", "substrate", "niche", "reduction", "bladder", "extinction",
          "synthesis", "saturated", "inheritance", "resonance", "inert", "gravity", "aromatic", "predation", "lattice"}
FRONT = {"conviction", "embezzlement", "injunction", "insolvency", "penalty", "sue", "felony", "homicide", "manufacturing", "epilepsy", "dehydration",
         "injury", "hereditary", "benign", "pediatrics", "cataract", "general practitioner", "swelling", "ball bearing", "nozzle", "extradition"}
# Yanlış kısaltma kaydı yüzünden gölgede kalmış veya eksik çekimler
LEMMAS = {"ate": "eat", "stars": "star", "cats": "cat", "fans": "fan", "arts": "art", "fits": "fit", "raids": "raid", "pans": "pan", "caps": "cap", "clips": "clip",
          "seas": "sea", "cabs": "cab", "mats": "mat", "cams": "cam", "rigs": "rig", "acids": "acid", "aims": "aim", "ads": "ad", "saws": "saw", "combs": "comb",
          "egos": "ego", "tops": "top", "pals": "pal", "underwent": "undergo", "children": "child"}
STOP = {"of", "and", "the", "for", "in", "to", "on", "a", "an", "with", "by", "or"}


def fold(s):  # SearchFold.fold ile aynı
    s = s.replace("I", "ı").replace("İ", "i").lower().replace("\u0307", "")
    return s.translate(str.maketrans("ışğçöü", "isgcou"))


def senses(text):
    out, depth, cur = [], 0, ""
    for ch in text:
        depth = depth + 1 if ch == "(" else max(0, depth - 1) if ch == ")" else depth
        if ch in ",;" and depth == 0:
            out.append(cur.strip()); cur = ""
        else:
            cur += ch
    return [s for s in out + [cur.strip()] if s]


def is_expansion(word, sense):
    """aaai -> 'American Aviation Access Initiative' gibi, Türkçe bilgi taşımayan açılım."""
    if "kavramının" in sense: return False  # "X kavramının kısaltması" işe yarar, kalsın
    if " " in word or len(word) > 9 or re.search("[çğışöüÇĞİŞÖÜ]", sense): return False
    parts = [p for p in re.split(r"[\s\-/'’.]+", sense.rstrip(")")) if p and p.lower() not in STOP]
    if len(parts) < 2 or not all(p[0].isalpha() and p[0].isupper() for p in parts): return False
    initials, w = "".join(p[0] for p in parts).lower(), re.sub("[^a-z]", "", word)
    return len(w) >= 2 and w[0] == initials[0] and sum(c in initials for c in w) >= len(w) * 0.6


def clean(word, text):
    if word in OVERRIDE: return OVERRIDE[word]
    items = senses(text)
    rude = any(s.lower() in ROOT for s in items)
    out = []
    for s in items:
        if is_expansion(word, s): continue
        if s == "Bir kız adı" and len(items) > 1: continue
        if (s.lower() in VULGAR or rude and s.lower() in VULGAR_MAYBE) and (word, s.lower()) not in VULGAR_OK: continue
        if s in WRONG.get(word, []): continue
        if s and s not in out: out.append(s)
    if not out and rude: return "(kaba söz)"
    return ", ".join(out)


def main():
    ap = argparse.ArgumentParser()
    for a in ("base", "out", "version", "links"): ap.add_argument("--" + a, required=True)
    ap.add_argument("--terms", action="append", default=[])
    ap.add_argument("--fixes", action="append", default=[], help="Elle yazılan temel anlamlar (word,turkish)")
    ap.add_argument("--freq", help="İsteğe bağlı: en sık kullanılan İngilizce sözcükler, satır başına bir tane")
    a = ap.parse_args()
    if os.path.abspath(a.base) == os.path.abspath(a.out): sys.exit("--out, --base'den farklı olmalı")
    raw = open(a.base, "rb").read()
    raw = gzip.decompress(raw) if raw[:2] == b"\x1f\x8b" else raw
    tmp = os.path.join(tempfile.mkdtemp(), "d.db"); open(tmp, "wb").write(raw)
    db = sqlite3.connect(tmp); one = lambda q, *p: (db.execute(q, p).fetchone() or [None])[0]
    if one("SELECT v FROM meta WHERE k='version'") == a.version: sys.exit("Bu sürüm zaten yükseltilmiş")

    removed = changed = added = extended = 0
    for w, tr in db.execute("SELECT word_lower, turkish FROM entries").fetchall():
        new = clean(w, tr)
        if not new: db.execute("DELETE FROM entries WHERE word_lower=?", (w,)); removed += 1
        elif senses(new) != senses(tr): db.execute("UPDATE entries SET turkish=? WHERE word_lower=?", (new, w)); changed += 1

    norm = lambda s: re.sub("[^a-z]", "", fold(s.replace("â", "a").replace("î", "i").replace("û", "u")))
    for path in a.terms:
        for r in csv.DictReader(open(path, encoding="utf-8-sig", newline="")):
            word, tr, field, key = r["word"].strip(), r["turkish"].strip(), r["field"].strip(), r["word"].strip().lower()
            old = one("SELECT turkish FROM entries WHERE word_lower=?", key)
            if old is None:
                db.execute("INSERT INTO entries(word_lower, word, turkish) VALUES(?,?,?)", (key, word, tr)); added += 1; continue
            have = {norm(s) for s in senses(old)}
            if any(norm(s) in have for s in senses(tr)): continue
            if field == "genel": db.execute("UPDATE entries SET turkish=? WHERE word_lower=?", (f"{tr}, {old}", key)); extended += 1; continue
            science = "bilim" in os.path.basename(path)
            front = key in FRONT or science and key not in APPEND
            db.execute("UPDATE entries SET turkish=? WHERE word_lower=?", (f"{tr}, {old}" if front else f"{old}, {tr} ({field})", key)); extended += 1

    db.execute("DELETE FROM lemmas WHERE lemma_lower NOT IN (SELECT word_lower FROM entries)")
    # Elle yazılan temel anlamlar: otomatik verideki ilk üç anlamın yerine geçer, sonrakiler arkada kalır
    for path in a.fixes:
        for r in csv.DictReader(open(path, encoding="utf-8-sig", newline="")):
            key, tr = r["word"].strip().lower(), r["turkish"].strip()
            row = db.execute("SELECT turkish FROM entries WHERE word_lower=?", (key,)).fetchone()
            if row is None: sys.exit(f"Düzeltme sözlükte yok: {key}")
            new = senses(tr); known = {fold(re.sub(r" \(.*?\)", "", s)) for s in new}
            rest = [s for s in senses(row[0])[3:] if fold(s) not in known]
            db.execute("UPDATE entries SET turkish=? WHERE word_lower=?", (", ".join((new + rest)[:6]), key))
    for form, lemma in LEMMAS.items(): db.execute("INSERT OR IGNORE INTO lemmas VALUES(?,?)", (form, lemma))
    db.execute("CREATE TABLE tr_links (word_lower TEXT PRIMARY KEY, kind TEXT NOT NULL, lookalike TEXT NOT NULL, real_meaning TEXT NOT NULL, use_instead TEXT NOT NULL) WITHOUT ROWID")
    db.executemany("INSERT INTO tr_links VALUES(?,?,?,?,?)", [(r["word"].lower(), r["kind"], r["turkish_lookalike"], r["real_meaning"], r["use_instead"])
                   for r in csv.DictReader(open(a.links, encoding="utf-8-sig", newline=""))])

    # Rozet, etiket ve hikâye için alan bilgisi. Bir kelime birden çok alanda olabilir.
    db.execute("CREATE TABLE word_fields (word_lower TEXT NOT NULL, field TEXT NOT NULL, PRIMARY KEY (word_lower, field)) WITHOUT ROWID")
    for path in a.terms:
        db.executemany("INSERT OR IGNORE INTO word_fields SELECT ?, ? WHERE ? <> 'genel'",
                       [(r["word"].strip().lower(), r["field"].strip(), r["field"].strip()) for r in csv.DictReader(open(path, encoding="utf-8-sig", newline=""))])

    # Kelime düellosu havuzu: 1 kolay, 2 orta, 3 zor. Anlamlar elle yazılmış listelerden gelir.
    db.execute("CREATE TABLE duel_words (word_lower TEXT PRIMARY KEY, word TEXT NOT NULL, meaning TEXT NOT NULL, level INTEGER NOT NULL) WITHOUT ROWID")
    for path in a.terms:
        db.executemany("INSERT OR IGNORE INTO duel_words VALUES(?,?,?,?)",
                       [(r["word"].strip().lower(), r["word"].strip(), r["turkish"].strip(), int(r["duel_level"]))
                        for r in csv.DictReader(open(path, encoding="utf-8-sig", newline="")) if r.get("duel_level", "0") not in ("", "0")])

    # Bire çok indeks, rank 0 en iyi karşılıktır.
    best = dict(db.execute("SELECT tr_fold, word_lower FROM tr_index").fetchall())
    pairs = {}
    for w, tr in db.execute("SELECT word_lower, turkish FROM entries"):
        for pos, s in enumerate(senses(tr)):
            f = fold(re.sub(r"\s*\([^)]*\)", "", s)).strip()
            if f and len(f) <= 40 and s != "Bir kız adı": pairs[(f, w)] = min(pairs.get((f, w), 99), pos + 1)
    # Aynı Türkçe sözcüğün karşılıkları: önce anlamın sırası, sonra İngilizcede ne kadar sık geçtiği.
    order = {l.split()[0]: i for i, l in enumerate(open(a.freq, encoding="utf-8", errors="ignore")) if l.split()} if a.freq else {}
    groups = {}
    for (f, w), pos in pairs.items(): groups.setdefault(f, []).append((min(pos, 4) * 1000 + order.get(w, 30000) + (0 if best.get(f) == w else 2000), w))
    pairs = {(f, w): i for f, l in groups.items() for i, (_, w) in enumerate(sorted(l)[:8])}
    db.execute("DROP TABLE tr_index")
    db.execute("CREATE TABLE tr_index (tr_fold TEXT NOT NULL, rank INTEGER NOT NULL, word_lower TEXT NOT NULL, PRIMARY KEY (tr_fold, rank, word_lower)) WITHOUT ROWID")
    db.executemany("INSERT INTO tr_index VALUES(?,?,?)", sorted((f, r, w) for (f, w), r in pairs.items()))
    for k, v in (("version", a.version), ("entry_count", one("SELECT COUNT(*) FROM entries")), ("lemma_count", one("SELECT COUNT(*) FROM lemmas")),
                 ("tr_index_count", one("SELECT COUNT(DISTINCT tr_fold) FROM tr_index")), ("example_count", one("SELECT COUNT(*) FROM entries WHERE example_en<>''")),
                 ("bilingual_example_count", one("SELECT COUNT(*) FROM entries WHERE example_en<>'' AND example_tr<>''"))):
        db.execute("INSERT OR REPLACE INTO meta(k, v) VALUES(?,?)", (k, str(v)))
    db.commit(); db.execute("VACUUM"); assert one("PRAGMA integrity_check") == "ok"
    print(f"silinen {removed}, düzeltilen {changed}, eklenen {added}, anlamı genişleyen {extended}, toplam {one('SELECT COUNT(*) FROM entries')}")
    db.close(); data = open(tmp, "rb").read()
    with open(a.out, "wb") as f: f.write(gzip.compress(data, 9, mtime=0) if a.out.endswith(".bin") else data)
    print(f"boyut: {len(data)/1e6:.1f} MB, sıkıştırılmış {os.path.getsize(a.out)/1e6:.2f} MB")


if __name__ == "__main__": main()
