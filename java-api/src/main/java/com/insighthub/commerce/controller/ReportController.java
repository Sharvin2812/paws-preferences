package com.insighthub.commerce.controller;

import com.insighthub.commerce.model.Report;
import com.insighthub.commerce.service.JobService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reports")
public class ReportController {
    private final JobService jobService;

    public ReportController(JobService jobService) { this.jobService = jobService; }

    @GetMapping("/{reportId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long reportId) throws IOException {
        Report report = jobService.getReport(reportId);
        Path file = Path.of(report.getReportPath());
        byte[] bytes = Files.readAllBytes(file);
        MediaType mediaType = report.getFormat().equalsIgnoreCase("pdf") ? MediaType.APPLICATION_PDF : MediaType.TEXT_HTML;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=insighthub-report-" + reportId + "." + report.getFormat())
                .body(new ByteArrayResource(bytes));
    }
}
