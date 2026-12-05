package com.krishikonnect.parser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Position-based (deterministic, no LLM) extraction of soil values from OCR words with bounding boxes.
 *
 * Soil Health Cards are usually laid out as a grid of "cells" (label, value, unit, RANGE ...). Reading
 * the OCR text line by line mixes the columns, so values get attached to the wrong label. Here each
 * measurement is found geometrically:
 *   - a label word (e.g. NITROGEN) or its symbol (e.g. "(N)") is an anchor;
 *   - the value is the nearest number on the same row to the right of the anchor, or just below it
 *     inside the same cell;
 *   - numbers printed right after a "RANGE" label are reference ranges and are ignored;
 *   - every number is used for at most one parameter.
 *
 * parsePasses() runs this on several OCR passes (different image scales / layout modes) and votes,
 * discarding implausible values, so a single misread pass cannot corrupt the result.
 * A value that cannot be found is simply absent from the result - nothing is invented.
 */
public class LayoutSoilParser {

    private record Key(List<String> names, List<String> symbols) {
    }

    private record Num(OcrWord word, double value) {
    }

    private record Pair(double score, String param, int numIndex) {
    }

    private static final Map<String, Key> KEYS = new LinkedHashMap<>();

    static {
        KEYS.put("ph", new Key(List.of("ph"), List.of("(ph)", "(pt)", "(pil)")));
        KEYS.put("nitrogen", new Key(List.of("nitrogen"), List.of("(n)")));
        KEYS.put("phosphorus", new Key(List.of("phosphorus", "phosphorous", "phosphate"), List.of("(p)")));
        KEYS.put("potassium", new Key(List.of("potassium", "potash"), List.of("(k)")));
        KEYS.put("organicCarbon", new Key(List.of("carbon"), List.of("(oc)")));
        KEYS.put("sulphur", new Key(List.of("sulphur", "sulfur"), List.of("(s)")));
        KEYS.put("zinc", new Key(List.of("zinc"), List.of("(zn)")));
        KEYS.put("iron", new Key(List.of("iron"), List.of("(fe)")));
        KEYS.put("manganese", new Key(List.of("manganese"), List.of("(mn)")));
        KEYS.put("copper", new Key(List.of("copper"), List.of("(cu)")));
        KEYS.put("boron", new Key(List.of("boron"), List.of("(b)")));
    }

    /** Plausible ranges [min, max] - keep in sync with SoilParserService.validate(). */
    private static final Map<String, double[]> LIMITS = new LinkedHashMap<>();

    static {
        LIMITS.put("ph", new double[] {0, 14});
        LIMITS.put("nitrogen", new double[] {0, 2000});
        LIMITS.put("phosphorus", new double[] {0, 1000});
        LIMITS.put("potassium", new double[] {0, 5000});
        LIMITS.put("organicCarbon", new double[] {0, 20});
        LIMITS.put("sulphur", new double[] {0, 500});
        LIMITS.put("zinc", new double[] {0, 100});
        LIMITS.put("iron", new double[] {0, 500});
        LIMITS.put("manganese", new double[] {0, 500});
        LIMITS.put("copper", new double[] {0, 100});
        LIMITS.put("boron", new double[] {0, 50});
    }

    // number, optionally followed by a glued unit such as "ppm" or "%"
    private static final Pattern NUM = Pattern.compile("^(\\d{1,4}(?:[.,]\\d{1,3})?)(?:[a-z/%]{0,6})$",
            Pattern.CASE_INSENSITIVE);

    private static final String EDGE_PUNCT = "^[()\\[\\]:|]+|[()\\[\\]:|]+$";

    /** Parses several OCR passes and votes per parameter. Result only contains values that were found. */
    public Map<String, Double> parsePasses(List<List<OcrWord>> passes) {
        Map<String, Map<Double, Integer>> votes = new LinkedHashMap<>();
        for (List<OcrWord> pass : passes) {
            for (Map.Entry<String, Double> e : parse(pass).entrySet()) {
                double[] lim = LIMITS.get(e.getKey());
                if (e.getValue() < lim[0] || e.getValue() > lim[1]) {
                    continue;                                   // implausible OCR misread: ignore this pass's value
                }
                votes.computeIfAbsent(e.getKey(), k -> new LinkedHashMap<>()).merge(e.getValue(), 1, Integer::sum);
            }
        }
        Map<String, Double> result = new LinkedHashMap<>();
        for (String param : KEYS.keySet()) {
            Map<Double, Integer> counts = votes.get(param);
            if (counts == null) {
                continue;
            }
            Double best = null;
            int bestCount = 0;
            for (Map.Entry<Double, Integer> c : counts.entrySet()) {   // insertion order = earlier pass wins ties
                if (c.getValue() > bestCount) {
                    best = c.getKey();
                    bestCount = c.getValue();
                }
            }
            result.put(param, best);
        }
        return result;
    }

