# Soil Health Card OCR module

Reads a Soil Health Card image and outputs structured JSON. It is **Stage 1** of the project and is
completely separate from the Qwen advice model. The JSON it produces is what the advice model receives.

```
card image -> PaddleOCR (text + positions) -> rules that rebuild the tables -> JSON + QA flags
```

## Files
| File | What it does |
|---|---|
| `parse_soil_card.py` | The module. `run_ocr()` calls PaddleOCR; the rest rebuilds rows/tables and validates values. |
| `debug_ocr.py` | Shows what OCR actually read: writes `ocr_overlay.png` (boxes) and `ocr_rows.txt` (text by row, with confidence). |
| `soil_card_schema.json` | JSON Schema of the output. |
| `example_output.json` | Expected output for the Assam sample card. |
| `sample_cards/` | `blank_goa_card.png` (blank template) and `sample_assam_card.png` (filled sample). |

## Setup (Windows, PowerShell)
```powershell
py -3.12 -m venv ocr-env
.\ocr-env\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -c "import paddle, paddleocr; print(paddle.__version__, paddleocr.__version__)"
```
First run downloads the OCR models (needs internet once).

## Run
```powershell
python debug_ocr.py card.png                  # inspect raw OCR first
python parse_soil_card.py card.png > card.json
```

## Output
Keys: `farm`, `soil_test` (pH, EC, OC, N, P, K, S, Zn, B, Fe, Mn, Cu: value/unit/rating),
`recommendations` (amendments, crops with fertilizer combination 1) and `qa`.
`qa.needs_review = true` means a check failed (out-of-range value, low OCR confidence, missing core
value, mismatched table counts). Send those cards to a person or a VLM fallback.

## Status and known limits (please read)
- OCR runs on the blank Goa card. The parsing logic was tested with *mocked* OCR boxes laid out like the
  Assam sample, **not yet on real filled cards**. Test on 10-20 real cards and tune the CONFIG block.
- Layout is assumed fixed. Each state's card needs its own header words/column rules. Wording for the
  Goa card ("Crop & Variety", "Sample Collected on") is handled but unverified on a filled Goa card.
- Not parsed yet: Combination-2 and the "Secondary & Micro Nutrients Recommendations" block.
- Phone photos need card detection/deskew (TODO in `preprocess()`).
- Privacy: name, Aadhaar and mobile are deliberately never extracted. The images themselves still
  contain them, so do not share real farmers' cards.
