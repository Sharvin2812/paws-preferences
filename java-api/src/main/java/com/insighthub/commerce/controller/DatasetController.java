package com.insighthub.commerce.controller;

import com.insighthub.commerce.config.UserPrincipal;
import com.insighthub.commerce.model.Dataset;
import com.insighthub.commerce.service.DatasetService;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/datasets")
public class DatasetController {
    private final DatasetService datasetService;

    public DatasetController(DatasetService datasetService) { this.datasetService = datasetService; }

    @PostMapping
    public Map<String, Object> upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String name,
            @RequestParam("file") MultipartFile file) {
        Dataset dataset = datasetService.upload(principal.id(), name, file);
        return Map.of("id", dataset.getId(), "name", dataset.getName(), "filePath", dataset.getFilePath());
    }
}
