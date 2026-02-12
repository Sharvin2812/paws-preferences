package com.insighthub.commerce.repo;

import com.insighthub.commerce.model.AnalysisResult;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, Long> {
    Optional<AnalysisResult> findByJobId(Long jobId);
}
