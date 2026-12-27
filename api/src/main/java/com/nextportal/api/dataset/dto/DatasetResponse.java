package com.nextportal.api.dataset.dto;

import com.nextportal.common.dataset.entity.Dataset;
import com.nextportal.common.dataset.entity.DatasetStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DatasetResponse(
    long id, long ownerId, String title, String description, String provider, String sourceUrl,
    String category, String updateFrequency, LocalDate referenceDate, String terms,
    DatasetStatus status, long version, Instant createdAt, Instant updatedAt,
    List<String> tags, List<DatasetColumnResponse> columns, List<DatasetReviewResponse> reviews
) {
    public static DatasetResponse from(Dataset dataset, List<DatasetReviewResponse> reviews) {
        return new DatasetResponse(dataset.getId(), dataset.getOwnerId(), dataset.getTitle(), dataset.getDescription(),
            dataset.getProvider(), dataset.getSourceUrl(), dataset.getCategory(), dataset.getUpdateFrequency(),
            dataset.getReferenceDate(), dataset.getTerms(), dataset.getStatus(), dataset.getVersion(),
            dataset.getCreatedAt(), dataset.getUpdatedAt(), dataset.getTags().stream().sorted().toList(),
            dataset.getColumns().stream().map(DatasetColumnResponse::from).toList(), reviews);
    }
}
