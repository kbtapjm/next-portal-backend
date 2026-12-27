package com.nextportal.api.dataset.dto;

import com.nextportal.common.dataset.entity.DatasetReview;
import java.time.Instant;

public record DatasetReviewResponse(long id, long actorId, String action, String reason, Instant createdAt) {
    public static DatasetReviewResponse from(DatasetReview review) {
        return new DatasetReviewResponse(review.getId(), review.getActorId(), review.getAction(), review.getReason(), review.getCreatedAt());
    }
}
