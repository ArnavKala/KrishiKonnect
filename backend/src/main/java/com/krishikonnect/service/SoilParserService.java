package com.krishikonnect.service;

import com.krishikonnect.entity.SoilParameters;
import com.krishikonnect.exception.SoilParsingException;
import com.krishikonnect.parser.SoilReportParser;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * OCR output → validated SoilParameters.
 * Parsing is deterministic and separate from the AI system.
 * Range checks double as OCR-error detection (e.g. "6.8" misread as "68").
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SoilParserService {

    private final SoilReportParser parser;

    /** Text-only parsing (line based). */
    public SoilParameters parse(String ocrText) {
        if (ocrText == null || ocrText.isBlank()) {
            throw new SoilParsingException("PARSING_FAILED", "No text available to parse.");
        }
        return finish(parser.parse(ocrText));
    }

    /** Parsing with word positions (layout aware, multi-pass voting) - used for uploaded cards. */
    public SoilParameters parse(OcrResult ocr) {
        if (ocr == null || ocr.text() == null || ocr.text().isBlank()) {
            throw new SoilParsingException("PARSING_FAILED", "No text available to parse.");
        }
        return finish(parser.parse(ocr.text(), ocr.wordPasses()));
    }

    private SoilParameters finish(SoilParameters p) {
        boolean anyCoreValue = p.getPh() != null || p.getNitrogen() != null
                || p.getPhosphorus() != null || p.getPotassium() != null;
        if (!anyCoreValue) {
            throw new SoilParsingException("PARSING_FAILED",
                    "Could not find pH, nitrogen, phosphorus or potassium values in the Soil Health Card. "
                            + "Please upload a clearer image or PDF.");
        }

        validate(p);
        logSummary(p);
        return p;
    }

    private void validate(SoilParameters p) {
        List<String> errors = new ArrayList<>();
        check(errors, "pH", p.getPh(), 0, 14);
        check(errors, "Nitrogen", p.getNitrogen(), 0, 2000);
        check(errors, "Phosphorus", p.getPhosphorus(), 0, 1000);
        check(errors, "Potassium", p.getPotassium(), 0, 5000);
        check(errors, "Organic carbon", p.getOrganicCarbon(), 0, 20);
        check(errors, "Sulphur", p.getSulphur(), 0, 500);
        check(errors, "Zinc", p.getZinc(), 0, 100);
        check(errors, "Iron", p.getIron(), 0, 500);
        check(errors, "Manganese", p.getManganese(), 0, 500);
        check(errors, "Copper", p.getCopper(), 0, 100);
        check(errors, "Boron", p.getBoron(), 0, 50);

        if (!errors.isEmpty()) {
            throw new SoilParsingException("INVALID_SOIL_VALUES",
                    "Extracted soil values are outside plausible ranges (possible OCR misread): "
                            + String.join("; ", errors));
        }
    }

    /** Validates manually entered soil parameters against both physical bounds and the Karnataka training dataset bounds. */
    public SoilParameters validateManual(SoilParameters p) {
        finish(p);

        List<String> outOfDataset = new ArrayList<>();
        checkTrainingRange(outOfDataset, "pH", p.getPh(), 5.2, 8.1, "");
        checkTrainingRange(outOfDataset, "Nitrogen (N)", p.getNitrogen(), 161.3, 295.0, " kg/ha");
        checkTrainingRange(outOfDataset, "Phosphorus (P)", p.getPhosphorus(), 14.1, 32.0, " kg/ha");
        checkTrainingRange(outOfDataset, "Potassium (K)", p.getPotassium(), 100.7, 420.0, " kg/ha");
        checkTrainingRange(outOfDataset, "Organic Carbon (OC)", p.getOrganicCarbon(), 0.38, 1.05, "%");
        checkTrainingRange(outOfDataset, "Sulphur (S)", p.getSulphur(), 11.0, 19.0, " ppm");
        checkTrainingRange(outOfDataset, "Zinc (Zn)", p.getZinc(), 0.45, 0.91, " ppm");
        checkTrainingRange(outOfDataset, "Iron (Fe)", p.getIron(), 3.1, 19.0, " ppm");
        checkTrainingRange(outOfDataset, "Manganese (Mn)", p.getManganese(), 3.5, 11.0, " ppm");
        checkTrainingRange(outOfDataset, "Copper (Cu)", p.getCopper(), 0.70, 1.40, " ppm");
        checkTrainingRange(outOfDataset, "Boron (B)", p.getBoron(), 0.44, 0.78, " ppm");

        if (!outOfDataset.isEmpty()) {
            throw new SoilParsingException("OUT_OF_TRAINING_RANGE",
                    String.join(" ", outOfDataset));
        }
        return p;
    }

    private void checkTrainingRange(
            List<String> errors, String name, Double value, double min, double max, String unit) {
        if (value != null && (value < min || value > max)) {
            errors.add(name + " = " + value + unit
                    + " cannot be considered as it is not in the Karnataka training dataset ("
                    + min + " to " + max + unit + ").");
        }
    }

    private void check(List<String> errors, String name, Double value, double min, double max) {
        if (value != null && (value < min || value > max)) {
            errors.add(name + " = " + value + " (expected " + min + " to " + max + ")");
        }
    }

    private void logSummary(SoilParameters p) {
        List<String> found = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        track(found, missing, "ph", p.getPh());
        track(found, missing, "nitrogen", p.getNitrogen());
        track(found, missing, "phosphorus", p.getPhosphorus());
        track(found, missing, "potassium", p.getPotassium());
        track(found, missing, "organicCarbon", p.getOrganicCarbon());
        track(found, missing, "sulphur", p.getSulphur());
        track(found, missing, "zinc", p.getZinc());
        track(found, missing, "iron", p.getIron());
        track(found, missing, "manganese", p.getManganese());
        track(found, missing, "copper", p.getCopper());
        track(found, missing, "boron", p.getBoron());
        log.info("Parsing completed. parsed={} notFound={}", found, missing);
    }

    private void track(List<String> found, List<String> missing, String name, Double value) {
        (value != null ? found : missing).add(name);
    }
}
