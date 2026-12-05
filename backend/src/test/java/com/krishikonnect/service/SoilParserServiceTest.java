package com.krishikonnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.krishikonnect.entity.SoilParameters;
import com.krishikonnect.exception.SoilParsingException;
import com.krishikonnect.parser.SoilReportParser;
import org.junit.jupiter.api.Test;

class SoilParserServiceTest {

    private final SoilParserService service = new SoilParserService(new SoilReportParser());

    @Test
    void parsesStandardReport() {
        String ocr = """
                pH : 6.8
                Nitrogen : 280 kg/ha
                Phosphorus : 22 kg/ha
                Potassium : 310 kg/ha
                Organic Carbon : 0.72 %
                """;

        SoilParameters p = service.parse(ocr);

        assertThat(p.getPh()).isEqualTo(6.8);
        assertThat(p.getNitrogen()).isEqualTo(280.0);
        assertThat(p.getPhosphorus()).isEqualTo(22.0);
        assertThat(p.getPotassium()).isEqualTo(310.0);
        assertThat(p.getOrganicCarbon()).isEqualTo(0.72);
        assertThat(p.getSulphur()).isNull();   // not in report → null, never invented
        assertThat(p.getZinc()).isNull();
    }

    @Test
    void toleratesOcrLabelVariations() {
        String ocr = "PH: 7.2\nN: 250\nP : 18\nK: 190\nOC: 0.6\nZn : 0.45 ppm";

        SoilParameters p = service.parse(ocr);

        assertThat(p.getPh()).isEqualTo(7.2);
        assertThat(p.getNitrogen()).isEqualTo(250.0);
        assertThat(p.getPhosphorus()).isEqualTo(18.0);
        assertThat(p.getPotassium()).isEqualTo(190.0);
        assertThat(p.getOrganicCarbon()).isEqualTo(0.6);
        assertThat(p.getZinc()).isEqualTo(0.45);
    }

    @Test
    void parsesTableRowsWithCommaDecimalsAndSymbols() {
        String ocr = """
                1 pH | 6,8 | Neutral
                2 Available Nitrogen (N) 280 Low
                3 Available Phosphorus (P) 22 Medium
                4 Available Potassium (K) 310 High
                5 Organic Carbon (OC) 0,72 %
                """;

        SoilParameters p = service.parse(ocr);

        assertThat(p.getPh()).isEqualTo(6.8);
        assertThat(p.getNitrogen()).isEqualTo(280.0);
        assertThat(p.getPhosphorus()).isEqualTo(22.0);
        assertThat(p.getPotassium()).isEqualTo(310.0);
        assertThat(p.getOrganicCarbon()).isEqualTo(0.72);
    }

    @Test
    void leavesMissingValuesNull() {
        SoilParameters p = service.parse("pH : 6.5");

        assertThat(p.getPh()).isEqualTo(6.5);
        assertThat(p.getNitrogen()).isNull();
        assertThat(p.getPhosphorus()).isNull();
        assertThat(p.getPotassium()).isNull();
        assertThat(p.getOrganicCarbon()).isNull();
    }

    @Test
    void failsWhenNothingCanBeParsed() {
        assertThatThrownBy(() -> service.parse("Government of India - Soil Health Card"))
                .isInstanceOf(SoilParsingException.class)
                .hasFieldOrPropertyWithValue("errorCode", "PARSING_FAILED");
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertThatThrownBy(() -> service.parse("pH : 68\nNitrogen : 280"))
                .isInstanceOf(SoilParsingException.class)
                .hasFieldOrPropertyWithValue("errorCode", "INVALID_SOIL_VALUES");
    }

    @Test
    void validateManualAcceptsValuesWithinKarnatakaTrainingDataset() {
        SoilParameters p = SoilParameters.builder()
                .ph(6.6).nitrogen(240.0).phosphorus(22.0).potassium(210.0).organicCarbon(0.55)
                .build();

        SoilParameters validated = service.validateManual(p);

        assertThat(validated.getPh()).isEqualTo(6.6);
        assertThat(validated.getSulphur()).isNull();
    }

    @Test
    void validateManualRejectsValuesOutsideKarnatakaTrainingDataset() {
        SoilParameters p = SoilParameters.builder()
                .ph(6.5).nitrogen(850.0).organicCarbon(4.5)
                .build();

        assertThatThrownBy(() -> service.validateManual(p))
                .isInstanceOf(SoilParsingException.class)
                .hasFieldOrPropertyWithValue("errorCode", "OUT_OF_TRAINING_RANGE")
                .hasMessageContaining("cannot be considered as it is not in the Karnataka training dataset")
                .hasMessageContaining("Nitrogen (N)")
                .hasMessageContaining("Organic Carbon (OC)");
    }

    @Test
    void validateManualRequiresAtLeastOneCoreParameter() {
        SoilParameters p = SoilParameters.builder().zinc(0.65).build();

        assertThatThrownBy(() -> service.validateManual(p))
                .isInstanceOf(SoilParsingException.class)
                .hasFieldOrPropertyWithValue("errorCode", "PARSING_FAILED");
    }
}
