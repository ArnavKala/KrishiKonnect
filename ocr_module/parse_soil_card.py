"""
parse_soil_card.py -- SKETCH: Soil Health Card image -> JSON using PaddleOCR + rules.

Not tested on real cards. Expect to tune the constants in the CONFIG block.

    pip install paddlepaddle paddleocr opencv-python
    python parse_soil_card.py card.png > card.json

Design choices:
  * Farmer name / Aadhaar / mobile are never extracted (privacy by design).
  * Ratings (Low/Medium/High...) are copied from the card, not recomputed,
    because thresholds differ between states.
  * Anything suspicious goes into qa.flags and sets needs_review = true,
    so you can route those cards to a VLM fallback or a human.
"""
import json
import re
import sys
from dataclasses import dataclass

import cv2

# ------------------------------------------------------------------ CONFIG
TARGET_WIDTH = 1800          # resize so OCR sees small print clearly
MIN_CONF = 0.85              # numeric tokens below this get flagged
AMEND_X_MAX = 0.33           # left-bottom block (organic manure, lime) as fraction of width
YIELD_UNIT = "t/ha"

# schema key -> regex on the (lowercased) parameter name
PARAMS = {
    "pH": r"^ph\b",
    "EC": r"^ec\b|electrical cond",
    "OC": r"organic carbon",
    "N": r"nitrogen",
    "P": r"phosph",
    "K": r"potass",
    "S": r"sulph|sulf",
    "Zn": r"zinc",
    "B": r"boron",
    "Fe": r"\biron\b",
    "Mn": r"mangan",
    "Cu": r"copper",
}
CORE = ["pH", "EC", "OC", "N", "P", "K"]

# generous plausibility ranges (lo, hi) -- adjust for your region
RANGES = {
    "pH": (3, 10), "EC": (0, 10), "OC": (0.05, 3), "N": (20, 1000),
    "P": (0.5, 200), "K": (20, 1500), "S": (1, 200), "Zn": (0.05, 20),
    "B": (0.05, 10), "Fe": (1, 500), "Mn": (0.5, 300), "Cu": (0.05, 50),
}
UNITS = {"ds/m": "dS/m", "kg/ha": "kg/ha", "%": "%", "ppm": "ppm", "mg/kg": "mg/kg"}

FARM_FIELDS = {  # regex applied to the joined text of each row (farmer-details column)
    "village": r"^village\s+(.+)",
    "sub_district": r"^sub-?\s*district\s+(.+)",
    "district": r"^district\s+(.+)",
    "farm_size": r"^farm size\s+(.+)",
    "irrigation": r"^irrigated\s*/?\s*rainfed\s+(.+)",
    "sample_number": r"^soil sample number\s+(\S+)",
    "sample_date": r"^sample collect(?:ed|ion) on\s+(\S+)",
    "gps_raw": r"^geo position\s*(?:\(gps\))?\s*(.+)",
}
AMEND = {
    "organic_manure": r"organic manure\s*([\d.]+)\s*(kg\s*/\s*\w+)",
    "lime_gypsum": r"lime\s*/?\s*gypsum\s*([\d.]+)\s*(kg\s*/\s*\w+)",
}
FERT = r"^(urea|ssp|mop|dap|fym|borax|zinc sulphate|gypsum|lime)\b"
# --------------------------------------------------------------------------


@dataclass
class Tok:
    text: str
    conf: float
    x0: float
    y0: float
    x1: float
    y1: float

    @property
    def xc(self):
        return (self.x0 + self.x1) / 2

    @property
    def yc(self):
        return (self.y0 + self.y1) / 2


# ------------------------------------------------------------ OCR helpers
def preprocess(path):
    img = cv2.imread(path)
    if img is None:
        sys.exit(f"cannot read {path}")
    scale = TARGET_WIDTH / img.shape[1]
    img = cv2.resize(img, None, fx=scale, fy=scale, interpolation=cv2.INTER_CUBIC)
    # TODO for phone photos: find the card contour, perspective-warp, deskew, fix glare
    return img


def run_ocr(img):
    from paddleocr import PaddleOCR

    ocr = PaddleOCR(lang="en")
    toks = []
    if hasattr(ocr, "predict"):  # PaddleOCR 3.x
        for res in ocr.predict(img):
            for t, s, box in zip(res["rec_texts"], res["rec_scores"], res["rec_boxes"]):
                x0, y0, x1, y1 = map(float, box)
                toks.append(Tok(t, float(s), x0, y0, x1, y1))
    else:  # PaddleOCR 2.x
        for box, (t, s) in ocr.ocr(img, cls=True)[0]:
            xs, ys = [p[0] for p in box], [p[1] for p in box]
            toks.append(Tok(t, float(s), min(xs), min(ys), max(xs), max(ys)))
    return toks


