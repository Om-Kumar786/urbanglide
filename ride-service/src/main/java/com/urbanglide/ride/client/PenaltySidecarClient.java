package com.urbanglide.ride.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class PenaltySidecarClient {

    private final RestClient restClient;

    public PenaltySidecarClient(@Value("${penalty.sidecar.url:http://127.0.0.1:8093}") String sidecarUrl) {
        this.restClient = RestClient.builder()
                .requestFactory(new SimpleClientHttpRequestFactory())
                .baseUrl(sidecarUrl)
                .build();
    }

    public Map<String, Object> evaluatePenalty(Map<String, Object> payload) {
        try {
            return restClient.post()
                    .uri("/evaluate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
        } catch (HttpClientErrorException.BadRequest badRequest) {
            throw new IllegalArgumentException(badRequest.getResponseBodyAsString());
        } catch (Exception ex) {
            // Resilient fallback if the sidecar process is temporarily unavailable
            return fallbackEvaluate(payload);
        }
    }

    private Map<String, Object> fallbackEvaluate(Map<String, Object> payload) {
        String faultBy = String.valueOf(payload.getOrDefault("faultBy", "")).trim().toUpperCase();
        String reason = String.valueOf(payload.getOrDefault("reason", "")).trim().toUpperCase();
        double fare = Double.parseDouble(String.valueOf(payload.getOrDefault("fare", 150.0)));

        if ("DRIVER".equals(faultBy)) {
            double driverPenalty = switch (reason) {
                case "DRIVER_CANCELLED" -> 50.0;
                case "DRIVER_LATE" -> 35.0;
                case "ROUTE_DEVIATION" -> 75.0;
                default -> throw new IllegalArgumentException("Invalid driver fault reason: " + reason);
            };
            double discount = Math.round(Math.min(Math.max(fare, 0.0) * 0.20, 50.0) * 100.0) / 100.0;
            return Map.of(
                    "faultBy", "DRIVER",
                    "reason", reason,
                    "driverPenalty", driverPenalty,
                    "customerPenalty", 0.0,
                    "customerDiscount", discount,
                    "driverBonus", 0.0,
                    "collusionBlocked", false,
                    "evaluatedBy", "RIDE-SERVICE-FALLBACK",
                    "note", "Sidecar unavailable; applied local fallback cap"
            );
        }
        if ("CUSTOMER".equals(faultBy)) {
            double customerPenalty = switch (reason) {
                case "CUSTOMER_NO_SHOW" -> 50.0;
                case "CUSTOMER_LATE_CANCEL" -> 40.0;
                default -> throw new IllegalArgumentException("Invalid customer fault reason: " + reason);
            };
            double driverBonus = Math.round(Math.min(customerPenalty * 0.75, 50.0) * 100.0) / 100.0;
            return Map.of(
                    "faultBy", "CUSTOMER",
                    "reason", reason,
                    "driverPenalty", 0.0,
                    "customerPenalty", customerPenalty,
                    "customerDiscount", 0.0,
                    "driverBonus", driverBonus,
                    "collusionBlocked", false,
                    "evaluatedBy", "RIDE-SERVICE-FALLBACK",
                    "note", "Sidecar unavailable; applied local fallback cap"
            );
        }
        throw new IllegalArgumentException("faultBy must be DRIVER or CUSTOMER");
    }
}
