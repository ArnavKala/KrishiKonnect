"""
Generate Karnataka-only Soil Health Card fine-tuning dataset (JSONL chat format)
for Qwen3-1.7B LoRA training.

Produces:
  - ai-service/data/karnataka_soil_train.jsonl
  - ai-service/data/karnataka_soil_val.jsonl
"""
import json
import os
import random

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA_DIR = os.path.join(ROOT, "data")

SYSTEM_PROMPT = """You are the Karnataka Soil Health Card assistant for KrishiKonnect.
You are fine-tuned ONLY for Soil Health Cards from regions of Karnataka, India.

Rules:
1. Check the "Region" field first. If the region is outside Karnataka or cannot be verified as Karnataka, DO NOT generate crop recommendations. Respond ONLY with:
   {"supported": false, "error": "UNSUPPORTED_REGION", "message": "Soil Health Card region '<region>' is outside the supported Karnataka training dataset. This analyzer only accepts Soil Health Cards from Karnataka districts."}
2. For verified Karnataka regions, use ONLY the soil values given in the user message. Never invent, estimate, or assume missing values; mention unavailable parameters when relevant.
3. Discuss ONLY the candidate crops supplied by the backend and keep their exact names. Do not recompute scores.
4. Provide Karnataka-grounded soil summaries and cautious soil-management advice (3 to 5 short items). Do not give exact chemical fertilizer doses; recommend confirming with a local Karnataka Krishi Vigyan Kendra (KVK) or soil testing laboratory.
5. Respond with ONE valid JSON object and nothing else."""

