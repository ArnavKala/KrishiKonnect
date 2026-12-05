package com.krishikonnect.service;

import com.krishikonnect.exception.OCRException;
import com.krishikonnect.parser.ImagePreprocessor;
import com.krishikonnect.parser.OcrWord;
import com.krishikonnect.parser.TesseractTsv;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * OCR using the Tesseract command line executable.
 *
 * Accuracy on small screenshots / photos of multi-column Soil Health Cards depends heavily on the
 * image size, so each image is enlarged (grayscale, bicubic) and OCR'd in several passes:
 * two image scales x two Tesseract layout modes (6 = text block, 11 = sparse text). Every pass
 * returns words with bounding boxes; the layout parser pairs labels with values by position and
 * votes across the passes.
 *
 * PDFs: an embedded text layer is used if it looks like a soil report, otherwise the pages are
 * rendered to images with PDFBox and OCR'd the same way.
 */
@Service
@Slf4j
public class OCRService {

    private static final Pattern EMBEDDED_TEXT_HINT =
            Pattern.compile("nitrogen|phosphorus|potassium|organic\\s*carbon", Pattern.CASE_INSENSITIVE);

    /** Tesseract page segmentation modes used per scale: 6 = uniform block, 11 = sparse text. */
    private static final String[] LAYOUT_MODES = {"6", "11"};

    /** Keeps the words of different PDF pages far apart vertically so pages never get paired together. */
    private static final int PAGE_Y_SPACING = 1_000_000;

    private final String tesseractPath;
    private final String language;
    private final String psm;
    private final long timeoutSeconds;
    private final int pdfDpi;
    private final int pdfMaxPages;
    private final int targetWidth;

    public OCRService(
            @Value("${app.ocr.tesseract-path}") String tesseractPath,
            @Value("${app.ocr.language}") String language,
            @Value("${app.ocr.psm}") String psm,
            @Value("${app.ocr.timeout-seconds}") long timeoutSeconds,
            @Value("${app.ocr.pdf-dpi}") int pdfDpi,
            @Value("${app.ocr.pdf-max-pages}") int pdfMaxPages,
            @Value("${app.ocr.target-width:2200}") int targetWidth) {
        this.tesseractPath = tesseractPath;
        this.language = language;
        this.psm = psm;
        this.timeoutSeconds = timeoutSeconds;
        this.pdfDpi = pdfDpi;
        this.pdfMaxPages = pdfMaxPages;
        this.targetWidth = targetWidth;
    }

    /** MultipartFile → temporary file → Tesseract → raw text. */
    public String extractText(MultipartFile file) {
        Path temp = null;
        try {
            String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
            String suffix = original.contains(".") ? original.substring(original.lastIndexOf('.')) : ".bin";
            temp = Files.createTempFile("skc-upload-", suffix);
            file.transferTo(temp);
            return extractText(temp, file.getContentType());
        } catch (IOException e) {
            throw new OCRException("OCR_FAILED", "Unable to read the uploaded file for OCR.",
                    HttpStatus.UNPROCESSABLE_ENTITY, e);
        } finally {
            deleteQuietly(temp);
        }
    }

    /** OCR for a file that already exists on disk (text only). */
    public String extractText(Path file, String contentType) {
        return extract(file, contentType).text();
    }

