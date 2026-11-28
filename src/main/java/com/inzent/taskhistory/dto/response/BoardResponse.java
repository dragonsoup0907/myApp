package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

// 보드: 칸 3개(대기중, 진행중, 완료). 칸 = 상태
public record BoardResponse(Long spaceId, List<Column> columns) {

    public record Column(TaskStatus column, int count, List<Card> cards) {
    }

    public record Card(
            Long id, String title, TaskStatus status, Integer progress,
            long subtaskDone, long subtaskTotal,
            Importance importance, TaskDetailResponse.Ref epic, PersonResponse assignee,
            LocalDate dueDate, String dDay,
            @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime updatedAt,
            int version
    ) {
        public static Card of(Task task, long subtaskDone, long subtaskTotal, Collection<Long> memberIds, LocalDate today) {
            return new Card(task.getId(), task.getTitle(), task.getStatus(), task.getProgress(),
                    subtaskDone, subtaskTotal, task.getImportance(),
                    new TaskDetailResponse.Ref(task.getEpic().getId(), task.getEpic().getName()),
                    PersonResponse.of(task.getAssignee(), memberIds),
                    task.getDueDate(), task.dDay(today), task.getUpdatedAt(), task.getVersion());
        }
    }
}
