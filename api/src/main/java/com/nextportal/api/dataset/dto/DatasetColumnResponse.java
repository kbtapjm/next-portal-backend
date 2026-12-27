package com.nextportal.api.dataset.dto;

import com.nextportal.common.dataset.entity.DatasetColumn;

public record DatasetColumnResponse(String name, String dataType, String description, String unit, boolean required) {
    public static DatasetColumnResponse from(DatasetColumn column) {
        return new DatasetColumnResponse(column.getName(), column.getDataType(), column.getDescription(), column.getUnit(), column.isRequired());
    }
}
