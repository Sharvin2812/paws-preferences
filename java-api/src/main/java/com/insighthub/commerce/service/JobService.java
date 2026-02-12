package com.insighthub.commerce.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insighthub.commerce.client.AnalyticsClient;
import com.insighthub.commerce.client.ReportingClient;
import com.insighthub.commerce.model.AnalysisJob;
import com.insighthub.commerce.model.AnalysisResult;
import com.insighthub.commerce.model.Dataset;
import com.insighthub.commerce.model.Report;
import com.insighthub.commerce.repo.AnalysisJobRepository;
import com.insighthub.commerce.repo.AnalysisResultRepository;
import com.insighthub.commerce.repo.DatasetRepository;
import com.insighthub.commerce.repo.ReportRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JobService {
    private final DatasetRepository datasetRepository;
    private final AnalysisJobRepository jobRepository;
    private final AnalysisResultRepository resultRepository;
    private final ReportRepository reportRepository;
    private final AnalyticsClient analyticsClient;
    private final ReportingClient reportingClient;
    private final ObjectMapper objectMapper;
    private final Path reportRoot;

    public JobService(DatasetRepository datasetRepository,
                      AnalysisJobRepository jobRepository,
                      AnalysisResultRepository resultRepository,
                      ReportRepository reportRepository,
                      AnalyticsClient analyticsClient,
                      ReportingClient reportingClient,
                      ObjectMapper objectMapper,
                      @Value("${app.storage.path}") String storagePath) {
        this.datasetRepository = datasetRepository;
        this.jobRepository = jobRepository;
        this.resultRepository = resultRepository;
        this.reportRepository = reportRepository;
        this.analyticsClient = analyticsClient;
        this.reportingClient = reportingClient;
        this.objectMapper = objectMapper;
        this.reportRoot = Path.of(storagePath, "reports");
    }

    public AnalysisJob createAndRun(Long datasetId, Long itemsDatasetId, Map<String, Object> incomingConfig) {
        Dataset dataset = datasetRepository.findById(datasetId).orElseThrow();
        Dataset itemsDataset = null;
        if (itemsDatasetId != null) {
            itemsDataset = datasetRepository.findById(itemsDatasetId).orElseThrow();
        }

        AnalysisJob job = new AnalysisJob();
        job.setDataset(dataset);
        job = jobRepository.save(job);

        try {
            job.setStatus(AnalysisJob.Status.running);
            job.setStartedAt(Instant.now());
            jobRepository.save(job);

            Map<String, Object> config = new HashMap<>();
            if (incomingConfig != null) {
                config.putAll(incomingConfig);
            }
            if (itemsDataset != null) {
                config.put("itemsPath", itemsDataset.getFilePath());
            }

            Map<String, Object> result = analyticsClient.analyze(dataset.getFilePath(), config);
            String resultJson = objectMapper.writeValueAsString(result);

            AnalysisResult analysisResult = new AnalysisResult();
            analysisResult.setJob(job);
            analysisResult.setResultJson(resultJson);
            resultRepository.save(analysisResult);

            job.setStatus(AnalysisJob.Status.done);
            job.setFinishedAt(Instant.now());
            return jobRepository.save(job);
        } catch (Exception e) {
            job.setStatus(AnalysisJob.Status.failed);
            job.setFinishedAt(Instant.now());
            job.setErrorMessage(e.getMessage());
            return jobRepository.save(job);
        }
    }

    public AnalysisJob getJob(Long jobId) {
        return jobRepository.findById(jobId).orElseThrow();
    }

    public AnalysisResult getResult(Long jobId) {
        return resultRepository.findByJobId(jobId).orElseThrow();
    }

    public Report generateReport(Long jobId, String format) {
        AnalysisJob job = getJob(jobId);
        if (job.getStatus() != AnalysisJob.Status.done) {
            throw new IllegalStateException("Job not completed");
        }

        AnalysisResult result = getResult(jobId);
        try {
            Files.createDirectories(reportRoot);
            String filename = UUID.randomUUID() + "." + format;
            Path outputPath = reportRoot.resolve(filename);
            Map<String, Object> rendered = reportingClient.render(
                    "InsightHub Commerce Report #" + jobId,
                    result.getResultJson(),
                    outputPath.toString());
            String reportPath = rendered.getOrDefault("reportPath", outputPath.toString()).toString();

            Report report = new Report();
            report.setJob(job);
            report.setFormat(format);
            report.setReportPath(reportPath);
            return reportRepository.save(report);
        } catch (Exception e) {
            throw new RuntimeException("Report generation failed", e);
        }
    }

    public Report getReport(Long reportId) {
        return reportRepository.findById(reportId).orElseThrow();
    }

    public String prettyJson(String rawJson) {
        try {
            Object json = objectMapper.readValue(rawJson, Object.class);
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(json);
        } catch (JsonProcessingException e) {
            return rawJson;
        }
    }
}
