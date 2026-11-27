package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;

import java.time.LocalDateTime;

public record RequestListResponse(
        Long id, String requesterEmployeeNo, String requesterName, RequestStatus status, RequestType type,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt,
        String decidedByName,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime decidedAt
) {

    public static RequestListResponse from(Request r) {
        String decidedByName = null;
        if (r.getDecidedBy() != null) {
            decidedByName = r.getDecidedBy().getName();
        }
        return new RequestListResponse(r.getId(), r.getRequester().getEmployeeNo(), r.getRequester().getName(),
                r.getStatus(), r.getType(), r.getCreatedAt(), decidedByName, r.getDecidedAt());
    }
}