package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public record TaskDetailResponse(
        Long id, Ref space, Ref epic, String title, String content,
        PersonResponse writer, PersonResponse assignee,
        Integer progress, TaskStatus status, Importance importance, LocalDate dueDate, String dDay,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime updatedAt,
        int version,
        List<SubtaskItem> subtasks,
        List<History> histories
) {

    // 스페이스·에픽 이름표
    public record Ref(Long id, String name) {
    }

    public record SubtaskItem(Long id, String title, boolean done, PersonResponse assignee) {
        // 이 DTO 안(TaskDetailResponse.of)에서만 쓰는 변환이라 private
        private static SubtaskItem of(Subtask s, Collection<Long> memberIds) {
            return new SubtaskItem(s.getId(), s.getTitle(), s.isDone(), PersonResponse.of(s.getAssignee(), memberIds));
        }
    }

    public record History(
            Long id, HistoryAction action, HistoryField field,
            String beforeValue, String afterValue, String reason, String actorName,
            @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt
    ) {
        // 이 DTO 안(TaskDetailResponse.of)에서만 쓰는 변환이라 private
        private static History from(TaskHistory h) {
            return new History(h.getId(), h.getAction(), h.getField(), h.getBeforeValue(), h.getAfterValue(),
                    h.getReason(), h.getActor().getName(), h.getCreatedAt());
        }
    }

    public static TaskDetailResponse of(Task task, List<Subtask> subtasks, List<TaskHistory> histories,
                                        Collection<Long> memberIds, LocalDate today) {
        List<SubtaskItem> subtaskList = new ArrayList<>();
        for (Subtask subtask : subtasks) {
            subtaskList.add(SubtaskItem.of(subtask, memberIds));
        }

        List<History> historyList = new ArrayList<>();
        for (TaskHistory history : histories) {
            historyList.add(History.from(history));
        }

        return new TaskDetailResponse(
                task.getId(),
                new Ref(task.getSpace().getId(), task.getSpace().getName()),
                new Ref(task.getEpic().getId(), task.getEpic().getName()),
                task.getTitle(), task.getContent(),
                PersonResponse.of(task.getWriter(), memberIds), PersonResponse.of(task.getAssignee(), memberIds),
                task.getProgress(), task.getStatus(), task.getImportance(), task.getDueDate(), task.dDay(today),
                task.getUpdatedAt(), task.getVersion(),
                subtaskList, historyList);
    }
}
