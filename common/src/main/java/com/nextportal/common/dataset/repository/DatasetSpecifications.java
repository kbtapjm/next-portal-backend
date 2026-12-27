package com.nextportal.common.dataset.repository;

import com.nextportal.common.dataset.entity.Dataset;
import com.nextportal.common.dataset.entity.DatasetStatus;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class DatasetSpecifications {
    private DatasetSpecifications() { }

    public static Specification<Dataset> search(String keyword, String category, String tag,
                                                 DatasetStatus status, Long ownerId) {
        return (root, query, builder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (status != null) predicates.add(builder.equal(root.get("status"), status));
            if (ownerId != null) predicates.add(builder.equal(root.get("ownerId"), ownerId));
            if (category != null && !category.isBlank()) predicates.add(builder.equal(root.get("category"), category.strip()));
            if (tag != null && !tag.isBlank()) predicates.add(builder.isMember(tag.strip().toLowerCase(Locale.ROOT), root.get("tags")));
            if (keyword != null && !keyword.isBlank()) {
                var escaped = keyword.strip().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
                var pattern = "%" + escaped + "%";
                predicates.add(builder.or(builder.like(builder.lower(root.get("title")), pattern, '!'),
                    builder.like(builder.lower(root.get("description")), pattern, '!'),
                    builder.like(builder.lower(root.get("provider")), pattern, '!')));
            }
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    }
}
