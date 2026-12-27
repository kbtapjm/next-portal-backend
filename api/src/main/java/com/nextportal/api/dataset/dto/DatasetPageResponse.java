package com.nextportal.api.dataset.dto;

import java.util.List;

public record DatasetPageResponse(List<DatasetResponse> content, int page, int size, long totalElements, int totalPages) { }
