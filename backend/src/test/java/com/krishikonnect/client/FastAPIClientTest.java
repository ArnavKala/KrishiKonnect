package com.krishikonnect.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.krishikonnect.dto.AIRecommendationRequest;
import com.krishikonnect.dto.AIRecommendationResponse;
import com.krishikonnect.dto.CropRecommendationDTO;
import com.krishikonnect.dto.SoilParametersResponse;
import com.krishikonnect.exception.AIServiceException;
import java.net.ConnectException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class FastAPIClientTest {

    private MockRestServiceServer server;
    private FastAPIClient client;
    private AIRecommendationRequest request;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8000");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new FastAPIClient(builder.build());

        SoilParametersResponse soil = new SoilParametersResponse(
                6.8, 280.0, 22.0, 310.0, 0.72, null, null, null, null, null, null);
        request = new AIRecommendationRequest(soil, List.of(new CropRecommendationDTO("Wheat", 0.91, null)));
    }

    @Test
    void returnsParsedResponse() {
        String body = """
                {"soilSummary":"Neutral soil.",
                 "recommendations":[{"crop":"Wheat","reason":"Good pH.","score":0.91}],
                 "fertilizerAdvice":["Consider a soil test."]}
                """;
        server.expect(requestTo("http://localhost:8000/predict"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.candidateCrops[0].crop").value("Wheat"))
                .andExpect(jsonPath("$.soil.ph").value(6.8))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        AIRecommendationResponse response = client.predict(request);

        assertThat(response.soilSummary()).isEqualTo("Neutral soil.");
        assertThat(response.recommendations()).hasSize(1);
        assertThat(response.recommendations().get(0).reason()).isEqualTo("Good pH.");
        assertThat(response.fertilizerAdvice()).containsExactly("Consider a soil test.");
        server.verify();
    }

    @Test
    void mapsConnectionFailureToServiceUnavailable() {
        server.expect(requestTo("http://localhost:8000/predict"))
                .andRespond(withException(new ConnectException("Connection refused")));

        assertThatThrownBy(() -> client.predict(request))
                .isInstanceOf(AIServiceException.class)
                .hasFieldOrPropertyWithValue("errorCode", "AI_SERVICE_UNAVAILABLE");
    }

    @Test
    void mapsServerErrorToAiServiceError() {
        server.expect(requestTo("http://localhost:8000/predict"))
                .andRespond(withServerError()
                        .body("{\"error\":\"QWEN_INFERENCE_FAILED\",\"message\":\"Model failed.\"}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.predict(request))
                .isInstanceOf(AIServiceException.class)
                .hasFieldOrPropertyWithValue("errorCode", "QWEN_INFERENCE_FAILED");
    }
}
