package com.krishikonnect.dto;

import com.krishikonnect.entity.SoilParameters;

public record SoilParametersResponse(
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

    public static SoilParametersResponse from(SoilParameters p) {
        return new SoilParametersResponse(
                p.getPh(),
                p.getNitrogen(),
                p.getPhosphorus(),
                p.getPotassium(),
                p.getOrganicCarbon(),
                p.getSulphur(),
                p.getZinc(),
                p.getIron(),
                p.getManganese(),
                p.getCopper(),
                p.getBoron());
    }
}
