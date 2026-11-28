package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;

public record TaskListResponse(
        Long id, String title, Integer progress, TaskStatus status, Importance importance,
        String epicName, PersonResponse assignee, String writerName,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime updatedAt,
        String dDay, long subtaskDone, long subtaskTotal
) {

    public static TaskListResponse of(Task task, LocalDate today, Collection<Long> memberIds,
                                      long subtaskDone, long subtaskTotal) {
        return new TaskListResponse(task.getId(), task.getTitle(), task.getProgress(), task.getStatus(),
                task.getImportance(), task.getEpic().getName(), PersonResponse.of(task.getAssignee(), memberIds),
                task.getWriter().getName(), task.getUpdatedAt(), task.dDay(today), subtaskDone, subtaskTotal);
    }
}
