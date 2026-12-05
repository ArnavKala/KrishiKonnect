package com.krishikonnect.service;

import com.krishikonnect.client.FastAPIClient;
import com.krishikonnect.dto.AIRecommendationRequest;
import com.krishikonnect.dto.AIRecommendationResponse;
import com.krishikonnect.dto.CropRecommendationDTO;
import com.krishikonnect.dto.SoilParametersResponse;
import com.krishikonnect.exception.AIServiceException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the AI call and reconciles the result:
 * only backend candidate crops are returned, and scores always come from Spring Boot
 * (the model supplies explanations only).
 *
 * When the FastAPI Qwen service is offline and fallbackWhenUnavailable is true,
 * produces an honest, grounded summary strictly from the parsed soil values and
 * rule-based candidate notes without inventing missing parameters.
 */
@Service
@Slf4j
public class AIService {

    private static final String DISCLAIMER =
            "These suggestions are indicative only and are not professional agronomic advice. "
                    + "Please confirm with a local agriculture officer or soil testing laboratory before applying fertilizers.";

    private final FastAPIClient fastAPIClient;
    private final boolean fallbackWhenUnavailable;

    public AIService(
            FastAPIClient fastAPIClient,
            @Value("${app.ai.fallback-when-unavailable:true}") boolean fallbackWhenUnavailable) {
        this.fastAPIClient = fastAPIClient;
        this.fallbackWhenUnavailable = fallbackWhenUnavailable;
    }

    public AIRecommendationResponse getRecommendations(
            SoilParametersResponse soil, List<CropRecommendationDTO> candidates, String region) {

        log.info("AI request started ({} candidate crops, region='{}')", candidates.size(), region);
        try {
            AIRecommendationResponse raw = fastAPIClient.predict(new AIRecommendationRequest(soil, candidates, region));
            log.info("AI request completed");
            return reconcile(raw, candidates);
        } catch (AIServiceException ex) {
            if ("UNSUPPORTED_REGION".equals(ex.getErrorCode()) || !fallbackWhenUnavailable) {
                throw ex;
            }
            log.warn("FastAPI AI service unavailable ({}: {}). Falling back to rule-based summary.",
                    ex.getErrorCode(), ex.getMessage());
            return buildRuleBasedFallback(soil, candidates, region);
        }
    }

    public AIRecommendationResponse getRecommendations(
            SoilParametersResponse soil, List<CropRecommendationDTO> candidates) {
        return getRecommendations(soil, candidates, "Karnataka");
    }

    private AIRecommendationResponse reconcile(AIRecommendationResponse raw, List<CropRecommendationDTO> candidates) {
        Map<String, String> reasons = new HashMap<>();
        if (raw.recommendations() != null) {
            for (CropRecommendationDTO r : raw.recommendations()) {
                if (r != null && r.crop() != null && r.reason() != null && !r.reason().isBlank()) {
                    reasons.put(key(r.crop()), r.reason().trim());
                }
            }
        }

        List<CropRecommendationDTO> finalRecommendations = candidates.stream()
                .map(c -> new CropRecommendationDTO(
                        c.crop(),
                        c.score(),
                        reasons.getOrDefault(key(c.crop()), fallbackReason(c))))
                .toList();

        String summary = (raw.soilSummary() == null || raw.soilSummary().isBlank())
                ? "An AI-generated soil summary was not available."
                : raw.soilSummary().trim();
        List<String> advice = raw.fertilizerAdvice() == null ? List.of() : raw.fertilizerAdvice();

        return new AIRecommendationResponse(summary, finalRecommendations, advice);
    }

    private AIRecommendationResponse buildRuleBasedFallback(
            SoilParametersResponse soil, List<CropRecommendationDTO> candidates, String region) {

        List<String> observed = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        addObserved(observed, missing, "pH", soil.ph(), "");
        addObserved(observed, missing, "Nitrogen (N)", soil.nitrogen(), " kg/ha");
        addObserved(observed, missing, "Phosphorus (P)", soil.phosphorus(), " kg/ha");
        addObserved(observed, missing, "Potassium (K)", soil.potassium(), " kg/ha");
        addObserved(observed, missing, "Organic Carbon", soil.organicCarbon(), "%");

        StringBuilder summary = new StringBuilder();
        if (region != null && !region.isBlank()) {
            summary.append("Region: ").append(region).append(". ");
        }
        if (!observed.isEmpty()) {
            summary.append("Extracted soil values: ").append(String.join(", ", observed)).append(". ");
        }
        if (soil.ph() != null) {
            if (soil.ph() < 6.0) {
                summary.append("Soil pH is acidic; crops tolerant of slightly acidic soils score higher. ");
            } else if (soil.ph() > 7.5) {
                summary.append("Soil pH is alkaline; pH-tolerant crops are favored. ");
            } else {
                summary.append("Soil pH is in the near-neutral range suitable for a wide variety of Karnataka crops. ");
            }
        }
        if (!missing.isEmpty()) {
            summary.append("Not found on card: ").append(String.join(", ", missing)).append(". ");
        }
        summary.append("(Generated using rule-based backend analysis while the fine-tuned Qwen3 AI service is offline.)");

        List<CropRecommendationDTO> finalRecommendations = candidates.stream()
                .map(c -> new CropRecommendationDTO(c.crop(), c.score(), fallbackReason(c)))
                .toList();

        List<String> advice = new ArrayList<>();
        if (soil.ph() != null && soil.ph() < 6.0) {
            advice.add("Soil is acidic — discuss agricultural lime application rates with a local Karnataka soil lab.");
        } else if (soil.ph() != null && soil.ph() > 7.8) {
            advice.add("Soil is alkaline — consider gypsum or organic matter amendments after lab confirmation.");
        }
        if (soil.organicCarbon() != null && soil.organicCarbon() < 0.5) {
            advice.add("Organic carbon is below 0.5% — incorporate compost, farmyard manure (FYM), or green manure.");
        } else {
            advice.add("Maintain soil organic matter with well-decomposed compost or farmyard manure.");
        }
        if (soil.nitrogen() != null && soil.nitrogen() < 280) {
            advice.add("Available nitrogen is on the lower side — consider split nitrogen applications or legume intercropping.");
        }
        if (soil.phosphorus() != null && soil.phosphorus() < 20) {
            advice.add("Available phosphorus is modest — evaluate basal phosphorus support based on your chosen crop.");
        }
        if (soil.potassium() != null && soil.potassium() < 140) {
            advice.add("Available potassium is low — consider potash supplementation per crop requirement.");
        }
        advice.add(DISCLAIMER);

        return new AIRecommendationResponse(summary.toString().trim(), finalRecommendations, advice);
    }

    private void addObserved(List<String> observed, List<String> missing, String label, Double val, String unit) {
        if (val != null) {
            observed.add(String.format(Locale.ROOT, "%s = %.2f%s", label, val, unit));
        } else {
            missing.add(label);
        }
    }

    private String key(String crop) {
        return crop.trim().toLowerCase(Locale.ROOT);
    }

    private String fallbackReason(CropRecommendationDTO candidate) {
        return candidate.reason() != null
                ? "Rule-based assessment: " + candidate.reason()
                : "Ranked using the rule-based suitability score.";
    }
}
