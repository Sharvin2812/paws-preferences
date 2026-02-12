package com.insighthub.commerce.dto;

import java.util.Map;

public record CreateJobRequest(Long datasetId, Long itemsDatasetId, Map<String, Object> config) {}
