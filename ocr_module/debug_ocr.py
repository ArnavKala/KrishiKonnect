"""
debug_ocr.py -- see exactly what PaddleOCR reads from a card, before parsing.

    python debug_ocr.py card.png

Writes:
  ocr_overlay.png  the card with a box around every detected text
                   (green = confident, red = confidence below MIN_CONF)
  ocr_rows.txt     the text grouped into table rows, with confidence scores

Use it to answer: did OCR find every cell, and did it read the numbers correctly?
Fix problems here (preprocessing, resolution) before touching the parsing rules.
"""
import sys

import cv2

from parse_soil_card import MIN_CONF, group_rows, preprocess, run_ocr

if len(sys.argv) != 2:
    sys.exit("usage: python debug_ocr.py card.png")

img = preprocess(sys.argv[1])
toks = run_ocr(img)
print(f"{len(toks)} text boxes found")

vis = img.copy()
for t in toks:
    colour = (0, 160, 0) if t.conf >= MIN_CONF else (0, 0, 255)
    cv2.rectangle(vis, (int(t.x0), int(t.y0)), (int(t.x1), int(t.y1)), colour, 1)
cv2.imwrite("ocr_overlay.png", vis)

with open("ocr_rows.txt", "w", encoding="utf-8") as f:
    for row in group_rows(toks):
        f.write(" | ".join(f"{t.text} ({t.conf:.2f})" for t in row) + "\n")

low = [t for t in toks if t.conf < MIN_CONF]
print(f"{len(low)} boxes below confidence {MIN_CONF}")
print("wrote ocr_overlay.png and ocr_rows.txt")
