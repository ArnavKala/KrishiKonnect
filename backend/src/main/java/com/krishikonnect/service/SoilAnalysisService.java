package com.krishikonnect.service;

import com.krishikonnect.dto.AIRecommendationResponse;
import com.krishikonnect.dto.CropRecommendationDTO;
import com.krishikonnect.dto.ManualSoilRequest;
import com.krishikonnect.dto.SoilAnalysisResponse;
import com.krishikonnect.dto.SoilParametersResponse;
import com.krishikonnect.entity.Recommendation;
import com.krishikonnect.entity.SoilParameters;
import com.krishikonnect.entity.SoilReport;
import com.krishikonnect.exception.FileProcessingException;
import com.krishikonnect.exception.ResourceNotFoundException;
import com.krishikonnect.repository.RecommendationRepository;
import com.krishikonnect.repository.SoilReportRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * Pipeline: validate → store → OCR → parse → suitability → AI → persist → response.
 * No DB transaction is held open during OCR or the (slow) AI call.
 */
@Service
@Slf4j
public class SoilAnalysisService {

    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/jpg", "image/png", "application/pdf");

    private final OCRService ocrService;
    private final KarnatakaRegionValidator regionValidator;
    private final SoilParserService soilParserService;
    private final CropSuitabilityService cropSuitabilityService;
    private final AIService aiService;
    private final SoilReportRepository soilReportRepository;
    private final RecommendationRepository recommendationRepository;
    private final TransactionTemplate transactionTemplate;
    private final Path uploadDir;

    private record Saved(SoilReport report, List<Recommendation> recommendations) {
    }

