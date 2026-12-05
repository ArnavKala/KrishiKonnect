package com.krishikonnect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.krishikonnect.exception.SoilParsingException;
import org.junit.jupiter.api.Test;

class KarnatakaRegionValidatorTest {

    private final KarnatakaRegionValidator validator = new KarnatakaRegionValidator();

    @Test
    void acceptsCardWithKarnatakaDistrictAndState() {
        String ocrText = """
                SOIL HEALTH CARD
                Center Name: Soil Health Centre, Kalaburagi
                Address: Karnataka, 585105, India
                pH: 7.35 Nitrogen: 118 kg/ha
                """;

        assertThat(validator.validateAndExtractRegion(ocrText)).isEqualTo("Kalaburagi, Karnataka");
    }

    @Test
    void acceptsCardWithKarnatakaDistrictOnly() {
        String ocrText = """
                District: Mandya
                pH: 6.4 Nitrogen: 260 kg/ha
                """;

        assertThat(validator.validateAndExtractRegion(ocrText)).isEqualTo("Mandya, Karnataka");
    }

    @Test
    void acceptsCardWithKarnatakaPinCode() {
        String ocrText = """
                Soil Testing Lab PIN 571401
                pH: 6.6 Nitrogen: 240 kg/ha
                """;

        assertThat(validator.validateAndExtractRegion(ocrText)).isEqualTo("Karnataka (PIN 571401)");
    }

    @Test
    void rejectsAssamCardWithClearRegionError() {
        String ocrText = """
                SOIL HEALTH CARD
                Village: Amolapam
                District: Sonitpur
                State: Assam
                pH: 6.52 Nitrogen: 245.5
                """;

        assertThatThrownBy(() -> validator.validateAndExtractRegion(ocrText))
                .isInstanceOf(SoilParsingException.class)
                .hasFieldOrPropertyWithValue("errorCode", "UNSUPPORTED_REGION")
                .hasMessageContaining("Assam")
                .hasMessageContaining("Karnataka");
    }

    @Test
    void rejectsCardWithNoRecognizableKarnatakaRegion() {
        String ocrText = "pH : 6.8\nNitrogen : 280 kg/ha\nPhosphorus : 22 kg/ha";

        assertThatThrownBy(() -> validator.validateAndExtractRegion(ocrText))
                .isInstanceOf(SoilParsingException.class)
                .hasFieldOrPropertyWithValue("errorCode", "UNSUPPORTED_REGION")
                .hasMessageContaining("Karnataka");
    }
}