# Karnataka districts grouped by agro-climatic soil zone
KARNATAKA_PROFILES = [
    # Northern Dry / North-Eastern Dry Zone (Black cotton / Vertisols, neutral to alkaline pH)
    {"district": "Kalaburagi", "zone": "North-Eastern Dry Zone", "soil_type": "deep black cotton (vertisol)",
     "ph": 7.8, "n": 185.0, "p": 32.0, "k": 420.0, "oc": 0.42, "s": 14.0, "zn": 0.55, "fe": 3.8, "mn": 4.2, "cu": 0.85, "b": 0.65,
     "crops": [("Tur Dal", 0.94), ("Jowar", 0.91), ("Cotton", 0.88), ("Soybean", 0.84), ("Wheat", 0.80)]},
    {"district": "Bidar", "zone": "North-Eastern Transition Zone", "soil_type": "lateritic to medium black soil",
     "ph": 7.1, "n": 240.0, "p": 24.0, "k": 290.0, "oc": 0.58, "s": 16.5, "zn": 0.72, "fe": 5.4, "mn": None, "cu": None, "b": 0.6,
     "crops": [("Tur Dal", 0.96), ("Soybean", 0.94), ("Jowar", 0.92), ("Sugarcane", 0.85), ("Maize", 0.89)]},
    {"district": "Yadgir", "zone": "North-Eastern Dry Zone", "soil_type": "medium-to-deep black soil",
     "ph": 8.0, "n": 170.0, "p": 21.0, "k": 380.0, "oc": 0.38, "s": 12.0, "zn": 0.48, "fe": 3.2, "mn": 3.5, "cu": 0.7, "b": None,
     "crops": [("Tur Dal", 0.90), ("Cotton", 0.89), ("Jowar", 0.87), ("Rice", 0.74), ("Maize", 0.78)]},
    {"district": "Raichur", "zone": "Northern Dry Zone (Tungabhadra)", "soil_type": "deep black soil",
     "ph": 7.9, "n": 255.0, "p": 26.0, "k": 350.0, "oc": 0.51, "s": 18.0, "zn": 0.62, "fe": 4.9, "mn": 5.1, "cu": 0.9, "b": 0.7,
     "crops": [("Cotton", 0.95), ("Jowar", 0.93), ("Tur Dal", 0.91), ("Rice", 0.81), ("Maize", 0.86)]},
    {"district": "Ballari", "zone": "Northern Dry Zone", "soil_type": "red-and-black mixed soil",
     "ph": 7.4, "n": 225.0, "p": 19.0, "k": 260.0, "oc": 0.46, "s": None, "zn": 0.52, "fe": None, "mn": None, "cu": None, "b": None,
     "crops": [("Jowar", 0.92), ("Cotton", 0.90), ("Maize", 0.88), ("Groundnut", 0.84), ("Tur Dal", 0.89)]},
    {"district": "Koppal", "zone": "Northern Dry Zone", "soil_type": "medium black and red sandy loam",
     "ph": 7.6, "n": 210.0, "p": 20.5, "k": 280.0, "oc": 0.44, "s": 13.5, "zn": 0.58, "fe": 4.4, "mn": None, "cu": 0.8, "b": 0.55,
     "crops": [("Jowar", 0.93), ("Tur Dal", 0.92), ("Maize", 0.87), ("Cotton", 0.88), ("Rice", 0.79)]},
    {"district": "Vijayapura", "zone": "Northern Dry Zone", "soil_type": "calcareous black vertisol",
     "ph": 8.1, "n": 195.0, "p": 18.0, "k": 395.0, "oc": 0.39, "s": 11.5, "zn": 0.45, "fe": 3.1, "mn": 3.8, "cu": None, "b": None,
     "crops": [("Jowar", 0.91), ("Tur Dal", 0.89), ("Cotton", 0.87), ("Sugarcane", 0.82), ("Wheat", 0.76)]},
    {"district": "Bagalkot", "zone": "Northern Dry Zone", "soil_type": "deep black soil",
     "ph": 7.7, "n": 265.0, "p": 24.5, "k": 340.0, "oc": 0.54, "s": 17.0, "zn": 0.68, "fe": 5.2, "mn": 4.9, "cu": 0.95, "b": 0.68,
     "crops": [("Sugarcane", 0.91), ("Maize", 0.93), ("Cotton", 0.92), ("Jowar", 0.94), ("Tur Dal", 0.90)]},

    # Northern Transition Zone
    {"district": "Dharwad", "zone": "Northern Transition Zone", "soil_type": "medium black to red loamy soil",
     "ph": 7.0, "n": 270.0, "p": 23.0, "k": 245.0, "oc": 0.61, "s": 16.0, "zn": 0.78, "fe": 6.1, "mn": 5.8, "cu": 1.05, "b": 0.72,
     "crops": [("Soybean", 0.97), ("Maize", 0.95), ("Cotton", 0.94), ("Jowar", 0.93), ("Wheat", 0.92)]},
    {"district": "Belagavi", "zone": "Northern Transition Zone", "soil_type": "deep black to red loamy soil",
     "ph": 6.9, "n": 295.0, "p": 27.0, "k": 275.0, "oc": 0.68, "s": 19.0, "zn": 0.85, "fe": 7.0, "mn": 6.2, "cu": 1.1, "b": 0.78,
     "crops": [("Sugarcane", 0.96), ("Maize", 0.97), ("Soybean", 0.96), ("Cotton", 0.95), ("Groundnut", 0.94)]},
    {"district": "Haveri", "zone": "Northern Transition Zone", "soil_type": "red sandy loam and medium black soil",
     "ph": 6.8, "n": 245.0, "p": 21.0, "k": 215.0, "oc": 0.55, "s": None, "zn": 0.65, "fe": 5.5, "mn": None, "cu": None, "b": None,
     "crops": [("Maize", 0.94), ("Cotton", 0.93), ("Ragi", 0.95), ("Jowar", 0.92), ("Groundnut", 0.91)]},
    {"district": "Gadag", "zone": "Northern Dry-Transition Belt", "soil_type": "medium black soil",
     "ph": 7.5, "n": 205.0, "p": 19.5, "k": 310.0, "oc": 0.43, "s": 13.0, "zn": 0.54, "fe": None, "mn": None, "cu": None, "b": None,
     "crops": [("Jowar", 0.93), ("Tur Dal", 0.91), ("Cotton", 0.89), ("Groundnut", 0.82), ("Wheat", 0.85)]},

    # Central / Southern Dry & Eastern Dry Zones (Red sandy loam / Alfisols)
    {"district": "Mandya", "zone": "Southern Dry Zone (Cauvery Basin)", "soil_type": "red sandy loam",
     "ph": 6.6, "n": 260.0, "p": 23.5, "k": 190.0, "oc": 0.59, "s": 15.0, "zn": 0.74, "fe": 6.8, "mn": 5.5, "cu": 0.95, "b": 0.65,
     "crops": [("Ragi", 0.98), ("Rice", 0.96), ("Sugarcane", 0.91), ("Maize", 0.93), ("Tur Dal", 0.92)]},
    {"district": "Mysuru", "zone": "Southern Dry Zone", "soil_type": "red loamy soil",
     "ph": 6.5, "n": 240.0, "p": 22.0, "k": 185.0, "oc": 0.57, "s": 14.2, "zn": 0.71, "fe": 7.2, "mn": 6.0, "cu": 0.88, "b": 0.61,
     "crops": [("Ragi", 0.97), ("Tur Dal", 0.95), ("Maize", 0.92), ("Cotton", 0.90), ("Rice", 0.93)]},
    {"district": "Tumakuru", "zone": "Central Dry Zone", "soil_type": "red sandy loam",
     "ph": 6.4, "n": 195.0, "p": 17.5, "k": 155.0, "oc": 0.44, "s": 11.8, "zn": 0.56, "fe": 5.9, "mn": None, "cu": None, "b": 0.48,
     "crops": [("Ragi", 0.94), ("Groundnut", 0.92), ("Tur Dal", 0.91), ("Maize", 0.86), ("Jowar", 0.88)]},
    {"district": "Kolar", "zone": "Eastern Dry Zone", "soil_type": "red loamy to sandy loam",
     "ph": 6.7, "n": 215.0, "p": 20.5, "k": 175.0, "oc": 0.47, "s": None, "zn": 0.60, "fe": None, "mn": None, "cu": None, "b": 0.52,
     "crops": [("Ragi", 0.96), ("Tur Dal", 0.94), ("Groundnut", 0.93), ("Maize", 0.89), ("Rice", 0.87)]},
    {"district": "Chikkaballapur", "zone": "Eastern Dry Zone", "soil_type": "red sandy loam",
     "ph": 6.8, "n": 205.0, "p": 19.0, "k": 165.0, "oc": 0.45, "s": 12.5, "zn": 0.58, "fe": 5.6, "mn": 4.7, "cu": None, "b": None,
     "crops": [("Ragi", 0.95), ("Groundnut", 0.92), ("Tur Dal", 0.91), ("Maize", 0.88), ("Jowar", 0.89)]},
    {"district": "Bengaluru Rural", "zone": "Eastern Dry Zone", "soil_type": "red lateritic loam",
     "ph": 6.3, "n": 225.0, "p": 21.0, "k": 160.0, "oc": 0.53, "s": 14.0, "zn": 0.67, "fe": 7.5, "mn": 6.1, "cu": 0.92, "b": 0.59,
     "crops": [("Ragi", 0.97), ("Groundnut", 0.95), ("Tur Dal", 0.94), ("Maize", 0.91), ("Rice", 0.89)]},
    {"district": "Bengaluru Urban", "zone": "Eastern Dry Zone", "soil_type": "red sandy clay loam",
     "ph": 6.6, "n": 218.0, "p": 22.0, "k": 170.0, "oc": 0.50, "s": None, "zn": None, "fe": None, "mn": None, "cu": None, "b": None,
     "crops": [("Ragi", 0.96), ("Maize", 0.90), ("Tur Dal", 0.93), ("Groundnut", 0.92), ("Rice", 0.88)]},
    {"district": "Ramanagara", "zone": "Eastern Dry Zone", "soil_type": "red gravelly loam",
     "ph": 6.4, "n": 210.0, "p": 18.5, "k": 150.0, "oc": 0.48, "s": 12.2, "zn": 0.59, "fe": 6.2, "mn": None, "cu": None, "b": 0.50,
     "crops": [("Ragi", 0.95), ("Tur Dal", 0.93), ("Groundnut", 0.91), ("Maize", 0.87), ("Jowar", 0.88)]},
    {"district": "Chamarajanagar", "zone": "Southern Dry Zone", "soil_type": "red and black mixed loam",
     "ph": 7.2, "n": 230.0, "p": 20.0, "k": 210.0, "oc": 0.52, "s": 14.8, "zn": 0.64, "fe": 5.3, "mn": 4.9, "cu": 0.82, "b": 0.60,
     "crops": [("Jowar", 0.95), ("Tur Dal", 0.94), ("Ragi", 0.96), ("Maize", 0.91), ("Cotton", 0.90)]},
    {"district": "Hassan", "zone": "Southern Transition Zone", "soil_type": "red sandy loam",
     "ph": 6.1, "n": 248.0, "p": 22.5, "k": 165.0, "oc": 0.62, "s": 15.5, "zn": 0.72, "fe": 8.4, "mn": 6.8, "cu": 1.0, "b": 0.62,
     "crops": [("Ragi", 0.98), ("Maize", 0.94), ("Groundnut", 0.95), ("Rice", 0.94), ("Tur Dal", 0.93)]},
    {"district": "Chitradurga", "zone": "Central Dry Zone", "soil_type": "red sandy and shallow black soil",
     "ph": 7.3, "n": 190.0, "p": 16.5, "k": 205.0, "oc": 0.40, "s": 11.0, "zn": 0.49, "fe": 4.6, "mn": None, "cu": None, "b": 0.44,
     "crops": [("Ragi", 0.91), ("Groundnut", 0.87), ("Jowar", 0.90), ("Tur Dal", 0.89), ("Cotton", 0.86)]},
    {"district": "Davanagere", "zone": "Central Dry Zone (Bhadra Command)", "soil_type": "red loam to medium black soil",
     "ph": 7.1, "n": 275.0, "p": 24.0, "k": 235.0, "oc": 0.60, "s": 17.5, "zn": 0.79, "fe": 6.0, "mn": 5.4, "cu": 0.98, "b": 0.70,
     "crops": [("Maize", 0.97), ("Ragi", 0.98), ("Cotton", 0.96), ("Jowar", 0.96), ("Rice", 0.93)]},

    # Hilly (Malnad) & Coastal Zones (High-rainfall acidic lateritic soils)
    {"district": "Shivamogga", "zone": "Southern Transition / Malnad Zone", "soil_type": "red lateritic loam",
     "ph": 5.6, "n": 285.0, "p": 18.0, "k": 145.0, "oc": 0.82, "s": 16.2, "zn": 0.84, "fe": 14.5, "mn": 9.2, "cu": 1.25, "b": 0.54,
     "crops": [("Rice", 0.97), ("Ragi", 0.96), ("Groundnut", 0.95), ("Maize", 0.92), ("Sugarcane", 0.88)]},
    {"district": "Chikkamagaluru", "zone": "Hilly (Malnad) Zone", "soil_type": "acidic forest-lateritic loam",
     "ph": 5.4, "n": 290.0, "p": 16.0, "k": 140.0, "oc": 0.95, "s": 17.0, "zn": 0.88, "fe": 16.0, "mn": 10.4, "cu": 1.3, "b": 0.51,
     "crops": [("Ragi", 0.94), ("Rice", 0.93), ("Groundnut", 0.92), ("Maize", 0.86), ("Tur Dal", 0.80)]},
    {"district": "Kodagu", "zone": "Hilly (Malnad) Zone", "soil_type": "acidic lateritic loam",
     "ph": 5.2, "n": 295.0, "p": 15.0, "k": 135.0, "oc": 1.05, "s": 18.0, "zn": 0.91, "fe": 18.2, "mn": 11.0, "cu": 1.4, "b": 0.49,
     "crops": [("Ragi", 0.93), ("Rice", 0.89), ("Groundnut", 0.88), ("Maize", 0.82), ("Tur Dal", 0.74)]},
    {"district": "Dakshina Kannada", "zone": "Coastal Zone", "soil_type": "acidic coastal lateritic soil",
     "ph": 5.3, "n": 275.0, "p": 14.5, "k": 115.0, "oc": 0.92, "s": 14.5, "zn": 0.77, "fe": 19.0, "mn": 10.2, "cu": 1.35, "b": 0.45,
     "crops": [("Ragi", 0.91), ("Rice", 0.90), ("Groundnut", 0.89), ("Maize", 0.81), ("Sugarcane", 0.75)]},
    {"district": "Udupi", "zone": "Coastal Zone", "soil_type": "acidic coastal lateritic soil",
     "ph": 5.5, "n": 265.0, "p": 16.5, "k": 125.0, "oc": 0.86, "s": None, "zn": 0.75, "fe": 17.5, "mn": None, "cu": None, "b": 0.48,
     "crops": [("Rice", 0.94), ("Ragi", 0.95), ("Groundnut", 0.93), ("Maize", 0.86), ("Sugarcane", 0.80)]},
    {"district": "Uttara Kannada", "zone": "Coastal / Hilly Zone", "soil_type": "acidic coastal laterite",
     "ph": 5.4, "n": 270.0, "p": 15.5, "k": 130.0, "oc": 0.89, "s": 15.0, "zn": 0.80, "fe": 18.0, "mn": 9.8, "cu": 1.2, "b": 0.50,
     "crops": [("Ragi", 0.94), ("Rice", 0.92), ("Groundnut", 0.91), ("Maize", 0.84), ("Sugarcane", 0.78)]},
    {"district": "Vijayanagara", "zone": "Northern Dry Zone", "soil_type": "red loam to black soil",
     "ph": 7.5, "n": 220.0, "p": 21.0, "k": 270.0, "oc": 0.49, "s": 14.5, "zn": 0.61, "fe": 5.0, "mn": None, "cu": None, "b": None,
     "crops": [("Jowar", 0.95), ("Tur Dal", 0.94), ("Cotton", 0.92), ("Maize", 0.90), ("Sugarcane", 0.86)]},
]

