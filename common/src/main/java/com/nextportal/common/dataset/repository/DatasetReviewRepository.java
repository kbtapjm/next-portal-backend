package com.nextportal.common.dataset.repository;

import com.nextportal.common.dataset.entity.DatasetReview;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatasetReviewRepository extends JpaRepository<DatasetReview, Long> {
    List<DatasetReview> findByDatasetIdOrderByIdAsc(long datasetId);
}
