package com.nextportal.api.dataset.service;

import com.nextportal.api.dataset.dto.*;
import com.nextportal.api.error.PortalException;
import com.nextportal.api.security.CurrentActor;
import com.nextportal.common.dataset.entity.*;
import com.nextportal.common.dataset.repository.*;
import java.net.URI;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("denyAll()")
public class DatasetService {
    private final DatasetRepository datasets;
    private final DatasetReviewRepository reviews;

    @PreAuthorize("hasAuthority('dataset:read')")
    public DatasetPageResponse catalog(String keyword, String category, String tag, int page, int size) {
        return search(keyword, category, tag, DatasetStatus.APPROVED, null, page, size);
    }

    @PreAuthorize("hasAuthority('dataset:read')")
    public DatasetPageResponse mine(String keyword, DatasetStatus status, int page, int size) {
        return search(keyword, null, null, status, CurrentActor.id(), page, size);
    }

    @PreAuthorize("hasAuthority('dataset:read')")
    public DatasetPageResponse administration(String keyword, String category, String tag, DatasetStatus status, int page, int size) {
        return search(keyword, category, tag, status, null, page, size);
    }

    @PreAuthorize("hasAuthority('dataset:read')")
    public DatasetResponse userDetail(long id) {
        var dataset = find(id);
        var owner = dataset.getOwnerId() == CurrentActor.id();
        if (!owner && dataset.getStatus() != DatasetStatus.APPROVED) throw missing();
        return response(dataset, owner);
    }

    @PreAuthorize("hasAuthority('dataset:read')")
    public DatasetResponse adminDetail(long id) {
        return response(find(id), true);
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:submit')")
    public DatasetResponse submit(DatasetSaveRequest request) {
        if (request.publish()) throw badRequest("사용자 등록은 관리자 승인 후 공개됩니다.");
        return save(new Dataset(CurrentActor.id()), request, DatasetStatus.PENDING, "SUBMITTED");
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:submit')")
    public DatasetResponse resubmit(long id, DatasetSaveRequest request) {
        var dataset = own(id);
        checkVersion(dataset, request.version());
        if (request.publish()) throw badRequest("사용자 수정은 관리자 재승인 후 공개됩니다.");
        return save(dataset, request, DatasetStatus.PENDING, "RESUBMITTED");
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:manage')")
    public DatasetResponse create(DatasetSaveRequest request) {
        var status = request.publish() ? DatasetStatus.APPROVED : DatasetStatus.DRAFT;
        return save(new Dataset(CurrentActor.id()), request, status, request.publish() ? "PUBLISHED" : "DRAFTED");
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:manage')")
    public DatasetResponse update(long id, DatasetSaveRequest request) {
        var dataset = find(id);
        checkVersion(dataset, request.version());
        return save(dataset, request, request.publish() ? DatasetStatus.APPROVED : DatasetStatus.DRAFT, "UPDATED");
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:review')")
    public DatasetResponse review(long id, DatasetReviewRequest request) {
        var dataset = find(id);
        checkVersion(dataset, request.version());
        if (dataset.getStatus() != DatasetStatus.PENDING) throw conflict("승인 대기 중인 데이터셋만 검토할 수 있습니다.");
        if (request.decision() == DatasetReviewRequest.Decision.REJECT && request.reason().isBlank()) {
            throw badRequest("반려 사유를 입력해주세요.");
        }
        dataset.changeStatus(switch (request.decision()) {
            case APPROVE -> DatasetStatus.APPROVED;
            case REJECT -> DatasetStatus.REJECTED;
        });
        datasets.saveAndFlush(dataset);
        record(dataset, dataset.getStatus().name(), request.reason());
        return response(dataset, true);
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:submit')")
    public DatasetResponse withdrawOwn(long id, DatasetVersionRequest request) {
        return withdraw(own(id), request);
    }

    @Transactional
    @PreAuthorize("hasAuthority('dataset:manage')")
    public DatasetResponse withdrawAdmin(long id, DatasetVersionRequest request) {
        return withdraw(find(id), request);
    }

    private DatasetResponse withdraw(Dataset dataset, DatasetVersionRequest request) {
        checkVersion(dataset, request.version());
        if (dataset.getStatus() == DatasetStatus.DRAFT) throw conflict("이미 비공개 상태입니다.");
        dataset.changeStatus(DatasetStatus.DRAFT);
        datasets.saveAndFlush(dataset);
        record(dataset, "WITHDRAWN", "");
        return response(dataset, true);
    }

    private DatasetResponse save(Dataset dataset, DatasetSaveRequest request, DatasetStatus status, String action) {
        validate(request);
        dataset.update(request.title(), request.description(), request.provider(), request.sourceUrl(), request.category(),
            request.updateFrequency(), request.referenceDate(), request.terms(), request.tags(),
            request.columns().stream().map(column -> new DatasetColumn(column.name(), column.dataType(),
                column.description(), column.unit(), column.required())).toList(), status);
        datasets.saveAndFlush(dataset);
        record(dataset, action, "");
        return response(dataset, true);
    }

    private static void validate(DatasetSaveRequest request) {
        try {
            var uri = URI.create(request.sourceUrl().strip());
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getRawUserInfo() != null) throw new IllegalArgumentException();
        } catch (IllegalArgumentException error) {
            throw badRequest("원문 링크는 계정 정보가 없는 http 또는 https 주소여야 합니다.");
        }
        var names = request.columns().stream().map(column -> column.name().strip().toLowerCase(Locale.ROOT)).toList();
        if (new HashSet<>(names).size() != names.size()) throw badRequest("중복된 컬럼명이 있습니다.");
    }

    private DatasetPageResponse search(String keyword, String category, String tag, DatasetStatus status, Long ownerId, int page, int size) {
        var result = datasets.findAll(DatasetSpecifications.search(keyword, category, tag, status, ownerId),
            PageRequest.of(page, size, Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id"))));
        return new DatasetPageResponse(result.getContent().stream().map(dataset -> response(dataset, false)).toList(),
            result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private Dataset own(long id) {
        var dataset = find(id);
        if (dataset.getOwnerId() != CurrentActor.id()) throw missing();
        return dataset;
    }

    private Dataset find(long id) { return datasets.findById(id).orElseThrow(DatasetService::missing); }

    private DatasetResponse response(Dataset dataset, boolean includeReviews) {
        var history = includeReviews ? reviews.findByDatasetIdOrderByIdAsc(dataset.getId()).stream()
            .map(DatasetReviewResponse::from).toList() : List.<DatasetReviewResponse>of();
        return DatasetResponse.from(dataset, history);
    }

    private void record(Dataset dataset, String action, String reason) {
        reviews.save(new DatasetReview(dataset.getId(), CurrentActor.id(), action, reason));
    }

    private static void checkVersion(Dataset dataset, Long expected) {
        if (expected == null) throw badRequest("수정할 데이터셋의 version이 필요합니다.");
        if (dataset.getVersion() != expected) throw conflict("다른 사용자가 변경했습니다. 최신 내용을 다시 조회해주세요.");
    }

    private static PortalException missing() { return new PortalException(HttpStatus.NOT_FOUND, "데이터셋을 찾을 수 없습니다."); }
    private static PortalException badRequest(String message) { return new PortalException(HttpStatus.BAD_REQUEST, message); }
    private static PortalException conflict(String message) { return new PortalException(HttpStatus.CONFLICT, message); }
}
