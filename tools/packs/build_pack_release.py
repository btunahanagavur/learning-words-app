#!/usr/bin/env python3
"""Builds unbundled .vocabolt v1 exam pack releases + signed index.json from tools/packs/*.csv."""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
import subprocess
import tempfile
from datetime import datetime, timezone
from pathlib import Path

OSYM_DISCLAIMER = "Bu paket ÖSYM tarafından hazırlanmamış veya onaylanmamıştır."
DEFAULT_BASE_URL = "https://github.com/btunahanagavur/vocabolt-packs/releases/latest/download"

PACK_DEFS = [
    {
        "id": "yds_ortak_cekirdek",
        "csv": "yds_ortak_cekirdek.csv",
        "file": "yds_ortak_cekirdek.vocabolt",
        "name": "YDS Ortak Çekirdek",
        "description": "YDS için başlangıç kelime ve deyim listesi (çıkmış soru değildir).",
        "examKey": "yds",
        "version": 1,
    },
    {
        "id": "yokdil_saglik",
        "csv": "yokdil_saglik.csv",
        "file": "yokdil_saglik.vocabolt",
        "name": "YÖKDİL Sağlık",
        "description": "Sağlık bilimleri odaklı başlangıç terim listesi (çıkmış soru değildir).",
        "examKey": "yokdil_saglik",
        "version": 1,
    },
    {
        "id": "yokdil_fen",
        "csv": "yokdil_fen.csv",
        "file": "yokdil_fen.vocabolt",
        "name": "YÖKDİL Fen",
        "description": "Fen bilimleri odaklı başlangıç terim listesi (çıkmış soru değildir).",
        "examKey": "yokdil_fen",
        "version": 1,
    },
    {
        "id": "yokdil_sosyal",
        "csv": "yokdil_sosyal.csv",
        "file": "yokdil_sosyal.vocabolt",
        "name": "YÖKDİL Sosyal",
        "description": "Sosyal bilimler için kısa başlangıç kelime listesi (çıkmış soru değildir).",
        "examKey": "yokdil_sosyal",
        "version": 1,
    },
]


def load_csv_words(path: Path) -> list[dict[str, str]]:
    words: list[dict[str, str]] = []
    with path.open("r", encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        for row in reader:
            w = (row.get("word") or "").strip()
            m = (row.get("turkish") or "").strip()
            if not w or not m:
                continue
            words.append(
                {
                    "word": w,
                    "meaning": m,
                    "example": (row.get("example") or "").strip(),
                    "exampleMeaning": (row.get("exampleMeaning") or "").strip(),
                }
            )
    return words


def sha256_hex(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def sign_ed25519(index_path: Path, private_key_path: Path, sig_out_path: Path) -> str:
    with tempfile.NamedTemporaryFile(delete=False) as tmp:
        raw_sig_path = Path(tmp.name)
    try:
        subprocess.run(
            [
                "openssl",
                "pkeyutl",
                "-sign",
                "-inkey",
                str(private_key_path),
                "-rawin",
                "-in",
                str(index_path),
                "-out",
                str(raw_sig_path),
            ],
            check=True,
        )
        sig_bytes = raw_sig_path.read_bytes()
        if len(sig_bytes) != 64:
            raise ValueError(f"Expected 64-byte Ed25519 signature, got {len(sig_bytes)}")
        sig_out_path.write_text(sig_bytes.hex() + "\n", encoding="utf-8")

        pub_der = subprocess.check_output(
            ["openssl", "pkey", "-in", str(private_key_path), "-pubout", "-outform", "DER"]
        )
        if len(pub_der) < 32:
            raise ValueError("Failed to extract Ed25519 public key bytes")
        return pub_der[-32:].hex()
    finally:
        raw_sig_path.unlink(missing_ok=True)


def main() -> int:
    parser = argparse.ArgumentParser(description="Build VocaBolt exam pack release assets")
    parser.add_argument("--out", required=True, help="Output directory for release assets")
    parser.add_argument("--base-url", default=DEFAULT_BASE_URL, help="Base download URL for Release assets")
    parser.add_argument("--exam-dates", help="Optional JSON file containing verified OSYM examDates array")
    parser.add_argument("--private-key", help="Optional Ed25519 private key PEM path to sign index.json")
    args = parser.parse_args()

    packs_dir = Path(__file__).resolve().parent
    out_dir = Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)
    base_url = args.base_url.rstrip("/")

    exam_dates: list[dict[str, str]] = []
    if args.exam_dates:
        exam_dates = json.loads(Path(args.exam_dates).read_text(encoding="utf-8"))

    catalog_packs: list[dict[str, object]] = []
    for pdef in PACK_DEFS:
        words = load_csv_words(packs_dir / pdef["csv"])
        payload = {
            "type": "pack",
            "version": 1,
            "name": pdef["name"],
            "srcLang": "en",
            "dstLang": "tr",
            "disclaimer": OSYM_DISCLAIMER,
            "words": words,
        }
        pack_bytes = (json.dumps(payload, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
        out_file = out_dir / pdef["file"]
        out_file.write_bytes(pack_bytes)
        digest = sha256_hex(pack_bytes)
        catalog_packs.append(
            {
                "id": pdef["id"],
                "name": pdef["name"],
                "description": pdef["description"],
                "wordCount": len(words),
                "version": pdef["version"],
                "sha256": digest,
                "url": f"{base_url}/{pdef['file']}",
                "disclaimer": OSYM_DISCLAIMER,
                "examKey": pdef["examKey"],
            }
        )
        print(f"[packs] wrote {out_file.name}: {len(words)} words, {len(pack_bytes)} bytes, sha256={digest[:12]}...")

    index = {
        "version": 1,
        "updatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%d"),
        "examDates": exam_dates,
        "packs": catalog_packs,
    }
    index_path = out_dir / "index.json"
    index_path.write_text(json.dumps(index, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"[packs] wrote {index_path.name} ({len(catalog_packs)} packs)")

    if args.private_key:
        sig_path = out_dir / "index.json.sig"
        pub_hex = sign_ed25519(index_path, Path(args.private_key), sig_path)
        print(f"[packs] signed {sig_path.name}")
        print(f"[packs] publicKeyHex (paste into PackCatalogClient.CATALOG_PUBLIC_KEY_HEX): {pub_hex}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
