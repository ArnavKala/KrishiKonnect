package com.krishikonnect.parser;

import com.krishikonnect.entity.SoilParameters;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Deterministic (regex based) extraction of soil values from raw OCR text.
 * No LLM is used. A value that is not found stays null - nothing is invented.
 *
 * Values must be on the same line as their label (this avoids picking up row numbers
 * from neighbouring table rows when a value is missing).
 */
@Component
public class SoilReportParser {

    private static final String START = "(?<![a-z0-9])";
    private static final String NUM = "(\\d{1,4}(?:[.,]\\d{1,3})?)(?!\\d)";
    // label [ (unit/symbol) ] [ value|content|level ] [ : = | - ] number
    private static final String FLEX_SEP =
            "[ \\t]*(?:\\([^)\\n]{0,30}\\))?[ \\t]*(?:value|content|level)?[ \\t]*[:=|\\-]?[ \\t]*";
    // short labels such as N, P, K, OC need an explicit ':' or '=' to avoid false matches
    private static final String STRICT_SEP =
            "[ \\t]*(?:\\([^)\\n]{0,30}\\))?[ \\t]*[:=][ \\t]*";

    private static final List<Pattern> PH = patterns("p[ \\t]?h", null);
    private static final List<Pattern> NITROGEN = patterns("nitrogen", "n");
    private static final List<Pattern> PHOSPHORUS = patterns("phosphorus|phosphorous|phosphate", "p");
    private static final List<Pattern> POTASSIUM = patterns("potassium|potash", "k");
    private static final List<Pattern> ORGANIC_CARBON = patterns("organic[ \\t]*carbon", "oc");
    private static final List<Pattern> SULPHUR = patterns("sulphur|sulfur", "s");
    private static final List<Pattern> ZINC = patterns("zinc", "zn");
    private static final List<Pattern> IRON = patterns("iron", "fe");
    private static final List<Pattern> MANGANESE = patterns("manganese", "mn");
    private static final List<Pattern> COPPER = patterns("copper", "cu");
    private static final List<Pattern> BORON = patterns("boron", "b");

    private final LayoutSoilParser layoutParser = new LayoutSoilParser();

    /**
     * Layout-aware parsing: values are located by their position next to / below their label, across
     * several OCR passes (voting). If the layout parser understood the card (found at least two values)
     * its result is used on its own - a line-based regex hit on a multi-column card is exactly how a
     * value gets attached to the wrong label, so it is not used to fill gaps. If the layout parser found
     * almost nothing (plain text report, PDF text layer), the line-based result is used instead.
     * Anything not found stays null.
     */
    public SoilParameters parse(String ocrText, List<List<OcrWord>> wordPasses) {
        SoilParameters fromText = parse(ocrText);
        if (wordPasses == null || wordPasses.isEmpty()) {
            return fromText;
        }
        Map<String, Double> v = layoutParser.parsePasses(wordPasses);
        SoilParameters fb = v.size() >= 2 ? null : fromText;
        return SoilParameters.builder()
                .ph(pick(v, "ph", fb == null ? null : fb.getPh()))
                .nitrogen(pick(v, "nitrogen", fb == null ? null : fb.getNitrogen()))
                .phosphorus(pick(v, "phosphorus", fb == null ? null : fb.getPhosphorus()))
                .potassium(pick(v, "potassium", fb == null ? null : fb.getPotassium()))
                .organicCarbon(pick(v, "organicCarbon", fb == null ? null : fb.getOrganicCarbon()))
                .sulphur(pick(v, "sulphur", fb == null ? null : fb.getSulphur()))
                .zinc(pick(v, "zinc", fb == null ? null : fb.getZinc()))
                .iron(pick(v, "iron", fb == null ? null : fb.getIron()))
                .manganese(pick(v, "manganese", fb == null ? null : fb.getManganese()))
                .copper(pick(v, "copper", fb == null ? null : fb.getCopper()))
                .boron(pick(v, "boron", fb == null ? null : fb.getBoron()))
                .build();
    }

    private Double pick(Map<String, Double> values, String key, Double fallback) {
        Double found = values.get(key);
        return found != null ? found : fallback;
    }

    public SoilParameters parse(String ocrText) {
        String text = normalize(ocrText);
        return SoilParameters.builder()
                .ph(extract(text, PH))
                .nitrogen(extract(text, NITROGEN))
                .phosphorus(extract(text, PHOSPHORUS))
                .potassium(extract(text, POTASSIUM))
                .organicCarbon(extract(text, ORGANIC_CARBON))
                .sulphur(extract(text, SULPHUR))
                .zinc(extract(text, ZINC))
                .iron(extract(text, IRON))
                .manganese(extract(text, MANGANESE))
                .copper(extract(text, COPPER))
                .boron(extract(text, BORON))
                .build();
    }

    String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String t = raw
                .replace('\u00A0', ' ')
                .replace('\uFF1A', ':')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace("\r", "")
                .toLowerCase(Locale.ROOT);
        t = t.replaceAll("[ \\t]+", " ");
        // common OCR slip: letter O instead of zero in "O.72"
        t = t.replaceAll("(?<![a-z0-9])o(?=[.,]\\d)", "0");
        return t;
    }

    private Double extract(String text, List<Pattern> patterns) {
        for (Pattern pattern : patterns) {
            Matcher m = pattern.matcher(text);
            if (m.find()) {
                try {
                    return Double.valueOf(m.group(1).replace(',', '.'));
                } catch (NumberFormatException ignored) {
                    // try next pattern
                }
            }
        }
        return null;
    }

    private static List<Pattern> patterns(String longNames, String shortNames) {
        Pattern longPattern = Pattern.compile(
                START + "(?:" + longNames + ")(?![a-z])" + FLEX_SEP + NUM);
        if (shortNames == null) {
            return List.of(longPattern);
        }
        Pattern shortPattern = Pattern.compile(
                START + "(?:" + shortNames + ")(?![a-z0-9])" + STRICT_SEP + NUM);
        return List.of(longPattern, shortPattern);
    }
}