    /** Parses a single OCR pass. */
    public Map<String, Double> parse(List<OcrWord> words) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (words == null || words.isEmpty()) {
            return out;
        }

        double h = medianHeight(words);

        List<OcrWord> rangeLabels = new ArrayList<>();
        for (OcrWord w : words) {
            if (w.text().toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "").equals("range")) {
                rangeLabels.add(w);
            }
        }

        List<Num> nums = new ArrayList<>();
        for (OcrWord w : words) {
            Matcher m = NUM.matcher(w.text().replaceAll(EDGE_PUNCT, ""));
            if (!m.matches()) {
                continue;
            }
            if (followsRangeLabel(w, rangeLabels, h)) {
                continue;                                       // reference range, not a measurement
            }
            nums.add(new Num(w, Double.parseDouble(m.group(1).replace(',', '.'))));
        }

        List<Pair> pairs = new ArrayList<>();
        for (Map.Entry<String, Key> entry : KEYS.entrySet()) {
            String param = entry.getKey();
            Key key = entry.getValue();
            for (OcrWord a : words) {
                if (!isAnchor(a, key)) {
                    continue;
                }
                for (int i = 0; i < nums.size(); i++) {
                    Double score = score(a, nums.get(i).word(), h);
                    if (score != null) {
                        pairs.add(new Pair(score, param, i));
                    }
                }
            }
        }

        pairs.sort(Comparator.comparingDouble(Pair::score));      // stable: ties keep insertion order
        boolean[] used = new boolean[nums.size()];
        for (Pair p : pairs) {
            if (out.containsKey(p.param()) || used[p.numIndex()]) {
                continue;
            }
            out.put(p.param(), nums.get(p.numIndex()).value());
            used[p.numIndex()] = true;
        }
        return out;
    }

    // ------------------------------------------------------------------ geometry

    /** Lower score = better pairing; null = this number cannot belong to this anchor. */
    private Double score(OcrWord a, OcrWord n, double h) {
        double dy = n.centerY() - a.centerY();
        double s;
        if (Math.abs(dy) <= 0.7 * h && n.left() >= a.left() - 0.5 * h) {
            // same row, to the right of the label/symbol
            double gap = Math.max(0, n.left() - a.right()) / h;
            if (gap > 10) {
                return null;
            }
            s = gap;
        } else if (dy > 0.7 * h && dy <= 3 * h && n.left() <= a.right() + 2 * h && n.left() >= a.left() - 10 * h) {
            // below the label, inside the same cell
            s = 3 + dy / h + 0.1 * Math.abs(n.centerX() - a.centerX()) / h;
        } else {
            return null;
        }
        if (n.text().contains(".")) {
            s -= 0.3;                                           // decimals are more likely real readings
        }
        return s + (100 - n.confidence()) / 1000.0;
    }

    private boolean followsRangeLabel(OcrWord n, List<OcrWord> rangeLabels, double h) {
        for (OcrWord r : rangeLabels) {
            double gap = n.left() - r.right();
            if (Math.abs(r.centerY() - n.centerY()) <= 0.7 * h && gap >= 0 && gap <= 6 * h) {
                return true;
            }
        }
        return false;
    }

    private double medianHeight(List<OcrWord> words) {
        double[] hs = words.stream().mapToDouble(OcrWord::height).sorted().toArray();
        int mid = hs.length / 2;
        double h = hs.length % 2 == 1 ? hs[mid] : (hs[mid - 1] + hs[mid]) / 2.0;
        return Math.max(h, 8);
    }

    // ------------------------------------------------------------------ label matching

    private boolean isAnchor(OcrWord w, Key key) {
        for (String name : key.names()) {
            if (nameMatches(w.text(), name)) {
                return true;
            }
        }
        String sym = w.text().toLowerCase(Locale.ROOT).replaceAll("[^a-z()]", "");
        return key.symbols().contains(sym);
    }

    private boolean nameMatches(String token, String keyword) {
        String t = token.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (t.isEmpty()) {
            return false;
        }
        if (keyword.equals("ph")) {
            return t.equals("ph");
        }
        if (t.equals(keyword)) {
            return true;
        }
        if (keyword.length() >= 7 && t.length() >= 5 && keyword.startsWith(t)) {
            return true;                                        // truncated by OCR, e.g. "NITROG"
        }
        return keyword.length() >= 5
                && Math.abs(t.length() - keyword.length()) <= 2
                && levenshtein(t, keyword) <= (keyword.length() >= 8 ? 2 : 1);
    }

    private int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(prev[j] + 1, cur[j - 1] + 1), prev[j - 1] + cost);
            }
            prev = cur;
        }
        return prev[b.length()];
    }
}