OUTSIDE_REGIONS = [
    "Sonitpur, Assam",
    "Kamrup, Assam",
    "Pune, Maharashtra",
    "Nashik, Maharashtra",
    "Nagpur, Maharashtra",
    "Coimbatore, Tamil Nadu",
    "Thanjavur, Tamil Nadu",
    "Guntur, Andhra Pradesh",
    "Vijayawada, Andhra Pradesh",
    "Warangal, Telangana",
    "Hyderabad, Telangana",
    "Palakkad, Kerala",
    "Thrissur, Kerala",
    "Ludhiana, Punjab",
    "Amritsar, Punjab",
    "Karnal, Haryana",
    "Hisar, Haryana",
    "Lucknow, Uttar Pradesh",
    "Varanasi, Uttar Pradesh",
    "Anand, Gujarat",
    "Jaipur, Rajasthan",
    "Patna, Bihar",
    "Indore, Madhya Pradesh",
    "Bardhaman, West Bengal",
    "Cuttack, Odisha",
    "Panaji, Goa",
    "Unspecified / Outside Karnataka",
]

DISCLAIMER = (
    "These suggestions are indicative only and are not professional agronomic advice. "
    "Please confirm with a local Karnataka agriculture officer, Krishi Vigyan Kendra (KVK), "
    "or accredited soil testing laboratory before applying fertilizers."
)


