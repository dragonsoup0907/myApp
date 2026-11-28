package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Subtask;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDateTime;
import java.util.Collection;

// 하위 작업 상세. 상위 업무가 무엇인지 함께 보여 준다
public record SubtaskDetailResponse(
        Long id, String title, String content, boolean done, PersonResponse assignee,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime doneAt,
        ParentTask task
) {

    // 상위 업무 요약
    public record ParentTask(
            Long id, String title, TaskStatus status, Integer progress,
            TaskDetailResponse.Ref space, TaskDetailResponse.Ref epic, PersonResponse assignee,
            int version
    ) {
    }

    public static SubtaskDetailResponse of(Subtask subtask, Task task, Collection<Long> memberIds) {
        ParentTask parent = new ParentTask(task.getId(), task.getTitle(), task.getStatus(), task.getProgress(),
                new TaskDetailResponse.Ref(task.getSpace().getId(), task.getSpace().getName()),
                new TaskDetailResponse.Ref(task.getEpic().getId(), task.getEpic().getName()),
                PersonResponse.of(task.getAssignee(), memberIds), task.getVersion());
        return new SubtaskDetailResponse(subtask.getId(), subtask.getTitle(), subtask.getContent(), subtask.isDone(),
                PersonResponse.of(subtask.getAssignee(), memberIds), subtask.getCreatedAt(), subtask.getDoneAt(), parent);
    }
}
