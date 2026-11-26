package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public record TaskDetailResponse(
        Long id, String title, String content, Writer writer,
        int progress, TaskStatus status, Importance importance, LocalDate dueDate, String dDay,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime updatedAt,
        List<History> histories
) {

    public record Writer(Long id, String name) {
    }

    public record History(
            Long id, HistoryAction action, HistoryField field,
            String beforeValue, String afterValue, String reason, String actorName,
            @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt
    ) {
        static History from(TaskHistory h) {
            return new History(h.getId(), h.getAction(), h.getField(), h.getBeforeValue(), h.getAfterValue(),
                    h.getReason(), h.getActor().getName(), h.getCreatedAt());
        }
    }

    public static TaskDetailResponse of(Task task, List<TaskHistory> histories, LocalDate today) {
        List<History> historyList = new ArrayList<>();
        for (TaskHistory history : histories) {
            historyList.add(History.from(history));
        }

        return new TaskDetailResponse(
                task.getId(), task.getTitle(), task.getContent(),
                new Writer(task.getWriter().getId(), task.getWriter().getName()),
                task.getProgress(), task.getStatus(), task.getImportance(), task.getDueDate(), task.dDay(today),
                task.getUpdatedAt(),
                historyList);
    }
}