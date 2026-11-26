package com.inzent.taskhistory.dto;

import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;

// 요청 목록 검색 조건 (?status=PENDING&type=TEAM_CHANGE)
public record RequestSearchCondition(
        RequestStatus status,
        RequestType type
) {
}