package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

// 보드: 칸 3개(대기중, 진행중, 완료). 상태를 키로 그 칸의 카드 목록 (칸 순서는 화면이 정한다)
public record BoardResponse(Map<TaskStatus, List<Card>> columns) {

    public record Card(
            Long id, String title, TaskStatus status, Integer progress,
            long subtaskDone, long subtaskTotal,
            Importance importance, TaskDetailResponse.Ref epic, PersonResponse assignee,
            LocalDate dueDate, String dDay,
            int version
    ) {
        public static Card of(Task task, long subtaskDone, long subtaskTotal, Collection<Long> memberIds, LocalDate today) {
            return new Card(task.getId(), task.getTitle(), task.getStatus(), task.getProgress(),
                    subtaskDone, subtaskTotal, task.getImportance(),
                    new TaskDetailResponse.Ref(task.getEpic().getId(), task.getEpic().getName()),
                    PersonResponse.of(task.getAssignee(), memberIds),
                    task.getDueDate(), task.dDay(today), task.getVersion());
        }
    }
}
