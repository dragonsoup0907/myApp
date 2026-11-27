package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;

import java.time.LocalDateTime;

public record MyRequestResponse(
        Long id, RequestType type, RequestStatus status,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt,
        String decidedByName,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime decidedAt,
        String rejectReason
) {

    public static MyRequestResponse from(Request r) {
        String decidedByName = null;
        if (r.getDecidedBy() != null) {
            decidedByName = r.getDecidedBy().getName();
        }
        return new MyRequestResponse(r.getId(), r.getType(), r.getStatus(), r.getCreatedAt(),
                decidedByName, r.getDecidedAt(), r.getRejectReason());
    }
}