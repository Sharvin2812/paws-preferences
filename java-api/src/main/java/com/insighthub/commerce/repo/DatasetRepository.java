package com.insighthub.commerce.repo;

import com.insighthub.commerce.model.Dataset;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
}
