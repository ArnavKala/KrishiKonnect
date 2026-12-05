package com.krishikonnect.service;

import com.krishikonnect.exception.SoilParsingException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Verifies that an uploaded Soil Health Card belongs to a region within Karnataka.
 * Cards from other states or without an identifiable Karnataka region/district/PIN
 * are rejected with HTTP 422 UNSUPPORTED_REGION.
 */
@Component
public class KarnatakaRegionValidator {

    private static final Map<String, String> KARNATAKA_DISTRICTS = new LinkedHashMap<>();
    private static final Map<String, String> OUTSIDE_REGIONS = new LinkedHashMap<>();
    private static final Pattern KARNATAKA_PIN = Pattern.compile("(?<!\\d)(5[6-9]\\d{4})(?!\\d)");
    private static final Pattern NON_KA_PIN = Pattern.compile("(?<!\\d)([1-46-9]\\d{5}|5[0-5]\\d{4})(?!\\d)");

    static {
        // All 31 Karnataka districts + common alternate spellings and major towns
        registerKa("Bagalkot", "bagalkot", "bagalkote");
        registerKa("Ballari", "ballari", "bellary");
        registerKa("Belagavi", "belagavi", "belgaum");
        registerKa("Bengaluru Rural", "bengaluru rural", "bangalore rural");
        registerKa("Bengaluru Urban", "bengaluru", "bangalore", "bengaluru urban", "bangalore urban");
        registerKa("Bidar", "bidar");
        registerKa("Chamarajanagar", "chamarajanagar", "chamarajnagar");
        registerKa("Chikkaballapur", "chikkaballapur", "chikkaballapura", "chikballapur");
        registerKa("Chikkamagaluru", "chikkamagaluru", "chikmagalur");
        registerKa("Chitradurga", "chitradurga");
        registerKa("Dakshina Kannada", "dakshina kannada", "mangaluru", "mangalore");
        registerKa("Davanagere", "davanagere", "davangere");
        registerKa("Dharwad", "dharwad", "hubballi", "hubli");
        registerKa("Gadag", "gadag");
        registerKa("Hassan", "hassan");
        registerKa("Haveri", "haveri", "ranebennur");
        registerKa("Kalaburagi", "kalaburagi", "kalaburgi", "gulbarga", "kalburgi");
        registerKa("Kodagu", "kodagu", "madikeri", "coorg");
        registerKa("Kolar", "kolar");
        registerKa("Koppal", "koppal");
        registerKa("Mandya", "mandya");
        registerKa("Mysuru", "mysuru", "mysore");
        registerKa("Raichur", "raichur");
        registerKa("Ramanagara", "ramanagara", "ramanagaram");
        registerKa("Shivamogga", "shivamogga", "shimoga");
        registerKa("Tumakuru", "tumakuru", "tumkur");
        registerKa("Udupi", "udupi");
        registerKa("Uttara Kannada", "uttara kannada", "karwar", "sirsi");
        registerKa("Vijayanagara", "vijayanagara", "hosapete", "hospet");
        registerKa("Vijayapura", "vijayapura", "bijapur");
        registerKa("Yadgir", "yadgir", "yadgiri");

        // Non-Karnataka states & prominent non-Karnataka districts/cities
        registerOutside("Assam", "assam", "sonitpur", "balipara", "kamrup", "guwahati", "dibrugarh", "jorhat", "silchar");
        registerOutside("Maharashtra", "maharashtra", "pune", "nashik", "nagpur", "mumbai", "solapur", "kolhapur", "aurangabad", "satara", "sangli");
        registerOutside("Tamil Nadu", "tamil nadu", "tamilnadu", "chennai", "coimbatore", "madurai", "thanjavur", "salem", "tiruchirappalli", "vellore");
        registerOutside("Andhra Pradesh", "andhra pradesh", "vijayawada", "guntur", "visakhapatnam", "tirupati", "kurnool", "anantapur");
        registerOutside("Telangana", "telangana", "hyderabad", "warangal", "nizamabad", "karimnagar", "khammam");
        registerOutside("Kerala", "kerala", "thiruvananthapuram", "kochi", "palakkad", "kozhikode", "thrissur");
        registerOutside("Gujarat", "gujarat", "ahmedabad", "surat", "vadodara", "rajkot", "anand");
        registerOutside("Rajasthan", "rajasthan", "jaipur", "jodhpur", "udaipur", "kota", "bikaner");
        registerOutside("Punjab", "punjab", "ludhiana", "amritsar", "jalandhar", "patiala", "bathinda");
        registerOutside("Haryana", "haryana", "karnal", "hisar", "rohtak", "gurugram", "ambala");
        registerOutside("Uttar Pradesh", "uttar pradesh", "lucknow", "varanasi", "kanpur", "agra", "meerut", "prayagraj");
        registerOutside("Bihar", "bihar", "patna", "gaya", "bhagalpur", "muzaffarpur");
        registerOutside("Madhya Pradesh", "madhya pradesh", "bhopal", "indore", "jabalpur", "gwalior");
        registerOutside("Odisha", "odisha", "orissa", "bhubaneswar", "cuttack", "puri", "sambalpur");
        registerOutside("West Bengal", "west bengal", "kolkata", "bardhaman", "siliguri", "howrah");
        registerOutside("Jharkhand", "jharkhand", "ranchi", "jamshedpur", "dhanbad");
        registerOutside("Chhattisgarh", "chhattisgarh", "raipur", "bilaspur");
        registerOutside("Goa", "goa", "panaji", "margao");
        registerOutside("Uttarakhand", "uttarakhand", "dehradun", "haridwar");
        registerOutside("Himachal Pradesh", "himachal pradesh", "shimla", "solan");
    }

