import csv
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CSV_PATH = os.path.join(ROOT, "schemes_repo", "releases", "schemes-register-2026.11", "schemes.csv")
BACKEND_OUT = os.path.join(ROOT, "backend", "src", "main", "resources", "data", "schemes.json")
FRONTEND_OUT = os.path.join(ROOT, "frontend", "src", "data", "schemesData.js")

FLAGSHIP_SCHEMES = [
    {
        "schemeCode": "PM-KISAN",
        "title": "PM-KISAN (Pradhan Mantri Kisan Samman Nidhi)",
        "level": "Central",
        "category": "Income Support",
        "shortSummary": "Direct income support of ₹6,000 per year in three equal ₹2,000 installments into farmers' Aadhaar-seeded bank accounts.",
        "benefitAmount": "₹6,000 / year",
        "applyUrl": "https://pmkisan.gov.in/",
        "deadlineText": "Open Year-Round (e-KYC mandatory)",
        "allowedStates": "ALL",
        "minLandAcres": 0.01,
        "landOwnership": "Owned",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Visit pmkisan.gov.in -> New Farmer Registration. 2. Enter Aadhaar number, mobile number, and State. 3. Upload land ownership (RTC/Pahani/Khatauni) and bank passbook details. 4. Complete OTP/biometric e-KYC.",
        "fullEligibilityText": "All landholding farmer families having cultivable landholding in their names across India are eligible for ₹6,000/year under PM-KISAN. Excludes institutional landholders, constitutional post holders, income tax payers, and serving/retired government officers (except Class IV/Group D). Aadhaar e-KYC and Aadhaar-seeded bank account are mandatory."
    },
    {
        "schemeCode": "PMFBY",
        "title": "Pradhan Mantri Fasal Bima Yojana (PMFBY)",
        "level": "Central",
        "category": "Crop Insurance",
        "shortSummary": "Comprehensive crop insurance covering yield loss due to drought, flood, hailstorm, pests, and post-harvest losses at subsidized farmer premiums.",
        "benefitAmount": "Full Sum Insured (1.5%–2% farmer premium)",
        "applyUrl": "https://pmfby.gov.in/",
        "deadlineText": "Seasonal Cutoff (July for Kharif, Dec for Rabi)",
        "allowedStates": "ALL",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "Paddy,Wheat,Cotton,Soybean,Maize,Pulses,Millets,Groundnut,Sugarcane,Horticulture",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord,SowingCertificate",
        "applicationSteps": "1. Go to pmfby.gov.in -> Farmer Corner -> Guest Farmer. 2. Enter crop, village, survey number, and insured area. 3. Upload land/lease document and sowing certificate. 4. Pay subsidized premium online (2% Kharif, 1.5% Rabi, 5% commercial).",
        "fullEligibilityText": "All farmers including sharecroppers and tenant farmers growing notified crops in notified areas are eligible for PMFBY crop insurance. Covers prevented sowing, standing crop losses, post-harvest losses up to 14 days, and localized calamities. Farmer pays only 2% for Kharif, 1.5% for Rabi, and 5% for horticulture/commercial crops."
    },
    {
        "schemeCode": "KCC",
        "title": "Kisan Credit Card (KCC) — Subsidized Crop Loan",
        "level": "Central",
        "category": "Farm Credit",
        "shortSummary": "Short-term working capital credit up to ₹3 lakh at 4% effective interest rate (with 3% prompt repayment incentive) for seeds, fertilizers, and allied activities.",
        "benefitAmount": "Up to ₹3,00,000 @ 4% p.a.",
        "applyUrl": "https://www.myscheme.gov.in/schemes/kcc",
        "deadlineText": "Open Year-Round",
        "allowedStates": "ALL",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Download KCC form or apply via PM-KISAN/bank portal or nearest CSC/bank branch. 2. Submit Aadhaar, PAN/Voter ID, passport photo, and land/lease record. 3. Collateral-free limit up to ₹1.6 lakh (₹2 lakh per RBI update).",
        "fullEligibilityText": "Owner cultivators, tenant farmers, oral lessees, sharecroppers, SHGs, and animal husbandry/fisheries farmers are eligible for Kisan Credit Card. Interest subvention brings effective rate down to 4% per annum on timely repayment up to ₹3 lakh."
    },
    {
        "schemeCode": "PM-KUSUM",
        "title": "PM-KUSUM Solar Agricultural Pump Subsidy",
        "level": "Central",
        "category": "Solar & Energy",
        "shortSummary": "60% combined Central + State subsidy (plus 30% bank loan) for installing 2 HP to 10 HP standalone off-grid solar water pumps.",
        "benefitAmount": "Up to 60% Subsidy on Solar Pump",
        "applyUrl": "https://pmkusum.mnre.gov.in/",
        "deadlineText": "State Nodal Agency Window",
        "allowedStates": "ALL",
        "minLandAcres": 0.5,
        "landOwnership": "Owned",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "Borewell,Rainfed,Canal,Drip,Sprinkler",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Visit pmkusum.mnre.gov.in or your State Agriculture/Renewable Energy portal. 2. Register under Component-B (Standalone Solar Pumps). 3. Select pump capacity (HP) and upload RTC/land record & bank details. 4. Deposit farmer share after feasibility approval.",
        "fullEligibilityText": "Individual farmers, Water User Associations, and FPOs with agricultural land and water source (open well/borewell/farm pond) can apply under PM-KUSUM Component B for 60% subsidy (30% Central + 30% State) on solar water pumping systems."
    },
    {
        "schemeCode": "PMKSY-PDMC",
        "title": "PMKSY — Per Drop More Crop (Drip & Sprinkler Subsidy)",
        "level": "Central",
        "category": "Irrigation",
        "shortSummary": "Financial assistance of 55% for small/marginal farmers and 45% for others (up to 90% in Karnataka/some states) for drip and sprinkler micro-irrigation.",
        "benefitAmount": "45%–90% Micro-Irrigation Subsidy",
        "applyUrl": "https://pmksy.gov.in/",
        "deadlineText": "Open Year-Round (First Come First Served)",
        "allowedStates": "ALL",
        "minLandAcres": 0.25,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "Horticulture,Vegetables,Sugarcane,Cotton,Paddy,Groundnut,Maize,Pulses",
        "irrigationTypes": "Drip,Sprinkler,Borewell,Rainfed,Canal",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Apply through State Horticulture/Agriculture portal (e.g., KKISAN in Karnataka or MahaDBT in Maharashtra). 2. Choose registered micro-irrigation vendor and submit land RTC & water source proof. 3. Field inspection and DBT/vendor subsidy settlement.",
        "fullEligibilityText": "All farmers owning or cultivating agricultural/horticultural land with assured water source are eligible under Per Drop More Crop up to 5 hectares per beneficiary. Small and marginal farmers (up to 2 ha) receive higher subsidy rates (55% central norm; many states top up to 80%-90%)."
    },
    {
        "schemeCode": "KRISHI-BHAGYA",
        "title": "Krishi Bhagya Yojana (Karnataka Dryland Farm Pond Scheme)",
        "level": "State/ UT",
        "category": "Water Conservation",
        "shortSummary": "80%–90% subsidy package for rainfed Karnataka farmers covering Krishi Honda (farm pond), polythene lining, diesel/solar pump, and micro-irrigation.",
        "benefitAmount": "80% (Gen) / 90% (SC/ST) Package Subsidy",
        "applyUrl": "https://kkisan.karnataka.gov.in/",
        "deadlineText": "Seasonal Raitha Samparka Kendra Enrollment",
        "allowedStates": "Karnataka",
        "minLandAcres": 1.0,
        "landOwnership": "Owned",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "Rainfed,Drip,Sprinkler",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord,FRUITS_ID",
        "applicationSteps": "1. Register on Karnataka FRUITS portal (fruits.karnataka.gov.in) to get FID. 2. Visit nearest Raitha Samparka Kendra (RSK) or apply on KKISAN portal. 3. Submit RTC/Pahani, Aadhaar, and Caste Certificate (for 90% SC/ST subsidy).",
        "fullEligibilityText": "Dryland/rainfed farmers in Karnataka holding at least 1 acre of cultivable land in dry agro-climatic taluks are eligible for Krishi Bhagya. General category receives 80% subsidy and SC/ST farmers receive 90% subsidy for excavation of farm pond, tarpaulin/lining, pump set, and sprinkler/drip kit. Requires Karnataka FRUITS FID."
    },
    {
        "schemeCode": "RAITHA-SHAKTI",
        "title": "Karnataka Raitha Shakti (Farm Mechanization Diesel Subsidy)",
        "level": "State/ UT",
        "category": "Mechanization",
        "shortSummary": "Direct Benefit Transfer (DBT) of ₹250 per acre (up to 5 acres / ₹1,250) for diesel expenses used in agricultural machinery in Karnataka.",
        "benefitAmount": "₹250/acre (up to ₹1,250 DBT)",
        "applyUrl": "https://fruits.karnataka.gov.in/",
        "deadlineText": "Automatic via FRUITS Portal",
        "allowedStates": "Karnataka",
        "minLandAcres": 0.2,
        "landOwnership": "Owned",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord,FRUITS_ID",
        "applicationSteps": "1. Ensure your land parcels are linked to your FRUITS Farmer ID (FID) at fruits.karnataka.gov.in or local RSK. 2. Verify Aadhaar seeding of your bank account. 3. Subsidy is credited automatically via DBT without separate paperwork.",
        "fullEligibilityText": "All landholding farmers in Karnataka registered on the FRUITS portal with valid Aadhaar-seeded bank accounts are eligible for Raitha Shakti diesel subsidy at ₹250 per acre capped at 5 acres."
    },
    {
        "schemeCode": "YASHASWINI",
        "title": "Yashaswini Co-operative Farmers Health Insurance",
        "level": "State/ UT",
        "category": "Health & Welfare",
        "shortSummary": "Cashless surgical and hospital coverage up to ₹5 lakh per year for Karnataka co-operative society farmer members and their families.",
        "benefitAmount": "Up to ₹5,00,000 Cashless Cover",
        "applyUrl": "https://sahakara.karnataka.gov.in/",
        "deadlineText": "Annual Co-op Society Renewal",
        "allowedStates": "Karnataka",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,RationCard",
        "applicationSteps": "1. Approach your local Primary Agricultural Credit Co-operative Society (PACS) or Milk Society. 2. Provide Aadhaar & Ration Card of family members. 3. Pay nominal annual contribution (free/subsidized for SC/ST members).",
        "fullEligibilityText": "Members of rural agricultural, dairy, or fisheries co-operative societies in Karnataka and their families are eligible. Covers 1,650+ surgical and medical procedures at empaneled network hospitals up to ₹5 lakh per family per year."
    },
    {
        "schemeCode": "SHC",
        "title": "Soil Health Card (SHC) Scheme",
        "level": "Central",
        "category": "Soil & Advisory",
        "shortSummary": "Free laboratory testing of 12 soil parameters (N, P, K, pH, EC, OC, micronutrients) and personalized crop-wise fertilizer dosage advice.",
        "benefitAmount": "Free Soil Testing & Advisory Card",
        "applyUrl": "https://soilhealth.dac.gov.in/",
        "deadlineText": "Open Year-Round",
        "allowedStates": "ALL",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,LandRecord",
        "applicationSteps": "1. Contact nearest Krishi Vigyan Kendra (KVK), Soil Testing Lab, or RSK, or check soilhealth.dac.gov.in. 2. Submit soil sample with survey number & Aadhaar. 3. Download Soil Health Card or scan it in our Soil Advisory module.",
        "fullEligibilityText": "Every farmer across India regardless of land size or ownership status is eligible for free soil sampling and Soil Health Card generation once every 2 years to optimize NPK and micronutrient usage."
    },
    {
        "schemeCode": "PM-KMY",
        "title": "Pradhan Mantri Kisan Maan-Dhan Yojana (Farmer Pension)",
        "level": "Central",
        "category": "Pension & Security",
        "shortSummary": "Voluntary contributory pension scheme guaranteeing ₹3,000/month minimum pension after age 60 for small and marginal farmers (matching government contribution).",
        "benefitAmount": "₹3,000 / month Pension after age 60",
        "applyUrl": "https://maandhan.in/",
        "deadlineText": "Open for Farmers Aged 18–40",
        "allowedStates": "ALL",
        "minLandAcres": 0.01,
        "landOwnership": "Owned",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": 200000.0,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Visit maandhan.in or nearest Common Service Centre (CSC) with Aadhaar and savings bank/PM-KISAN account. 2. Monthly contribution ₹55–₹200 based on entry age (18–40 yrs), matched 1:1 by Central Govt.",
        "fullEligibilityText": "Small and marginal farmers holding up to 2 hectares (~4.94 acres) of cultivable land, aged between 18 and 40 years, and not covered under NPS/ESIC/EPFO are eligible. PM-KISAN beneficiaries can opt to deduct monthly contributions directly from PM-KISAN installments."
    },
    {
        "schemeCode": "NAMO-DRONE-DIDI",
        "title": "Namo Drone Didi (Women SHG Agri-Drone Subsidy)",
        "level": "Central",
        "category": "Women Empowerment & Tech",
        "shortSummary": "80% financial assistance up to ₹8 lakh to Women Self Help Groups (SHGs) for purchasing agricultural spraying drones to rent to farmers.",
        "benefitAmount": "80% Subsidy up to ₹8,00,000",
        "applyUrl": "https://www.myscheme.gov.in/schemes/ndd",
        "deadlineText": "Cluster Selection by SRLM / LFC",
        "allowedStates": "ALL",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "Women,SC,ST,OBC,General",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": True,
        "requiredDocuments": "Aadhaar,BankPassbook,SHGCertificate",
        "applicationSteps": "1. Register through your village NRLM/SRLM Women Self Help Group federation. 2. Nominate a qualified woman member (10+2 pass, age 18+) for DGCA Remote Pilot License training. 3. Remaining 20% can be funded via AIF loan with 3% interest subvention.",
        "fullEligibilityText": "Women Self Help Groups (SHGs) under DAY-NRLM in identified agricultural clusters are eligible for 80% capital subsidy up to ₹8 lakh per drone package including batteries and 15-day pilot & nutrient spraying training."
    },
    {
        "schemeCode": "AIF",
        "title": "Agriculture Infrastructure Fund (AIF)",
        "level": "Central",
        "category": "Infrastructure & Storage",
        "shortSummary": "Medium/long-term debt financing with 3% interest subvention and CGTMSE credit guarantee up to ₹2 crore for warehouses, cold storage, sorting, and processing units.",
        "benefitAmount": "3% Interest Subvention up to ₹2 Crore",
        "applyUrl": "https://agriinfra.dac.gov.in/",
        "deadlineText": "Open Until FY 2025–26 / Extended",
        "allowedStates": "ALL",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord,ProjectReport",
        "applicationSteps": "1. Register on agriinfra.dac.gov.in -> Beneficiary Registration. 2. Upload DPR (Detailed Project Report), land/lease proof, and KYC. 3. Choose lending bank for sanction with automatic 3% interest subvention.",
        "fullEligibilityText": "Individual farmers, FPOs, PACS, SHGs, agri-entrepreneurs, and startups building post-harvest management infrastructure (godowns, cold chains, grading/packing houses, primary processing, or custom hiring centers) are eligible."
    },
    {
        "schemeCode": "PKVY",
        "title": "Paramparagat Krishi Vikas Yojana (Organic Farming)",
        "level": "Central",
        "category": "Organic Farming",
        "shortSummary": "Financial assistance of ₹31,500 per hectare over 3 years (₹15,000/ha directly to farmer via DBT) for organic inputs, PGS certification, and marketing.",
        "benefitAmount": "₹31,500 / hectare (3 years)",
        "applyUrl": "https://pgsindia-ncof.gov.in/",
        "deadlineText": "Cluster Enrollment via State Agriculture Dept",
        "allowedStates": "ALL",
        "minLandAcres": 0.5,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "Paddy,Wheat,Vegetables,Horticulture,Pulses,Millets,Groundnut",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Form or join a 20-hectare farmer cluster through local Agriculture Office / KVK. 2. Register cluster on PGS-India portal (pgsindia-ncof.gov.in). 3. Receive DBT installments for organic manure, bio-pesticides, and residue testing.",
        "fullEligibilityText": "Farmers willing to adopt chemical-free natural/organic farming for a continuous 3-year period in clusters (up to 2 hectares per farmer) are eligible for DBT input assistance and free PGS-India organic certification."
    },
    {
        "schemeCode": "MIDH",
        "title": "Mission for Integrated Development of Horticulture (MIDH)",
        "level": "Central",
        "category": "Horticulture",
        "shortSummary": "40%–50% capital subsidy for fruit orchards, vegetable cultivation, polyhouses, shade nets, pack houses, and protected cultivation.",
        "benefitAmount": "40%–50% Horticulture Subsidy",
        "applyUrl": "https://midh.gov.in/",
        "deadlineText": "Annual State Horticulture Action Plan",
        "allowedStates": "ALL",
        "minLandAcres": 0.5,
        "landOwnership": "Owned",
        "socialCategories": "ALL",
        "cropCategories": "Horticulture,Vegetables,Fruits,Spices,Flowers",
        "irrigationTypes": "Drip,Sprinkler,Borewell",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
        "applicationSteps": "1. Apply via State Horticulture Portal (e.g., Horticulture Dept Karnataka / MahaDBT). 2. Submit land extract, quotation, and project estimate. 3. Receive subsidy post field verification.",
        "fullEligibilityText": "Individual horticulture growers, FPOs, and SHGs cultivating fruits, vegetables, flowers, spices, or setting up greenhouses/shade-net houses/packhouses are eligible for 40% to 50% assistance."
    },
    {
        "schemeCode": "ENAM",
        "title": "e-NAM (National Agriculture Market) Digital Mandi Registration",
        "level": "Central",
        "category": "Market & Trade",
        "shortSummary": "Zero-fee online registration enabling farmers to sell produce transparently across 1,389+ linked APMCs nationwide with direct online bank settlement.",
        "benefitAmount": "Zero Commission + Pan-India Buyers",
        "applyUrl": "https://www.enam.gov.in/web/",
        "deadlineText": "Open Year-Round",
        "allowedStates": "ALL",
        "minLandAcres": 0.0,
        "landOwnership": "ALL",
        "socialCategories": "ALL",
        "cropCategories": "ALL",
        "irrigationTypes": "ALL",
        "maxIncome": None,
        "womenPriority": False,
        "requiredDocuments": "Aadhaar,BankPassbook",
        "applicationSteps": "1. Visit enam.gov.in -> Registration -> Farmer, or download e-NAM Mobile App. 2. Select your State and nearest linked APMC mandi. 3. Enter Aadhaar & bank IFSC/account number to start e-bidding.",
        "fullEligibilityText": "Any farmer in India wishing to sell agricultural commodities through APMC mandis with transparent quality assaying, competitive e-auctions, and direct BHIM/NEFT payment settlement is eligible."
    }
]