    /** OCR for a file that already exists on disk: text plus word positions for the layout parser. */
    public OcrResult extract(Path file, String contentType) {
        log.info("OCR started");
        boolean pdf = "application/pdf".equalsIgnoreCase(contentType)
                || file.getFileName().toString().toLowerCase().endsWith(".pdf");

        OcrResult result = pdf ? extractFromPdf(file) : extractFromImage(file);
        String text = result.text() == null ? "" : result.text().replace("\u0000", "").strip();

        if (text.isEmpty()) {
            throw new OCRException("OCR_FAILED",
                    "Unable to extract text from the uploaded Soil Health Card.",
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }
        log.info("OCR completed: {} characters extracted, {} OCR passes", text.length(), result.wordPasses().size());
        return new OcrResult(text, result.wordPasses());
    }

    // ------------------------------------------------------------------ images

    private OcrResult extractFromImage(Path file) {
        BufferedImage image = null;
        try {
            image = ImageIO.read(file.toFile());
        } catch (IOException | RuntimeException e) {
            log.warn("Java could not decode the image ({}); letting Tesseract read the file directly", e.getMessage());
        }
        if (image == null) {
            // Format Java cannot decode: plain Tesseract on the original file (no layout parsing)
            return new OcrResult(runTesseract(file, psm, false), List.of());
        }
        return ocrImage(image, 0, true);
    }

    private OcrResult ocrImage(BufferedImage image, int pageIndex, boolean secondScale) {
        double[] scales = ImagePreprocessor.chooseScales(image.getWidth(), targetWidth, secondScale);
        List<List<OcrWord>> passes = new ArrayList<>();
        String text = null;

        for (double scale : scales) {
            Path png = null;
            try {
                png = Files.createTempFile("skc-ocr-", ".png");
                ImageIO.write(ImagePreprocessor.toGrayScaled(image, scale), "png", png.toFile());
                for (String mode : LAYOUT_MODES) {
                    TesseractTsv.Parsed parsed =
                            TesseractTsv.parse(runTesseract(png, mode, true), pageIndex * PAGE_Y_SPACING);
                    passes.add(parsed.words());
                    if (text == null) {
                        text = parsed.text();       // readable text comes from the first pass
                    }
                }
            } catch (IOException e) {
                throw new OCRException("OCR_FAILED", "Unable to prepare the image for OCR.",
                        HttpStatus.UNPROCESSABLE_ENTITY, e);
            } finally {
                deleteQuietly(png);
            }
        }
        return new OcrResult(text == null ? "" : text, passes);
    }

    // ------------------------------------------------------------------ PDFs

    private OcrResult extractFromPdf(Path file) {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            String embedded = new PDFTextStripper().getText(document);
            if (embedded != null && EMBEDDED_TEXT_HINT.matcher(embedded).find()) {
                log.info("Using embedded PDF text layer (no OCR needed)");
                return new OcrResult(embedded, List.of());
            }

            PDFRenderer renderer = new PDFRenderer(document);
            int pages = Math.min(document.getNumberOfPages(), pdfMaxPages);
            StringBuilder text = new StringBuilder();
            List<List<OcrWord>> merged = new ArrayList<>();
            for (int i = 0; i < pages; i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, pdfDpi, ImageType.GRAY);
                OcrResult page = ocrImage(image, i, false);     // PDF pages are already high resolution
                text.append(page.text()).append('\n');
                for (int p = 0; p < page.wordPasses().size(); p++) {
                    if (p >= merged.size()) {
                        merged.add(new ArrayList<>());
                    }
                    merged.get(p).addAll(page.wordPasses().get(p));
                }
            }
            return new OcrResult(text.toString(), merged);
        } catch (IOException e) {
            throw new OCRException("OCR_FAILED",
                    "Unable to read the PDF (it may be corrupted or password protected).",
                    HttpStatus.UNPROCESSABLE_ENTITY, e);
        }
    }

    // ------------------------------------------------------------------ Tesseract

    private String runTesseract(Path image, String pageSegMode, boolean tsv) {
        List<String> command = new ArrayList<>(List.of(
                tesseractPath, image.toAbsolutePath().toString(), "stdout", "-l", language, "--psm", pageSegMode));
        if (tsv) {
            command.add("tsv");     // one row per word with its bounding box
        }

        Process process;
        try {
            process = new ProcessBuilder(command).start();
        } catch (IOException e) {
            log.error("Could not start Tesseract using path '{}'", tesseractPath);
            throw new OCRException("TESSERACT_UNAVAILABLE",
                    "Tesseract OCR is not available. Install Tesseract and set the TESSERACT_PATH environment variable.",
                    HttpStatus.SERVICE_UNAVAILABLE, e);
        }

        CompletableFuture<String> stdout = CompletableFuture.supplyAsync(() -> readStream(process.getInputStream()));
        CompletableFuture<String> stderr = CompletableFuture.supplyAsync(() -> readStream(process.getErrorStream()));

        try {
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new OCRException("OCR_TIMEOUT", "OCR took too long and was cancelled.",
                        HttpStatus.GATEWAY_TIMEOUT);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            throw new OCRException("OCR_FAILED", "OCR was interrupted.",
                    HttpStatus.INTERNAL_SERVER_ERROR, e);
        }

        int exitCode = process.exitValue();
        String out = stdout.join();
        if (exitCode != 0) {
            log.error("Tesseract exited with code {}: {}", exitCode, stderr.join());
            throw new OCRException("OCR_ENGINE_ERROR",
                    "Tesseract failed to process the file. Check the Tesseract installation and language data.",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return out;
    }

    private String readStream(InputStream stream) {
        try (InputStream in = stream) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete temp file {}", path.getFileName());
        }
    }
}
