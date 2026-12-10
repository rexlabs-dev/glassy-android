#!/usr/bin/env python3
"""Builds app/src/main/assets/words.txt from a FrequencyWords checkout.

Usage: python3 -I scripts/build_wordlist.py /path/to/FrequencyWords
Source: https://github.com/hermitdave/FrequencyWords, commit 525f9b560de45753a5ea01069454e72e9aa541c6
(content CC BY-SA 4.0). The output is one word per line, most frequent first.
"""
import re
import sys
from pathlib import Path

PER_LANGUAGE = 30_000
MIN_COUNT = 20
# A basic filter so that these are never offered. It is not exhaustive.
BLOCKED = set(
    "anjing anjir anjay asu babi bajingan bangsat bego brengsek goblok jancok jancuk kampret "
    "keparat kontol memek ngentot entot pelacur perek lonte pantek puki tolol tai bacot "
    "fuck fucking fucked fucker motherfucker shit bullshit bitch cunt dick cock pussy asshole "
    "bastard slut whore nigger nigga faggot".split()
)

source = Path(sys.argv[1]) / "content" / "2018"
scores = {}
for language in ("id", "en"):
    rows = []
    for line in (source / language / f"{language}_50k.txt").read_text(encoding="utf-8").splitlines():
        word, _, count = line.partition(" ")
        if re.fullmatch("[a-z]{1,24}", word) and int(count) >= MIN_COUNT:
            rows.append((word, int(count)))
    total = sum(count for _, count in rows)
    for word, count in rows[:PER_LANGUAGE]:
        if word not in BLOCKED:
            # Relative frequency makes the two corpora comparable.
            scores[word] = max(scores.get(word, 0.0), count / total)

ordered = sorted(scores, key=lambda w: (-scores[w], w))
target = Path(__file__).resolve().parent.parent / "app/src/main/assets/words.txt"
target.write_text("\n".join(ordered) + "\n", encoding="ascii")
print(len(ordered), "words")
