package com.nextportal.common.dataset.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DatasetColumn {
    @Column(name = "column_name", nullable = false, length = 100)
    private String name;
    @Column(name = "data_type", nullable = false, length = 80)
    private String dataType;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(nullable = false, length = 100)
    private String unit;
    @Column(name = "required_value", nullable = false)
    private boolean required;

    public DatasetColumn(String name, String dataType, String description, String unit, boolean required) {
        this.name = name.strip();
        this.dataType = dataType.strip();
        this.description = description.strip();
        this.unit = unit.strip();
        this.required = required;
    }
}
