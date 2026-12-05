package com.krishikonnect.dto;

import java.util.List;

public record AIRecommendationRequest(
        SoilParametersResponse soil,
        List<CropRecommendationDTO> candidateCrops,
        String region) {

    public AIRecommendationRequest(SoilParametersResponse soil, List<CropRecommendationDTO> candidateCrops) {
        this(soil, candidateCrops, null);
    }
}