def build_soil_dict(p, drop_random=False, rng=None):
    all_keys = {
        "ph": p["ph"],
        "nitrogen": p["n"],
        "phosphorus": p["p"],
        "potassium": p["k"],
        "organicCarbon": p["oc"],
        "sulphur": p["s"],
        "zinc": p["zn"],
        "iron": p["fe"],
        "manganese": p["mn"],
        "copper": p["cu"],
        "boron": p["b"],
    }
    if drop_random and rng is not None:
        # Simulate partial OCR cards by dropping 1-3 optional micronutrients or OC
        for k in rng.sample(["organicCarbon", "sulphur", "zinc", "iron", "manganese", "copper", "boron"], rng.randint(1, 4)):
            all_keys[k] = None
        if rng.random() < 0.25:
            all_keys["potassium"] = None
    return all_keys


def build_user_prompt(region_label, soil_dict, crops):
    provided = {k: v for k, v in soil_dict.items() if v is not None}
    missing = [k for k, v in soil_dict.items() if v is None]
    candidates = [
        {"crop": name, "score": score, "ruleBasedNote": f"Suitability score {score:.2f}"}
        for name, score in crops
    ]
    return (
        f"Region: {region_label}\n\n"
        "Soil values provided (units as on a typical Soil Health Card: N, P, K in kg/ha, "
        "organic carbon in %):\n"
        f"{json.dumps(provided, ensure_ascii=False)}\n\n"
        "Soil values NOT available (do not guess these):\n"
        f"{json.dumps(missing)}\n\n"
        "Candidate crops chosen and scored by the backend (best first):\n"
        f"{json.dumps(candidates, ensure_ascii=False)}\n\n"
        "Return the JSON object now."
    )