def slug_to_code(slug: str, idx: int) -> str:
    cleaned = re.sub(r"[^A-Za-z0-9_-]", "", slug.upper())
    return (cleaned[:40] or f"AGRI-{idx}")


def build_dataset():
    schemes = list(FLAGSHIP_SCHEMES)
    seen_codes = {s["schemeCode"] for s in schemes}
    seen_titles = {s["title"].lower() for s in schemes}

    if os.path.exists(CSV_PATH):
        with open(CSV_PATH, encoding="utf-8") as f:
            reader = csv.DictReader(f)
            added = 0
            # Prioritize Karnataka, Nationwide, Maharashtra, Tamil Nadu, Uttar Pradesh, Gujarat, etc.
            priority_states = {"Karnataka", "Nationwide", "Maharashtra", "Tamil Nadu", "Uttar Pradesh", "Andhra Pradesh", "Telangana", "Gujarat", "Madhya Pradesh", "Rajasthan", "Punjab", "Haryana"}
            agri_rows = []
            for row in reader:
                sector = (row.get("sector") or "").lower()
                name = (row.get("name") or "").strip().strip('"').strip()
                audience = (row.get("audience") or "").lower()
                url = (row.get("url") or "").strip()
                if not name or not url:
                    continue
                if "agricultur" in sector and audience in ("person", "mixed", ""):
                    agri_rows.append(row)

            # Sort so priority states and higher doc completeness come first
            agri_rows.sort(
                key=lambda r: (
                    0 if (r.get("state") or "") in priority_states else 1,
                    -int(r.get("documentation_checks_passed") or 0),
                )
            )

            for idx, row in enumerate(agri_rows):
                if added >= 120:
                    break
                name = re.sub(r"\s+", " ", (row.get("name") or "").strip().strip('"'))
                if name.lower() in seen_titles:
                    continue
                slug = (row.get("slug") or "").strip()
                code = slug_to_code(slug, idx)
                if code in seen_codes:
                    code = f"{code[:34]}-{idx}"

                state = (row.get("state") or "Nationwide").strip()
                allowed_states = "ALL" if state.lower() in ("nationwide", "all", "") else state
                level = (row.get("level") or "State/ UT").strip()
                dept = (row.get("ministry_or_department") or "Agriculture Department").strip()
                beneficiaries = (row.get("beneficiaries") or "Individual Farmers").strip()
                url = (row.get("url") or "").strip()

                women_prio = any(k in name.lower() for k in ("women", "mahila", "didi", "stree"))
                crops = "ALL"
                if "paddy" in name.lower() or "rice" in name.lower():
                    crops = "Paddy"
                elif "cotton" in name.lower():
                    crops = "Cotton"
                elif "horticult" in name.lower() or "fruit" in name.lower() or "vegetable" in name.lower():
                    crops = "Horticulture,Vegetables"
                elif "sugarcane" in name.lower():
                    crops = "Sugarcane"

                summary = f"{level} scheme implemented by {dept} ({state}) supporting {beneficiaries.lower()} in the Agriculture & Rural sector."
                full_text = (
                    f"{name}. Level: {level}. Applicable State: {state}. "
                    f"Department/Ministry: {dept}. Target Beneficiaries: {beneficiaries}. "
                    f"Sector: Agriculture, Rural & Environment. Apply or check official details at {url}."
                )

                schemes.append({
                    "schemeCode": code,
                    "title": name[:240],
                    "level": level,
                    "category": "Agriculture & Rural",
                    "shortSummary": summary[:900],
                    "benefitAmount": "Subsidy / Financial Assistance (See Portal)",
                    "applyUrl": url[:240],
                    "deadlineText": "Check Official Portal Window",
                    "allowedStates": allowed_states,
                    "minLandAcres": 0.0,
                    "landOwnership": "ALL",
                    "socialCategories": "ALL",
                    "cropCategories": crops,
                    "irrigationTypes": "ALL",
                    "maxIncome": None,
                    "womenPriority": women_prio,
                    "requiredDocuments": "Aadhaar,BankPassbook,LandRecord",
                    "applicationSteps": f"1. Open the official scheme page ({url}). 2. Verify state/category eligibility and checklist. 3. Prepare Aadhaar, Bank Passbook, and Land Record (RTC/Patta). 4. Submit online via State Portal or nearest CSC/Raitha Samparka Kendra.",
                    "fullEligibilityText": full_text[:3500],
                })
                seen_codes.add(code)
                seen_titles.add(name.lower())
                added += 1

    os.makedirs(os.path.dirname(BACKEND_OUT), exist_ok=True)
    with open(BACKEND_OUT, "w", encoding="utf-8") as f:
        json.dump(schemes, f, ensure_ascii=False, indent=2)

    os.makedirs(os.path.dirname(FRONTEND_OUT), exist_ok=True)
    with open(FRONTEND_OUT, "w", encoding="utf-8") as f:
        f.write("// Auto-generated agricultural government schemes dataset (Flagship + India Schemes Register)\n")
        f.write("export const GOVERNMENT_SCHEMES = ")
        json.dump(schemes, f, ensure_ascii=False, indent=2)
        f.write(";\n")

    print(f"Generated {len(schemes)} schemes ->\n  Backend: {BACKEND_OUT}\n  Frontend: {FRONTEND_OUT}")


if __name__ == "__main__":
    build_dataset()
