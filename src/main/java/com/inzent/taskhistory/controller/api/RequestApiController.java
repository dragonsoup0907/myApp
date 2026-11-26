package com.inzent.taskhistory.controller.api;

import com.inzent.taskhistory.common.AdminOnly;
import com.inzent.taskhistory.common.LoginCheckInterceptor;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.dto.request.*;
import com.inzent.taskhistory.dto.response.*;
import com.inzent.taskhistory.service.RequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

// 요청 관리 (관리자 전용)
@AdminOnly
@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class RequestApiController {

    private final RequestService requestService;

    // 요청 목록 조회
    @GetMapping
    public PageResponse<RequestListResponse> list(@RequestParam(defaultValue = "1") @Min(1) int page,
                                                  RequestSearchCondition condition) {
        return requestService.list(condition, PageRequest.of(page - 1, 10));
    }

    // 요청 상세 조회
    @GetMapping("/{requestId}")
    public RequestDetailResponse detail(@PathVariable Long requestId) {
        return requestService.getDetail(requestId);
    }

    // 요청 승인
    @PostMapping("/{requestId}/approve")
    public RequestDecisionResponse approve(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                           @PathVariable Long requestId) {
        return requestService.approve(requestId, loginMember.getId());
    }

    // 요청 거절
    @PostMapping("/{requestId}/reject")
    public RequestDecisionResponse reject(@RequestAttribute(LoginCheckInterceptor.LOGIN_MEMBER) Member loginMember,
                                          @PathVariable Long requestId,
                                          @Valid @RequestBody RejectRequest request) {
        return requestService.reject(requestId, loginMember.getId(), request);
    }
}