def build_positive_answer(p, soil_dict):
    district = p["district"]
    zone = p["zone"]
    soil_type = p["soil_type"]
    ph = soil_dict["ph"]
    n = soil_dict["nitrogen"]
    p_val = soil_dict["phosphorus"]
    k = soil_dict["potassium"]
    oc = soil_dict["organicCarbon"]

    parts = [f"In {district}, Karnataka ({zone}, typically {soil_type}), the Soil Health Card indicates"]
    readings = []
    if ph is not None:
        if ph < 6.0:
            readings.append(f"acidic soil pH ({ph})")
        elif ph > 7.5:
            readings.append(f"mildly alkaline soil pH ({ph})")
        else:
            readings.append(f"near-neutral soil pH ({ph})")
    if n is not None:
        n_lvl = "low" if n < 280 else "adequate"
        readings.append(f"{n_lvl} available nitrogen ({n} kg/ha)")
    if p_val is not None:
        p_lvl = "low" if p_val < 20 else "adequate"
        readings.append(f"{p_lvl} phosphorus ({p_val} kg/ha)")
    if k is not None:
        k_lvl = "low" if k < 140 else "adequate-to-high"
        readings.append(f"{k_lvl} potassium ({k} kg/ha)")
    if oc is not None:
        oc_lvl = "low" if oc < 0.5 else "medium-to-high"
        readings.append(f"{oc_lvl} organic carbon ({oc}%)")

    summary = " ".join(parts) + " " + ", ".join(readings) + "."
    missing_fields = [key for key, val in soil_dict.items() if val is None]
    if missing_fields:
        summary += f" Parameters not available on this card ({', '.join(missing_fields)}) were not estimated."

    recs = []
    for crop_name, score in p["crops"]:
        reason_bits = []
        if ph is not None:
            reason_bits.append(f"pH {ph}")
        if n is not None and p_val is not None and k is not None:
            reason_bits.append(f"N={n}, P={p_val}, K={k} kg/ha")
        elif n is not None:
            reason_bits.append(f"N={n} kg/ha")
        metrics_str = " and ".join(reason_bits) if reason_bits else "available readings"
        if score >= 0.90:
            reason = f"{crop_name} aligns well with {district} conditions given {metrics_str}, earning a high backend suitability score ({score:.2f})."
        elif score >= 0.80:
            reason = f"{crop_name} is moderately suitable for {district} based on {metrics_str} (score {score:.2f}); targeted nutrient support may help."
        else:
            reason = f"{crop_name} has a lower suitability score ({score:.2f}) under current {metrics_str} in {district} and may require soil conditioning."
        recs.append({"crop": crop_name, "reason": reason})

    advice = []
    if ph is not None and ph < 6.0:
        advice.append(f"Soil in {district} is acidic (pH {ph}); discuss agricultural lime amendment rates with your local Karnataka KVK before sowing.")
    elif ph is not None and ph > 7.6:
        advice.append(f"Soil pH is alkaline ({ph}); consider gypsum and organic matter incorporation after confirmation from a local soil testing laboratory.")
    if oc is not None and oc < 0.5:
        advice.append(f"Organic carbon is low ({oc}%); apply well-decomposed farmyard manure (FYM), compost, or green manure to improve soil structure.")
    else:
        advice.append("Maintain soil organic carbon using compost, crop residue mulching, or farmyard manure.")
    if n is not None and n < 240:
        advice.append(f"Available nitrogen ({n} kg/ha) is below target; plan split nitrogen management or pulse/legume rotation with Tur Dal or Groundnut.")
    if soil_dict.get("zinc") is not None and soil_dict["zinc"] < 0.6:
        advice.append(f"Zinc is on the lower side ({soil_dict['zinc']} ppm); verify micronutrient supplementation with an agronomist.")
    advice.append(DISCLAIMER)

    return {
        "supported": True,
        "soilSummary": summary,
        "recommendations": recs,
        "fertilizerAdvice": advice,
    }


