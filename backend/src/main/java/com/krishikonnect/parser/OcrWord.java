package com.krishikonnect.parser;

/**
 * One word recognised by OCR together with its bounding box (pixels).
 * Position data lets the layout parser pair a label with the value printed next to or below it,
 * which a plain text parser cannot do on multi-column Soil Health Cards.
 */
public record OcrWord(String text, int left, int top, int width, int height, double confidence) {

    public int right() {
        return left + width;
    }

    public double centerX() {
        return left + width / 2.0;
    }

    public double centerY() {
        return top + height / 2.0;
    }
}
