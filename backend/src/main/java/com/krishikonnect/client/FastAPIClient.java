package com.krishikonnect.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishikonnect.dto.AIRecommendationRequest;
import com.krishikonnect.dto.AIRecommendationResponse;
import com.krishikonnect.exception.AIServiceException;
import java.net.SocketTimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * HTTP client for the FastAPI AI service. Spring Boot does not know (or care) which
 * Qwen model (base or fine-tuned) is behind POST /predict.
 */
@Component
@Slf4j
public class FastAPIClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient restClient;

    public FastAPIClient(@Qualifier("fastApiRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public AIRecommendationResponse predict(AIRecommendationRequest request) {
        try {
            AIRecommendationResponse response = restClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AIRecommendationResponse.class);

            if (response == null) {
                throw new AIServiceException("AI_EMPTY_RESPONSE",
                        "The AI service returned an empty response.", HttpStatus.BAD_GATEWAY);
            }
            return response;

        } catch (ResourceAccessException ex) {
            if (isReadTimeout(ex)) {
                log.error("AI service read timeout: {}", ex.getMessage());
                throw new AIServiceException("AI_SERVICE_TIMEOUT",
                        "The AI service took too long to respond. Please try again.",
                        HttpStatus.GATEWAY_TIMEOUT, ex);
            }
            log.error("AI service unreachable: {}", ex.getMessage());
            throw new AIServiceException("AI_SERVICE_UNAVAILABLE",
                    "The AI service is currently unavailable. Please try again later.",
                    HttpStatus.SERVICE_UNAVAILABLE, ex);

        } catch (RestClientResponseException ex) {
            String body = ex.getResponseBodyAsString();
            int status = ex.getStatusCode().value();
            log.error("AI service returned HTTP {}: {}", status, abbreviate(body));
            String code = readField(body, "error");
            String message = readField(body, "message");
            if (code == null) {
                code = status >= 500 ? "AI_SERVICE_ERROR" : "AI_REQUEST_REJECTED";
            }
            if (message == null) {
                message = "The AI service failed to generate recommendations.";
            }
            HttpStatus mappedStatus = (status == 422 && "UNSUPPORTED_REGION".equals(code))
                    ? HttpStatus.UNPROCESSABLE_ENTITY
                    : HttpStatus.BAD_GATEWAY;
            throw new AIServiceException(code, message, mappedStatus, ex);

        } catch (RestClientException ex) {
            log.error("Unexpected AI client error: {}", ex.getMessage());
            throw new AIServiceException("AI_SERVICE_ERROR",
                    "The AI service returned an invalid response.", HttpStatus.BAD_GATEWAY, ex);
        }
    }

    private boolean isReadTimeout(ResourceAccessException ex) {
        Throwable cause = ex.getCause();
        return cause instanceof SocketTimeoutException
                && cause.getMessage() != null
                && cause.getMessage().toLowerCase().contains("read");
    }

    private String readField(String body, String field) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(body);
            JsonNode value = node.get(field);
            return (value != null && value.isTextual()) ? value.asText() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