def group_rows(toks):
    """Cluster tokens into visual rows by y-centre; each row sorted left to right."""
    rows = []  # [mean_y, [tokens]]
    for t in sorted(toks, key=lambda t: t.yc):
        if rows and abs(t.yc - rows[-1][0]) < 0.6 * (t.y1 - t.y0):
            rows[-1][1].append(t)
            rows[-1][0] = sum(x.yc for x in rows[-1][1]) / len(rows[-1][1])
        else:
            rows.append([t.yc, [t]])
    return [sorted(r[1], key=lambda t: t.x0) for r in rows]


def find(toks, pattern):
    for t in sorted(toks, key=lambda t: (t.y0, t.x0)):
        if re.search(pattern, t.text.strip(), re.I):
            return t
    return None


def looks_num(s):
    return bool(re.fullmatch(r"\d+(?:\.\d+)?", s.strip().replace(",", ".").replace("O", "0")))


def to_num(s):
    return float(s.strip().replace(",", ".").replace("O", "0"))


def check_range(key, value, flags):
    """Range check; tries to repair a dropped decimal point (452 -> 4.52)."""
    if value is None:
        return None
    lo, hi = RANGES[key]
    if lo <= value <= hi:
        return value
    for f in (0.1, 0.01, 0.001):
        if lo <= value * f <= hi:
            flags.append(f"{key}: {value:g} out of range, auto-corrected to {value * f:g}")
            return round(value * f, 4)
    flags.append(f"{key}: {value:g} out of range {lo}-{hi}")
    return value


# ---------------------------------------------------------------- parsers
def parse_soil_tests(toks, W, flags):
    hdr = find(toks, r"^parameter$")
    if not hdr:
        flags.append("soil test table header not found")
        return {}, 0.52 * W
    end = find(toks, r"fertili[sz]er recommend")
    table_x = hdr.x0 - 0.05 * W  # include the Sl. No column
    y_end = end.y0 if end else float("inf")
    region = [t for t in toks if t.x0 >= table_x and hdr.y1 <= t.y0 < y_end]

    out = {k: {"value": None, "unit": None, "rating": None} for k in PARAMS}
    for row in group_rows(region):
        texts = [t.text.strip() for t in row]
        if texts and re.fullmatch(r"\d{1,2}", texts[0]):
            texts = texts[1:]  # drop Sl. No
        i = 0
        while i < len(texts) and not looks_num(texts[i]) and texts[i] not in ("-", "\u2013"):
            i += 1
        name = " ".join(texts[:i]).lower()
        key = next((k for k, p in PARAMS.items() if re.search(p, name)), None)
        if not key:
            continue

        rest = texts[i:]
        value = None
        if rest:
            if looks_num(rest[0]):
                value = to_num(rest[0])
            rest = rest[1:]
        unit = None
        if rest and rest[0].lower().replace(" ", "") in UNITS:
            unit = UNITS[rest[0].lower().replace(" ", "")]
            rest = rest[1:]
        elif rest and rest[0] in ("-", "\u2013"):
            rest = rest[1:]
        rating = " ".join(rest).strip(" -\u2013") or None

        if any(t.conf < MIN_CONF for t in row if looks_num(t.text)):
            flags.append(f"{key}: low OCR confidence on numeric value")
        out[key] = {"value": check_range(key, value, flags), "unit": unit, "rating": rating}
    return out, table_x


def parse_farm(toks, W, table_x):
    region = [t for t in toks if 0.17 * W <= t.xc < table_x]
    farm = {k: None for k in FARM_FIELDS}
    for row in group_rows(region):
        line = " ".join(t.text.strip() for t in row)
        for key, pat in FARM_FIELDS.items():
            m = re.match(pat, line, re.I)
            if m and farm[key] is None:
                farm[key] = m.group(1).strip()
    m = re.match(r"([\d.]+)\s*(\w+)", farm["farm_size"] or "")
    farm["farm_size"] = {"value": float(m.group(1)), "unit": m.group(2).lower()} if m else None
    farm["state"] = None  # usually not printed; supply from issuing authority / app input
    return farm


def parse_amendments(toks, W):
    left = [t for t in toks if t.xc < AMEND_X_MAX * W]
    text = " ".join(" ".join(t.text for t in row) for row in group_rows(left))
    out = {}
    for key, pat in AMEND.items():
        m = re.search(pat, text, re.I)
        out[key] = (
            {"value": float(m.group(1)), "unit": re.sub(r"\s", "", m.group(2)).lower()} if m else None
        )
    return out


