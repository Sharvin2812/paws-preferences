package com.insighthub.commerce.controller;

import com.insighthub.commerce.dto.CreateJobRequest;
import com.insighthub.commerce.model.AnalysisJob;
import com.insighthub.commerce.model.AnalysisResult;
import com.insighthub.commerce.model.Report;
import com.insighthub.commerce.service.JobService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/jobs")
public class JobController {
    private final JobService jobService;

    public JobController(JobService jobService) { this.jobService = jobService; }

    @PostMapping
    public Map<String, Object> create(@RequestBody CreateJobRequest request) {
        AnalysisJob job = jobService.createAndRun(request.datasetId(), request.itemsDatasetId(), request.config());
        return Map.of("id", job.getId(), "status", job.getStatus().name());
    }

    @GetMapping("/{jobId}")
    public Map<String, Object> get(@PathVariable Long jobId) {
        AnalysisJob job = jobService.getJob(jobId);
        return Map.of(
                "id", job.getId(),
                "datasetId", job.getDataset().getId(),
                "status", job.getStatus().name(),
                "errorMessage", job.getErrorMessage());
    }

    @GetMapping("/{jobId}/result")
    public String result(@PathVariable Long jobId) {
        AnalysisResult result = jobService.getResult(jobId);
        return jobService.prettyJson(result.getResultJson());
    }

    @PostMapping("/{jobId}/report")
    public Map<String, Object> report(@PathVariable Long jobId, @RequestParam(defaultValue = "html") String format) {
        Report report = jobService.generateReport(jobId, format);
        return Map.of("id", report.getId(), "reportPath", report.getReportPath());
    }
}
