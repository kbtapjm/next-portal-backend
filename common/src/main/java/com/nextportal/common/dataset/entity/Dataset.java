package com.nextportal.common.dataset.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "portal_dataset")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dataset {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, updatable = false)
    private long ownerId;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, length = 4000)
    private String description;
    @Column(nullable = false, length = 200)
    private String provider;
    @Column(nullable = false, length = 2000)
    private String sourceUrl;
    @Column(nullable = false, length = 100)
    private String category;
    @Column(nullable = false, length = 200)
    private String updateFrequency;
    private LocalDate referenceDate;
    @Column(nullable = false, length = 2000)
    private String terms;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private DatasetStatus status;
    @Version
    private long version;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;
    @ElementCollection
    @CollectionTable(name = "portal_dataset_tag", joinColumns = @JoinColumn(name = "dataset_id"))
    @Column(name = "tag", nullable = false, length = 50)
    @BatchSize(size = 50)
    private Set<String> tags = new LinkedHashSet<>();
    @ElementCollection
    @CollectionTable(name = "portal_dataset_column", joinColumns = @JoinColumn(name = "dataset_id"))
    @OrderColumn(name = "column_order")
    @BatchSize(size = 50)
    private List<DatasetColumn> columns = new ArrayList<>();

    public Dataset(long ownerId) {
        this.ownerId = ownerId;
        this.createdAt = Instant.now();
    }

    public Set<String> getTags() { return Set.copyOf(tags); }
    public List<DatasetColumn> getColumns() { return List.copyOf(columns); }

    public void update(String title, String description, String provider, String sourceUrl,
                       String category, String updateFrequency, LocalDate referenceDate, String terms,
                       Collection<String> tags, List<DatasetColumn> columns, DatasetStatus status) {
        this.title = title.strip();
        this.description = description.strip();
        this.provider = provider.strip();
        this.sourceUrl = sourceUrl.strip();
        this.category = category.strip();
        this.updateFrequency = updateFrequency.strip();
        this.referenceDate = referenceDate;
        this.terms = terms.strip();
        this.tags.clear();
        tags.stream().map(String::strip).map(value -> value.toLowerCase(Locale.ROOT)).forEach(this.tags::add);
        this.columns.clear();
        this.columns.addAll(columns);
        changeStatus(status);
    }

    public void changeStatus(DatasetStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }
}
