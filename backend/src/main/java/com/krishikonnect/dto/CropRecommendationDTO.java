package com.krishikonnect.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Used both as a "candidate crop" sent to the AI service (reason = rule-based note, optional)
 * and as a final recommendation (reason = AI explanation).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record CropRecommendationDTO(String crop, Double score, String reason) {
}
