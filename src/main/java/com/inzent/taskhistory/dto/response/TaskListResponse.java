package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TaskListResponse(
        Long id, String title, int progress, TaskStatus status, Importance importance, String writerName,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime updatedAt,
        String dDay
) {

    public static TaskListResponse from(Task task, LocalDate today) {
        return new TaskListResponse(task.getId(), task.getTitle(), task.getProgress(), task.getStatus(),
                task.getImportance(), task.getWriter().getName(), task.getUpdatedAt(), task.dDay(today));
    }
}