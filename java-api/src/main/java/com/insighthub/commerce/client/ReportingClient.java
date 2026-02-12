package com.insighthub.commerce.client;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ReportingClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public ReportingClient(RestTemplate restTemplate, @Value("${app.reporting.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public Map<String, Object> render(String title, String resultJson, String outputPath) {
        Map<String, Object> request = Map.of(
                "reportTitle", title,
                "resultJson", resultJson,
                "template", "commerce_v1",
                "outputPath", outputPath);
        return restTemplate.postForObject(baseUrl + "/render", request, Map.class);
    }
}
