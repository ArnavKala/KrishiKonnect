package com.krishikonnect.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * extractionStatus tells, per soil parameter, whether the value was PARSED from the
 * OCR text or NOT_FOUND (OCR/parser could not find it). Missing values are never invented.
 */
public record SoilAnalysisResponse(
        Long analysisId,
        SoilParametersResponse soilParameters,
        List<CropRecommendationDTO> recommendations,
        String soilSummary,
        List<String> fertilizerAdvice,
        Map<String, String> extractionStatus,
        String region,
        LocalDateTime createdAt) {

    public SoilAnalysisResponse(
            Long analysisId,
            SoilParametersResponse soilParameters,
            List<CropRecommendationDTO> recommendations,
            String soilSummary,
            List<String> fertilizerAdvice,
            Map<String, String> extractionStatus,
            LocalDateTime createdAt) {
        this(analysisId, soilParameters, recommendations, soilSummary, fertilizerAdvice, extractionStatus, null, createdAt);
    }
}