def merge_by_gap(toks):
    """Merge vertically adjacent tokens (a name wrapped over two lines) into one string."""
    groups, prev = [], None
    for t in sorted(toks, key=lambda t: t.y0):
        if prev is not None and t.y0 - prev.y1 <= 1.5 * (prev.y1 - prev.y0):
            groups[-1].append(t.text.strip())
        else:
            groups.append([t.text.strip()])
        prev = t
    return [" ".join(g) for g in groups]


def parse_crops(toks, W, flags):
    h_crop = find(toks, r"^crop\s*(?:&|and)?\s*variety")
    h_yield = find(toks, r"^reference\s*yield")
    h_f1 = find(toks, r"combination\s*-?\s*1")
    h_f2 = find(toks, r"combination\s*-?\s*2")
    if not (h_crop and h_yield and h_f1):
        flags.append("fertilizer table headers not found")
        return []

    y_start = max(h_crop.y1, h_yield.y1, h_f1.y1)
    body = [t for t in toks if t.y0 >= y_start]
    right = (h_f2.x0 - 0.02 * W) if h_f2 else W
    hdr_area = " ".join(
        t.text for t in toks
        if h_f1.y0 - 5 <= t.y0 <= h_f1.y1 + 25 and h_f1.x0 - 0.02 * W <= t.x0 < right
    )
    m = re.search(r"kg\s*/\s*(?:bigha|acre|hectare|ha)\b", hdr_area, re.I)
    f_unit = re.sub(r"\s", "", m.group(0)).lower() if m else None

    # crop names: column between "Crop Variety" and "Reference Yield"
    crop_x = (h_crop.x0 - 0.02 * W, h_yield.x0 - 0.01 * W)
    crops = merge_by_gap([t for t in body if crop_x[0] <= t.xc <= crop_x[1]])

    # reference yields: column between "Reference Yield" and combination 1
    yld_x = (h_yield.x0 - 0.02 * W, h_f1.x0 - 0.02 * W)
    yields = [
        re.sub(r"\s", "", t.text)
        for t in sorted(body, key=lambda t: t.y0)
        if yld_x[0] <= t.xc <= yld_x[1]
        and re.fullmatch(r"\d+(\.\d+)?\s*[-\u2013]\s*\d+(\.\d+)?", t.text.strip())
    ]

    # combination 1: rows of "<fertilizer> <amount>"; a repeated name starts the next crop's block
    combo = [t for t in body if h_f1.x0 - 0.02 * W <= t.x0 < right]
    blocks, cur, seen = [], [], set()
    for row in group_rows(combo):
        texts = [t.text.strip() for t in row]
        m = re.match(FERT, texts[0], re.I)
        if not m:
            continue
        name = m.group(1)
        name = name.upper() if len(name) <= 3 else name.title()
        amt = next((to_num(x) for x in texts[1:] if looks_num(x)), None)
        if name in seen:
            blocks.append(cur)
            cur, seen = [], set()
        seen.add(name)
        cur.append({"fertilizer": name, "amount": amt})
    if cur:
        blocks.append(cur)

    if not (len(crops) == len(blocks) == len(yields)):
        flags.append(f"crop table mismatch: {len(crops)} crops, {len(yields)} yields, {len(blocks)} fertilizer blocks")
    out = []
    for i, block in enumerate(blocks):
        out.append({
            "crop": crops[i] if i < len(crops) else None,
            "reference_yield": yields[i] if i < len(yields) else None,
            "reference_yield_unit": YIELD_UNIT,
            "fertilizer_unit": f_unit,
            "combination_1": block,
        })
    return out  # combination 2 is not parsed in this sketch


# ------------------------------------------------------------------- main
def main(path):
    img = preprocess(path)
    W = img.shape[1]
    toks = run_ocr(img)
    flags = []

    soil, table_x = parse_soil_tests(toks, W, flags)
    for k in CORE:
        if soil.get(k, {}).get("value") is None:
            flags.append(f"missing core parameter {k}")

    result = {
        "farm": parse_farm(toks, W, table_x),
        "soil_test": soil,
        "recommendations": {
            "amendments": parse_amendments(toks, W),
            "crops": parse_crops(toks, W, flags),
        },
        "qa": {"needs_review": bool(flags), "flags": flags},
    }
    print(json.dumps(result, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: python parse_soil_card.py card.png")
    main(sys.argv[1])
