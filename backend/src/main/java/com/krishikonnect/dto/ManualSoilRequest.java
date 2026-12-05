package com.krishikonnect.dto;

import com.krishikonnect.entity.SoilParameters;

/**
 * Request payload for manual nutrient entry when no Soil Health Card is uploaded.
 * Null fields mean the parameter was not provided and will be marked NOT_FOUND.
 */
public record ManualSoilRequest(
        Double ph,
        Double nitrogen,
        Double phosphorus,
        Double potassium,
        Double organicCarbon,
        Double sulphur,
        Double zinc,
        Double iron,
        Double manganese,
        Double copper,
        Double boron) {

    public SoilParameters toEntity() {
        return SoilParameters.builder()
                .ph(ph)
                .nitrogen(nitrogen)
                .phosphorus(phosphorus)
                .potassium(potassium)
                .organicCarbon(organicCarbon)
                .sulphur(sulphur)
                .zinc(zinc)
                .iron(iron)
                .manganese(manganese)
                .copper(copper)
                .boron(boron)
                .build();
    }
}
