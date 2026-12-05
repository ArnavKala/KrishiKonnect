package com.krishikonnect.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AIRecommendationResponse(
        String soilSummary,
        List<CropRecommendationDTO> recommendations,
        List<String> fertilizerAdvice) {
}
