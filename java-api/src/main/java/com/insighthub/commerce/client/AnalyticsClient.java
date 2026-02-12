package com.insighthub.commerce.client;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class AnalyticsClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public AnalyticsClient(RestTemplate restTemplate, @Value("${app.analytics.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public Map<String, Object> analyze(String datasetPath, Map<String, Object> config) {
        Map<String, Object> request = Map.of(
                "datasetPath", datasetPath,
                "config", config == null ? Map.of() : config);
        return restTemplate.postForObject(baseUrl + "/analyze", request, Map.class);
    }
}
