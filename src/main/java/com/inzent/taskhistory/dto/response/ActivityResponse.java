package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.*;

import java.time.LocalDateTime;

// 최근 활동 한 줄. type이 HISTORY면 업무 변경, DELETION이면 삭제 기록
public record ActivityResponse(
        String type, Long id,
        Long taskId, String taskTitle, TaskStatus taskStatus,
        DeletionTarget targetType, String title,
        String actorName, HistoryAction action, HistoryField field,
        String beforeValue, String afterValue,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt
) {

    // 업무 내용(CONTENT) 변경은 긴 본문을 보내지 않는다
    public static ActivityResponse from(TaskHistory h) {
        boolean content = h.getField() == HistoryField.CONTENT;
        return new ActivityResponse("HISTORY", h.getId(),
                h.getTask().getId(), h.getTask().getTitle(), h.getTask().getStatus(),
                null, null,
                h.getActor().getName(), h.getAction(), h.getField(),
                content ? null : h.getBeforeValue(), content ? null : h.getAfterValue(),
                h.getCreatedAt());
    }

    public static ActivityResponse from(DeletionLog d) {
        return new ActivityResponse("DELETION", d.getId(),
                null, null, null,
                d.getTargetType(), d.getTitle(),
                d.getDeletedBy().getName(), null, null, null, null,
                d.getDeletedAt());
    }
}