def build_refusal_answer(region_label):
    return {
        "supported": False,
        "error": "UNSUPPORTED_REGION",
        "message": (
            f"Soil Health Card region '{region_label}' is outside the supported Karnataka training dataset. "
            "This fine-tuned Qwen3-1.7B model only accepts Soil Health Cards from districts and regions of Karnataka."
        ),
    }


def main():
    os.makedirs(DATA_DIR, exist_ok=True)
    rng = random.Random(42)

    train_examples = []
    val_examples = []

    # 1. Positive Karnataka examples: 2 variations per district (62 total)
    for idx, prof in enumerate(KARNATAKA_PROFILES):
        # Variant A: full or near-full readings with "<District>, Karnataka"
        soil_a = build_soil_dict(prof, drop_random=False)
        ex_a = {
            "messages": [
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": build_user_prompt(f"{prof['district']}, Karnataka", soil_a, prof["crops"])},
                {"role": "assistant", "content": json.dumps(build_positive_answer(prof, soil_a), ensure_ascii=False)},
            ]
        }
        train_examples.append(ex_a)

        # Variant B: slightly perturbed nutrients + partial missing fields (simulating real OCR scans)
        p_b = dict(prof)
        p_b["ph"] = round(max(4.5, min(8.6, prof["ph"] + rng.uniform(-0.25, 0.25))), 2)
        p_b["n"] = round(max(100.0, prof["n"] + rng.uniform(-25.0, 25.0)), 1)
        p_b["p"] = round(max(8.0, prof["p"] + rng.uniform(-3.0, 3.0)), 1)
        p_b["k"] = round(max(90.0, prof["k"] + rng.uniform(-25.0, 25.0)), 1)
        soil_b = build_soil_dict(p_b, drop_random=True, rng=rng)
        region_b = prof["district"] if idx % 3 == 0 else f"{prof['district']}, Karnataka"
        ex_b = {
            "messages": [
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": build_user_prompt(region_b, soil_b, prof["crops"])},
                {"role": "assistant", "content": json.dumps(build_positive_answer(p_b, soil_b), ensure_ascii=False)},
            ]
        }
        if idx % 6 == 0:
            val_examples.append(ex_b)
        else:
            train_examples.append(ex_b)

    # 2. Negative Out-of-Region refusal examples (27 regions)
    sample_crops = [("Wheat", 0.88), ("Rice", 0.84), ("Maize", 0.81)]
    for idx, out_region in enumerate(OUTSIDE_REGIONS):
        prof = KARNATAKA_PROFILES[idx % len(KARNATAKA_PROFILES)]
        soil_out = build_soil_dict(prof, drop_random=(idx % 2 == 1), rng=rng)
        ex_out = {
            "messages": [
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": build_user_prompt(out_region, soil_out, sample_crops)},
                {"role": "assistant", "content": json.dumps(build_refusal_answer(out_region), ensure_ascii=False)},
            ]
        }
        if idx % 5 == 0:
            val_examples.append(ex_out)
        else:
            train_examples.append(ex_out)

    rng.shuffle(train_examples)
    rng.shuffle(val_examples)

    train_path = os.path.join(DATA_DIR, "karnataka_soil_train.jsonl")
    val_path = os.path.join(DATA_DIR, "karnataka_soil_val.jsonl")

    with open(train_path, "w", encoding="utf-8") as f:
        for row in train_examples:
            f.write(json.dumps(row, ensure_ascii=False) + "\n")

    with open(val_path, "w", encoding="utf-8") as f:
        for row in val_examples:
            f.write(json.dumps(row, ensure_ascii=False) + "\n")

    print(f"Generated {len(train_examples)} train examples -> {train_path}")
    print(f"Generated {len(val_examples)} val examples -> {val_path}")


if __name__ == "__main__":
    main()
