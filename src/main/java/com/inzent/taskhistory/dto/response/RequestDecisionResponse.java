package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;

import java.time.LocalDateTime;

public record RequestDecisionResponse(
        Long id, RequestStatus status,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime decidedAt
) {

    public static RequestDecisionResponse from(Request r) {
        return new RequestDecisionResponse(r.getId(), r.getStatus(), r.getDecidedAt());
    }
}