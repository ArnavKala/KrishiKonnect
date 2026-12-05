package com.krishikonnect.parser;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Prepares an image for Tesseract: grayscale + upscaling. Small screenshots and phone photos of
 * cards are far more accurate when enlarged (e.g. 736 px wide card: digits misread at 1x, correct at 3-4x).
 */
public final class ImagePreprocessor {

    private static final double MAX_SCALE = 4.0;
    private static final double MAX_WIDTH = 4800.0;

    private ImagePreprocessor() {
    }

    /**
     * Returns the scale factors to OCR at: a "normal" one that brings the image to about targetWidth
     * pixels, and a somewhat larger one (a second opinion for voting). Large images are not enlarged.
     */
    public static double[] chooseScales(int width, int targetWidth, boolean secondScale) {
        double a = clamp(targetWidth / (double) width, 1.0, MAX_SCALE);
        if (!secondScale) {
            return new double[] {a};
        }
        double b = Math.min(a * 1.33, Math.max(1.0, MAX_WIDTH / width));
        return Math.abs(b - a) < 0.05 ? new double[] {a} : new double[] {a, b};
    }

    public static BufferedImage toGrayScaled(BufferedImage src, double scale) {
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = out.createGraphics();
        try {
            g.setColor(Color.WHITE);                            // transparent PNG areas become white, not black
            g.fillRect(0, 0, w, h);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