    public SoilAnalysisService(
            OCRService ocrService,
            KarnatakaRegionValidator regionValidator,
            SoilParserService soilParserService,
            CropSuitabilityService cropSuitabilityService,
            AIService aiService,
            SoilReportRepository soilReportRepository,
            RecommendationRepository recommendationRepository,
            PlatformTransactionManager transactionManager,
            @Value("${app.upload.dir}") String uploadDir) {
        this.ocrService = ocrService;
        this.regionValidator = regionValidator;
        this.soilParserService = soilParserService;
        this.cropSuitabilityService = cropSuitabilityService;
        this.aiService = aiService;
        this.soilReportRepository = soilReportRepository;
        this.recommendationRepository = recommendationRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public SoilAnalysisResponse analyze(MultipartFile file) {
        String detectedType = validateAndDetect(file);
        String originalName = safeName(file.getOriginalFilename());
        log.info("Soil Health Card upload started: file='{}', size={} bytes, type={}",
                originalName, file.getSize(), detectedType);

        Path stored = storeFile(file, detectedType);
        try {
            OcrResult ocr = ocrService.extract(stored, detectedType);
            String rawText = ocr.text();
            String region = regionValidator.validateAndExtractRegion(rawText);
            SoilParameters parameters = soilParserService.parse(ocr);

            List<CropRecommendationDTO> candidates = cropSuitabilityService.rankCrops(parameters);
            if (candidates.isEmpty()) {
                throw new IllegalStateException("No crop requirements configured in the database.");
            }

            AIRecommendationResponse ai = aiService.getRecommendations(
                    SoilParametersResponse.from(parameters), candidates, region);

            Saved saved = persist(originalName, stored, rawText, region, parameters, ai);
            log.info("Analysis saved: id={}, region='{}'", saved.report().getId(), region);
            return toResponse(saved.report(), saved.recommendations());
        } catch (RuntimeException ex) {
            deleteQuietly(stored);
            throw ex;
        }
    }

    /**
     * Analyzes manually entered soil parameters (when no Soil Health Card is uploaded).
     * Assumes region is Karnataka and validates values against the Karnataka training dataset.
     */
    public SoilAnalysisResponse analyzeManual(ManualSoilRequest request) {
        if (request == null) {
            throw new FileProcessingException("INVALID_REQUEST", "Manual soil parameters payload is required.",
                    org.springframework.http.HttpStatus.BAD_REQUEST);
        }

        SoilParameters parameters = soilParserService.validateManual(request.toEntity());
        String region = "Karnataka (Manual Entry)";

        List<CropRecommendationDTO> candidates = cropSuitabilityService.rankCrops(parameters);
        if (candidates.isEmpty()) {
            throw new IllegalStateException("No crop requirements configured in the database.");
        }

        AIRecommendationResponse ai = aiService.getRecommendations(
                SoilParametersResponse.from(parameters), candidates, "Karnataka");

        List<String> adviceWithDisclaimer = new java.util.ArrayList<>(
                ai.fertilizerAdvice() == null ? List.of() : ai.fertilizerAdvice());
        String manualDisclaimer = "Manual Entry Notice: Region is assumed as Karnataka for this manual soil analysis. "
                + "Recommendations are generated from the Karnataka fine-tuned dataset and are indicative only — "
                + "please verify with a local Karnataka agriculture officer or Krishi Vigyan Kendra (KVK).";
        if (adviceWithDisclaimer.stream().noneMatch(a -> a != null && a.contains("Manual Entry Notice:"))) {
            adviceWithDisclaimer.add(manualDisclaimer);
        }

        AIRecommendationResponse enrichedAi = new AIRecommendationResponse(
                ai.soilSummary(), ai.recommendations(), adviceWithDisclaimer);

        String rawText = "MANUAL_ENTRY|region=Karnataka|values=" + SoilParametersResponse.from(parameters);
        Saved saved = persist("manual-entry.json", Paths.get("manual-entry"), rawText, region, parameters, enrichedAi);
        log.info("Manual soil analysis saved: id={}, region='{}'", saved.report().getId(), region);
        return toResponse(saved.report(), saved.recommendations());
    }

    @Transactional(readOnly = true)
    public SoilAnalysisResponse getAnalysis(Long id) {
        SoilReport report = soilReportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Soil analysis with id " + id + " was not found."));
        List<Recommendation> recommendations = recommendationRepository.findBySoilReportIdOrderByScoreDesc(id);
        return toResponse(report, recommendations);
    }

    @Transactional(readOnly = true)
    public List<SoilAnalysisResponse> getRecentAnalyses() {
        return soilReportRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(report -> toResponse(report,
                        recommendationRepository.findBySoilReportIdOrderByScoreDesc(report.getId())))
                .toList();
    }

    // ---------------------------------------------------------------- persistence

    private Saved persist(String fileName, Path stored, String rawText, String region,
                          SoilParameters parameters, AIRecommendationResponse ai) {
        String advice = ai.fertilizerAdvice() == null ? "" : ai.fertilizerAdvice().stream()
                .filter(Objects::nonNull)
                .map(a -> a.replace("\r", " ").replace("\n", " ").trim())
                .filter(a -> !a.isEmpty())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");

        Saved saved = transactionTemplate.execute(status -> {
            SoilReport report = SoilReport.builder()
                    .fileName(fileName)
                    .filePath(stored.toString())
                    .rawOcrText(rawText.replace("\u0000", ""))
                    .soilSummary(ai.soilSummary())
                    .fertilizerAdvice(advice)
                    .region(region)
                    .soilParameters(parameters)
                    .build();
            SoilReport savedReport = soilReportRepository.save(report);

            List<Recommendation> entities = ai.recommendations().stream()
                    .map(dto -> Recommendation.builder()
                            .soilReport(savedReport)
                            .cropName(dto.crop())
                            .score(dto.score())
                            .reason(dto.reason())
                            .build())
                    .toList();
            return new Saved(savedReport, recommendationRepository.saveAll(entities));
        });
        return Objects.requireNonNull(saved);
    }

    // ---------------------------------------------------------------- response mapping

    private SoilAnalysisResponse toResponse(SoilReport report, List<Recommendation> recommendations) {
        SoilParametersResponse soil = SoilParametersResponse.from(report.getSoilParameters());

        List<CropRecommendationDTO> recs = recommendations.stream()
                .sorted(Comparator.comparing(Recommendation::getScore,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(r -> new CropRecommendationDTO(r.getCropName(), r.getScore(), r.getReason()))
                .toList();

        List<String> advice = (report.getFertilizerAdvice() == null || report.getFertilizerAdvice().isBlank())
                ? List.of()
                : Arrays.stream(report.getFertilizerAdvice().split("\n")).filter(s -> !s.isBlank()).toList();

        return new SoilAnalysisResponse(
                report.getId(), soil, recs, report.getSoilSummary(), advice,
                extractionStatus(soil), report.getRegion(), report.getCreatedAt());
    }

    private Map<String, String> extractionStatus(SoilParametersResponse s) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("ph", status(s.ph()));
        m.put("nitrogen", status(s.nitrogen()));
        m.put("phosphorus", status(s.phosphorus()));
        m.put("potassium", status(s.potassium()));
        m.put("organicCarbon", status(s.organicCarbon()));
        m.put("sulphur", status(s.sulphur()));
        m.put("zinc", status(s.zinc()));
        m.put("iron", status(s.iron()));
        m.put("manganese", status(s.manganese()));
        m.put("copper", status(s.copper()));
        m.put("boron", status(s.boron()));
        return m;
    }

    private String status(Double value) {
        return value != null ? "PARSED" : "NOT_FOUND";
    }

    // ---------------------------------------------------------------- file handling

    private String validateAndDetect(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileProcessingException("EMPTY_FILE", "The uploaded file is empty.", HttpStatus.BAD_REQUEST);
        }
        String declared = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(declared)) {
            throw new FileProcessingException("UNSUPPORTED_FILE_TYPE",
                    "Unsupported file type. Please upload a JPG, JPEG, PNG or PDF file.",
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        String normalizedDeclared = declared.equals("image/jpg") ? "image/jpeg" : declared;
        String detected = sniff(file);
        if (detected == null || !detected.equals(normalizedDeclared)) {
            throw new FileProcessingException("UNSUPPORTED_FILE_TYPE",
                    "The file content does not match a valid JPG, PNG or PDF file.",
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        return detected;
    }

    /** Detects the real file type from its first bytes (magic numbers). */
    private String sniff(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] h = in.readNBytes(8);
            if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
                return "image/jpeg";
            }
            if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                    && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
                return "image/png";
            }
            if (h.length >= 4 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F') {
                return "application/pdf";
            }
            return null;
        } catch (IOException e) {
            throw new FileProcessingException("FILE_READ_ERROR", "Unable to read the uploaded file.",
                    HttpStatus.BAD_REQUEST, e);
        }
    }

    private Path storeFile(MultipartFile file, String contentType) {
        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            default -> ".pdf";
        };
        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(UUID.randomUUID() + extension).normalize();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target;
        } catch (IOException e) {
            throw new FileProcessingException("FILE_STORAGE_ERROR",
                    "Unable to store the uploaded file on the server.",
                    HttpStatus.INTERNAL_SERVER_ERROR, e);
        }
    }

    private String safeName(String original) {
        String name = (original == null || original.isBlank()) ? "upload" : original;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        return name.length() > 255 ? name.substring(0, 255) : name;
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete stored file {}", path.getFileName());
        }
    }
}
