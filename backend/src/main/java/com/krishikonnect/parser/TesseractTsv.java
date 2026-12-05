package com.krishikonnect.parser;

import java.util.ArrayList;
import java.util.List;

/** Reads Tesseract's TSV output (one row per word with bounding box) into {@link OcrWord}s and plain text. */
public final class TesseractTsv {

    public record Parsed(List<OcrWord> words, String text) {
    }

    private TesseractTsv() {
    }

    /**
     * @param tsv     output of "tesseract image stdout ... tsv"
     * @param yOffset added to every word's top coordinate (used to keep PDF pages apart)
     */
    public static Parsed parse(String tsv, int yOffset) {
        List<OcrWord> words = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        String lastLine = null;

        if (tsv == null || tsv.isBlank()) {
            return new Parsed(words, "");
        }
        for (String row : tsv.split("\n")) {
            String[] p = row.split("\t", -1);
            if (p.length < 12 || !"5".equals(p[0].trim())) {
                continue;                       // header, or not a word-level row
            }
            String word = p[11].trim();
            if (word.isEmpty()) {
                continue;
            }
            try {
                double conf = Double.parseDouble(p[10].trim());
                if (conf < 0) {
                    continue;
                }
                words.add(new OcrWord(word,
                        Integer.parseInt(p[6].trim()),
                        Integer.parseInt(p[7].trim()) + yOffset,
                        Integer.parseInt(p[8].trim()),
                        Integer.parseInt(p[9].trim()),
                        conf));
                String lineKey = p[2] + "/" + p[3] + "/" + p[4];
                if (lastLine != null && !lastLine.equals(lineKey)) {
                    text.append('\n');
                } else if (lastLine != null) {
                    text.append(' ');
                }
                text.append(word);
                lastLine = lineKey;
            } catch (NumberFormatException ignored) {
                // malformed row: skip it
            }
        }
        return new Parsed(words, text.toString());
    }
}
