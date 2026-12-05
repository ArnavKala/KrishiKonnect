package com.krishikonnect.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Uses real Tesseract word boxes (TSV) of a multi-column Soil Health Card screenshot
 * (labels and values in a 3-column grid, RANGE lines next to the real values).
 */
class LayoutSoilParserTest {

    private static final Map<String, Double> EXPECTED = Map.ofEntries(
            Map.entry("ph", 7.1),
            Map.entry("nitrogen", 323.0),
            Map.entry("phosphorus", 43.0),
            Map.entry("potassium", 543.0),
            Map.entry("organicCarbon", 0.33),
            Map.entry("sulphur", 22.4),
            Map.entry("zinc", 0.31),
            Map.entry("iron", 3.25),
            Map.entry("manganese", 3.23),
            Map.entry("copper", 1.69),
            Map.entry("boron", 0.58));

    private final LayoutSoilParser parser = new LayoutSoilParser();

    private List<OcrWord> load(String name) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/ocr/" + name)) {
            assertThat(in).as("test resource " + name).isNotNull();
            return TesseractTsv.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), 0).words();
        }
    }

    @Test
    void pairsEveryValueWithItsLabelOnAMultiColumnCard() throws IOException {
        Map<String, Double> result = parser.parse(load("card_x3_psm6.tsv"));

        // includes values printed BELOW their label (phosphorus, potassium, manganese) and
        // ignores the "RANGE : 280 - 560" style reference numbers
        assertThat(result).isEqualTo(EXPECTED);
    }

    @Test
    void secondPassWithDifferentLayoutModeAgrees() throws IOException {
        assertThat(parser.parse(load("card_x4_psm11.tsv"))).isEqualTo(EXPECTED);
    }

    @Test
    void votingOutvotesOneBadOcrPass() throws IOException {
        // the noisy pass misreads potassium (343), zinc (31), manganese (323) and boron (2)
        Map<String, Double> noisy = parser.parse(load("card_x4_psm6_noisy.tsv"));
        assertThat(noisy).isNotEqualTo(EXPECTED);

        Map<String, Double> voted = parser.parsePasses(List.of(
                load("card_x4_psm6_noisy.tsv"),
                load("card_x3_psm6.tsv"),
                load("card_x3_psm11.tsv"),
                load("card_x4_psm11.tsv")));

        assertThat(voted).isEqualTo(EXPECTED);
    }

    @Test
    void readsSimpleSameRowLayoutAndLeavesMissingValuesOut() {
        List<OcrWord> words = List.of(
                new OcrWord("pH", 10, 10, 30, 20, 95),
                new OcrWord(":", 45, 10, 8, 20, 90),
                new OcrWord("6.8", 60, 10, 35, 20, 95),
                new OcrWord("Nitrogen", 10, 40, 90, 20, 95),
                new OcrWord(":", 105, 40, 8, 20, 90),
                new OcrWord("280", 120, 40, 40, 20, 95),
                new OcrWord("kg/ha", 165, 40, 50, 20, 95));

        Map<String, Double> result = parser.parse(words);

        assertThat(result).containsOnly(Map.entry("ph", 6.8), Map.entry("nitrogen", 280.0));
        assertThat(result).doesNotContainKey("phosphorus");     // not on the card -> not invented
    }

    @Test
    void dropsImplausibleValuesInsteadOfGuessing() {
        List<OcrWord> words = List.of(
                new OcrWord("pH", 10, 10, 30, 20, 95),
                new OcrWord("68", 60, 10, 30, 20, 95));          // 6.8 misread as 68

        assertThat(parser.parsePasses(List.of(words))).isEmpty();
    }
}
