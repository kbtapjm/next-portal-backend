package com.nextportal.common.dataset.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "portal_dataset_review")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DatasetReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, updatable = false)
    private long datasetId;
    @Column(nullable = false, updatable = false)
    private long actorId;
    @Column(nullable = false, updatable = false, length = 30)
    private String action;
    @Column(nullable = false, updatable = false, length = 1000)
    private String reason;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public DatasetReview(long datasetId, long actorId, String action, String reason) {
        this.datasetId = datasetId;
        this.actorId = actorId;
        this.action = action;
        this.reason = reason.strip();
        this.createdAt = Instant.now();
    }
}
