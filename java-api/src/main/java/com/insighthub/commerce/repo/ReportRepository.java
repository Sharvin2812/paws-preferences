package com.insighthub.commerce.repo;

import com.insighthub.commerce.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {
}