    private static void registerKa(String canonical, String... aliases) {
        for (String alias : aliases) {
            KARNATAKA_DISTRICTS.put(alias, canonical);
        }
    }

    private static void registerOutside(String canonical, String... aliases) {
        for (String alias : aliases) {
            OUTSIDE_REGIONS.put(alias, canonical);
        }
    }

    /**
     * Validates that OCR text identifies a region in Karnataka.
     *
     * @return normalized Karnataka region (e.g. "Kalaburagi, Karnataka")
     * @throws SoilParsingException with errorCode "UNSUPPORTED_REGION" if outside Karnataka or unverifiable
     */
    public String validateAndExtractRegion(String rawOcrText) {
        if (rawOcrText == null || rawOcrText.isBlank()) {
            throw new SoilParsingException("UNSUPPORTED_REGION",
                    "Could not detect a Karnataka region on this Soil Health Card. "
                            + "This fine-tuned Qwen3-1.7B Soil Analyzer only accepts Soil Health Cards from Karnataka.");
        }

        String normalized = normalize(rawOcrText);
        boolean mentionsKarnataka = containsWord(normalized, "karnataka");
        String kaDistrict = findFirstMatch(normalized, KARNATAKA_DISTRICTS);
        boolean hasKaPin = KARNATAKA_PIN.matcher(normalized).find();

        String outsideRegion = findFirstMatch(normalized, OUTSIDE_REGIONS);

        // If an outside state/region is detected and Karnataka is not explicitly present
        if (outsideRegion != null && !mentionsKarnataka && kaDistrict == null) {
            throw new SoilParsingException("UNSUPPORTED_REGION",
                    "Unsupported Soil Health Card region detected: '" + outsideRegion + "'. "
                            + "The fine-tuned Qwen3-1.7B model is trained exclusively on Karnataka Soil Health Cards "
                            + "and only accepts cards from Karnataka districts (e.g., Bengaluru, Mysuru, Kalaburagi, "
                            + "Raichur, Mandya, Belagavi, Kolar, Dharwad, Shivamogga, Tumakuru).");
        }

        if (!mentionsKarnataka && kaDistrict == null && !hasKaPin) {
            // Check if a non-Karnataka PIN code is present to give an even clearer error
            Matcher nonKaPin = NON_KA_PIN.matcher(normalized);
            String extra = nonKaPin.find() ? " (detected non-Karnataka PIN " + nonKaPin.group(1) + ")" : "";
            throw new SoilParsingException("UNSUPPORTED_REGION",
                    "Soil Health Card region is outside Karnataka or could not be verified as a Karnataka region"
                            + extra + ". Please upload a Soil Health Card issued for a district or address in Karnataka.");
        }

        if (kaDistrict != null) {
            return kaDistrict + ", Karnataka";
        }
        if (hasKaPin && !mentionsKarnataka) {
            Matcher m = KARNATAKA_PIN.matcher(normalized);
            if (m.find()) {
                return "Karnataka (PIN " + m.group(1) + ")";
            }
        }
        return "Karnataka";
    }

    private String normalize(String raw) {
        return raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String findFirstMatch(String normalized, Map<String, String> dictionary) {
        for (Map.Entry<String, String> entry : dictionary.entrySet()) {
            if (containsWord(normalized, entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private boolean containsWord(String text, String phrase) {
        Pattern p = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(phrase) + "(?![a-z0-9])");
        return p.matcher(text).find();
    }
}
