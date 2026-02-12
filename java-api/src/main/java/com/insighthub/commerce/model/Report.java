package com.insighthub.commerce.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "reports")
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "job_id")
    private AnalysisJob job;

    @Column(nullable = false)
    private String format;

    @Column(name = "report_path", nullable = false)
    private String reportPath;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public AnalysisJob getJob() { return job; }
    public void setJob(AnalysisJob job) { this.job = job; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getReportPath() { return reportPath; }
    public void setReportPath(String reportPath) { this.reportPath = reportPath; }
    public Instant getCreatedAt() { return createdAt; }
}
