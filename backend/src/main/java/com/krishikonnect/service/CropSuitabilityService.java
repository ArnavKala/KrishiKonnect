package com.krishikonnect.service;

import com.krishikonnect.dto.CropRecommendationDTO;
import com.krishikonnect.entity.CropRequirement;
import com.krishikonnect.entity.SoilParameters;
import com.krishikonnect.repository.CropRequirementRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Simple, explainable, rule-based suitability score. NOT an agronomically validated model.
 *
 *   score = weighted average of available components (pH, N, P, K; 0.25 each)
 *           × (0.5 + 0.5 × coverage)
 *
 * - pH component: 1.0 inside [minPh, maxPh], falls linearly to 0 at 1.5 pH units outside.
 * - N/P/K component: min(1, value / requirement).
 * - coverage = share of the 4 components that could be evaluated, so missing data lowers
 *   the score instead of being guessed. With no usable data, the score is 0.
 */
@Service
public class CropSuitabilityService {

    static final double WEIGHT = 0.25;
    static final double TOTAL_WEIGHT = 4 * WEIGHT;
    static final double PH_TOLERANCE = 1.5;

    private final CropRequirementRepository cropRequirementRepository;
    private final int topN;

    public CropSuitabilityService(
            CropRequirementRepository cropRequirementRepository,
            @Value("${app.suitability.top-n:5}") int topN) {
        this.cropRequirementRepository = cropRequirementRepository;
        this.topN = topN;
    }

    /** Returns the top-N candidate crops, best first. reason = rule-based note. */
    public List<CropRecommendationDTO> rankCrops(SoilParameters soil) {
        return cropRequirementRepository.findAll().stream()
                .map(crop -> evaluate(crop, soil))
                .sorted(Comparator.comparingDouble(CropRecommendationDTO::score).reversed()
                        .thenComparing(CropRecommendationDTO::crop))
                .limit(topN)
                .toList();
    }

    CropRecommendationDTO evaluate(CropRequirement crop, SoilParameters soil) {
        double weightUsed = 0;
        double weightedSum = 0;
        List<String> notes = new ArrayList<>();

        if (soil.getPh() != null && crop.getMinPh() != null && crop.getMaxPh() != null) {
            double s = phScore(soil.getPh(), crop.getMinPh(), crop.getMaxPh());
            weightUsed += WEIGHT;
            weightedSum += WEIGHT * s;
            notes.add(String.format(Locale.ROOT, "pH %.1f vs preferred %.1f-%.1f (%.0f%%)",
                    soil.getPh(), crop.getMinPh(), crop.getMaxPh(), s * 100));
        } else {
            notes.add("pH not evaluated");
        }

        double[] n = nutrient("N", soil.getNitrogen(), crop.getNitrogenRequirement(), notes);
        double[] p = nutrient("P", soil.getPhosphorus(), crop.getPhosphorusRequirement(), notes);
        double[] k = nutrient("K", soil.getPotassium(), crop.getPotassiumRequirement(), notes);
        for (double[] part : new double[][] {n, p, k}) {
            weightUsed += part[0];
            weightedSum += part[1];
        }

        double score = 0.0;
        if (weightUsed > 0) {
            double coverage = weightUsed / TOTAL_WEIGHT;
            score = (weightedSum / weightUsed) * (0.5 + 0.5 * coverage);
        }
        score = Math.round(score * 100.0) / 100.0;

        return new CropRecommendationDTO(crop.getCropName(), score, String.join("; ", notes));
    }

    private double phScore(double ph, double min, double max) {
        if (ph >= min && ph <= max) {
            return 1.0;
        }
        double distance = ph < min ? min - ph : ph - max;
        return Math.max(0.0, 1.0 - distance / PH_TOLERANCE);
    }

    /** Returns {weightUsed, weightedScore}; {0, 0} if the nutrient cannot be evaluated. */
    private double[] nutrient(String label, Double value, Double requirement, List<String> notes) {
        if (value == null || requirement == null || requirement <= 0) {
            notes.add(label + " not evaluated");
            return new double[] {0, 0};
        }
        double s = Math.min(1.0, value / requirement);
        notes.add(String.format(Locale.ROOT, "%s %.0f vs desired %.0f (%.0f%%)",
                label, value, requirement, s * 100));
        return new double[] {WEIGHT, WEIGHT * s};
    }
}
