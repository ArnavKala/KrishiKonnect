import json
import math
import os
import re
import sys
from collections import Counter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCHEMES_JSON = os.path.join(ROOT, "backend", "src", "main", "resources", "data", "schemes.json")


def tokenize(text: str):
    return [t for t in re.sub(r"[^a-z0-9\s]", " ", (text or "").lower()).split() if len(t) > 2]


def load_schemes():
    with open(SCHEMES_JSON, encoding="utf-8") as f:
        return json.load(f)


def query_rag(question: str, state: str = "", top_k: int = 3):
    schemes = load_schemes()
    docs = []
    df = Counter()

    for s in schemes:
        text = " ".join(
            filter(
                None,
                [
                    s.get("title"),
                    s.get("category"),
                    s.get("level"),
                    s.get("allowedStates"),
                    s.get("shortSummary"),
                    s.get("benefitAmount"),
                    s.get("requiredDocuments"),
                    s.get("applicationSteps"),
                    s.get("fullEligibilityText"),
                ],
            )
        )
        toks = tokenize(text)
        docs.append((s, Counter(toks), len(toks)))
        for uniq in set(toks):
            df[uniq] += 1

    q_toks = tokenize(question)
    n_docs = len(docs) or 1
    scored = []
    q_lower = question.lower().strip()
    st_lower = state.lower().strip()

    for s, tf, length in docs:
        score = 0.0
        for tok in q_toks:
            if tok in tf:
                idf = math.log(1 + (n_docs - df[tok] + 0.5) / (df[tok] + 0.5))
                score += (tf[tok] / max(length, 1)) * idf * 10
        if q_lower and q_lower in (s.get("title") or "").lower():
            score += 5.0
        if st_lower and st_lower in (s.get("allowedStates") or "").lower():
            score += 0.75
        if score > 0:
            scored.append((score, s))

    scored.sort(key=lambda x: x[0], reverse=True)
    top = [s for _, s in scored[:top_k]]
    if not top:
        return {
            "answer": "No matching government scheme found. Try keywords like PM-KISAN, Krishi Bhagya, solar pump, drip, or KCC.",
            "sources": [],
        }

    best = top[0]
    answer = (
        f"Top match: {best.get('title')} ({best.get('level')}, {best.get('benefitAmount')}). "
        f"{best.get('fullEligibilityText') or best.get('shortSummary')} "
        f"Required documents: {best.get('requiredDocuments')}. "
        f"Application steps: {best.get('applicationSteps')}"
    )
    return {
        "answer": answer,
        "sources": [
            {
                "schemeCode": item.get("schemeCode"),
                "title": item.get("title"),
                "applyUrl": item.get("applyUrl"),
                "benefitAmount": item.get("benefitAmount"),
            }
            for item in top
        ],
    }


if __name__ == "__main__":
    q = " ".join(sys.argv[1:]) if len(sys.argv) > 1 else "What documents are needed for Krishi Bhagya?"
    print(json.dumps(query_rag(q), ensure_ascii=False, indent=2))
