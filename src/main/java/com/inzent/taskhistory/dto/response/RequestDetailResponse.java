package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.*;

import java.time.LocalDateTime;

public record RequestDetailResponse(
        Long id, Requester requester, RequestType type, String reason, RequestStatus status,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt,
        String decidedByName,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime decidedAt,
        String rejectReason,
        Team requestedTeam,          // 팀 변경 요청일 때만 값이 있다 (현재 팀은 requester.team)
        TargetHistory targetHistory  // 히스토리 삭제 요청일 때만 값이 있다
) {

    public record Requester(String employeeNo, String name, Team team) {
    }

    public record TargetHistory(
            Long taskId, String taskTitle, HistoryField field, String beforeValue, String afterValue,
            @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt
    ) {
    }

    public static RequestDetailResponse from(Request r) {
        Member m = r.getRequester();
        String decidedByName = null;
        if (r.getDecidedBy() != null) {
            decidedByName = r.getDecidedBy().getName();
        }

        TargetHistory targetHistory = null;
        TaskHistory h = r.getHistory();
        if (h != null) {
            targetHistory = new TargetHistory(h.getTask().getId(), h.getTask().getTitle(), h.getField(),
                    h.getBeforeValue(), h.getAfterValue(), h.getCreatedAt());
        }

        return new RequestDetailResponse(r.getId(), new Requester(m.getEmployeeNo(), m.getName(), m.getTeam()),
                r.getType(), r.getReason(), r.getStatus(), r.getCreatedAt(), decidedByName, r.getDecidedAt(),
                r.getRejectReason(), r.getRequestedTeam(), targetHistory);
    }
}