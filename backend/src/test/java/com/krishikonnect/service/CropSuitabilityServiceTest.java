package com.krishikonnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.krishikonnect.dto.CropRecommendationDTO;
import com.krishikonnect.entity.CropRequirement;
import com.krishikonnect.entity.SoilParameters;
import com.krishikonnect.repository.CropRequirementRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CropSuitabilityServiceTest {

    @Mock
    private CropRequirementRepository repository;

    private CropSuitabilityService service;

    private CropRequirement wheat;
    private CropRequirement groundnut;

    @BeforeEach
    void setUp() {
        service = new CropSuitabilityService(repository, 5);
        wheat = CropRequirement.builder().cropName("Wheat").minPh(6.0).maxPh(7.5)
                .nitrogenRequirement(280.0).phosphorusRequirement(20.0).potassiumRequirement(150.0).build();
        groundnut = CropRequirement.builder().cropName("Groundnut").minPh(5.5).maxPh(6.5)
                .nitrogenRequirement(560.0).phosphorusRequirement(40.0).potassiumRequirement(150.0).build();
    }

    @Test
    void fullyMatchingSoilScoresOne() {
        SoilParameters soil = SoilParameters.builder().ph(6.8).nitrogen(280.0).phosphorus(22.0).potassium(310.0).build();

        CropRecommendationDTO result = service.evaluate(wheat, soil);

        assertThat(result.score()).isEqualTo(1.0);
    }

    @Test
    void partiallyMatchingSoilScoresBetweenZeroAndOne() {
        SoilParameters soil = SoilParameters.builder().ph(6.8).nitrogen(280.0).phosphorus(22.0).potassium(310.0).build();

        // pH 0.8 + N 0.5 + P 0.55 + K 1.0 → average 0.7125
        assertThat(service.evaluate(groundnut, soil).score()).isBetween(0.70, 0.72);
    }

    @Test
    void missingDataLowersScoreInsteadOfBeingInvented() {
        SoilParameters onlyPh = SoilParameters.builder().ph(6.8).build();

        // 1.0 × (0.5 + 0.5 × 0.25) = 0.625
        assertThat(service.evaluate(wheat, onlyPh).score()).isBetween(0.62, 0.64);
    }

    @Test
    void noUsableDataScoresZero() {
        assertThat(service.evaluate(wheat, new SoilParameters()).score()).isEqualTo(0.0);
    }

    @Test
    void phFarOutsideRangeScoresZeroForPhComponent() {
        SoilParameters acidic = SoilParameters.builder().ph(4.0).build();

        assertThat(service.evaluate(wheat, acidic).score()).isEqualTo(0.0);
    }

    @Test
    void rankCropsSortsBestFirst() {
        when(repository.findAll()).thenReturn(List.of(groundnut, wheat));
        SoilParameters soil = SoilParameters.builder().ph(6.8).nitrogen(280.0).phosphorus(22.0).potassium(310.0).build();

        List<CropRecommendationDTO> ranked = service.rankCrops(soil);

        assertThat(ranked).extracting(CropRecommendationDTO::crop).containsExactly("Wheat", "Groundnut");
    }
}
