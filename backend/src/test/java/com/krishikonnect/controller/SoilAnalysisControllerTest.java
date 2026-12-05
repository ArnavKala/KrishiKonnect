package com.krishikonnect.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.krishikonnect.dto.CropRecommendationDTO;
import com.krishikonnect.dto.SoilAnalysisResponse;
import com.krishikonnect.dto.SoilParametersResponse;
import com.krishikonnect.exception.FileProcessingException;
import com.krishikonnect.exception.ResourceNotFoundException;
import com.krishikonnect.exception.SoilParsingException;
import com.krishikonnect.service.SoilAnalysisService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SoilAnalysisController.class)
class SoilAnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SoilAnalysisService soilAnalysisService;

    private SoilAnalysisResponse sampleResponse() {
        return new SoilAnalysisResponse(
                1L,
                new SoilParametersResponse(6.8, 280.0, 22.0, 310.0, 0.72, null, null, null, null, null, null),
                List.of(new CropRecommendationDTO("Wheat", 1.0, "Suitable soil pH and nutrients.")),
                "Neutral soil with adequate NPK.",
                List.of("Confirm doses with a local agriculture officer."),
                Map.of("ph", "PARSED", "sulphur", "NOT_FOUND"),
                LocalDateTime.now());
    }

    @Test
    void healthReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void analyzeReturnsStructuredResponse() throws Exception {
        when(soilAnalysisService.analyze(any())).thenReturn(sampleResponse());
        MockMultipartFile file = new MockMultipartFile("file", "card.png", "image/png", new byte[] {1, 2, 3});

        mockMvc.perform(multipart("/api/soil/analyze").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId").value(1))
                .andExpect(jsonPath("$.soilParameters.ph").value(6.8))
                .andExpect(jsonPath("$.soilParameters.sulphur").doesNotExist())
                .andExpect(jsonPath("$.recommendations[0].crop").value("Wheat"))
                .andExpect(jsonPath("$.extractionStatus.sulphur").value("NOT_FOUND"));
    }

    @Test
    void analyzeReturnsJsonErrorForUnsupportedFile() throws Exception {
        when(soilAnalysisService.analyze(any())).thenThrow(new FileProcessingException(
                "UNSUPPORTED_FILE_TYPE", "Unsupported file type.", HttpStatus.UNSUPPORTED_MEDIA_TYPE));
        MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes());

        mockMvc.perform(multipart("/api/soil/analyze").file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("UNSUPPORTED_FILE_TYPE"))
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void missingFileReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/soil/analyze"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("FILE_MISSING"));
    }

    @Test
    void getUnknownAnalysisReturnsNotFound() throws Exception {
        when(soilAnalysisService.getAnalysis(99L)).thenThrow(new ResourceNotFoundException("not found"));

        mockMvc.perform(get("/api/soil/analysis/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void analyzeManualReturnsKarnatakaResponse() throws Exception {
        SoilAnalysisResponse manualResp = new SoilAnalysisResponse(
                2L,
                new SoilParametersResponse(6.5, 240.0, 22.0, 210.0, 0.55, null, null, null, null, null, null),
                List.of(new CropRecommendationDTO("Ragi", 0.98, "Suitable for Karnataka.")),
                "In Karnataka, soil is near neutral.",
                List.of("Manual Entry Notice: Region is assumed as Karnataka."),
                Map.of("ph", "PARSED", "sulphur", "NOT_FOUND"),
                "Karnataka (Manual Entry)",
                LocalDateTime.now());
        when(soilAnalysisService.analyzeManual(any())).thenReturn(manualResp);

        mockMvc.perform(post("/api/soil/analyze-manual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ph\":6.5,\"nitrogen\":240,\"phosphorus\":22,\"potassium\":210,\"organicCarbon\":0.55}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisId").value(2))
                .andExpect(jsonPath("$.region").value("Karnataka (Manual Entry)"))
                .andExpect(jsonPath("$.recommendations[0].crop").value("Ragi"));
    }

    @Test
    void analyzeManualRejectsOutOfTrainingDatasetRange() throws Exception {
        when(soilAnalysisService.analyzeManual(any())).thenThrow(new SoilParsingException(
                "OUT_OF_TRAINING_RANGE",
                "Nitrogen (N) = 900.0 kg/ha cannot be considered as it is not in the Karnataka training dataset."));

        mockMvc.perform(post("/api/soil/analyze-manual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ph\":6.5,\"nitrogen\":900}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("OUT_OF_TRAINING_RANGE"));
    }
}
