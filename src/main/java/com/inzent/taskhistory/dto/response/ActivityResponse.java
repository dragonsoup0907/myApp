package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.HistoryAction;
import com.inzent.taskhistory.domain.HistoryField;
import com.inzent.taskhistory.domain.TaskHistory;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDateTime;

// 최근 활동 한 줄 (업무 히스토리 한 건 + 어느 업무인지)
public record ActivityResponse(
        Long id, Long taskId, String taskTitle, TaskStatus taskStatus,
        String actorName, HistoryAction action, HistoryField field,
        String beforeValue, String afterValue,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt
) {

    // 업무 내용(CONTENT) 변경은 긴 본문을 보내지 않는다
    public static ActivityResponse from(TaskHistory h) {
        boolean content = h.getField() == HistoryField.CONTENT;
        return new ActivityResponse(h.getId(),
                h.getTask().getId(), h.getTask().getTitle(), h.getTask().getStatus(),
                h.getActor().getName(), h.getAction(), h.getField(),
                content ? null : h.getBeforeValue(), content ? null : h.getAfterValue(),
                h.getCreatedAt());
    }
}
