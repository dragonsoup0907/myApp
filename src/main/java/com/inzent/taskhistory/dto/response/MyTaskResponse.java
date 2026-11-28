package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Importance;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;

import java.time.LocalDate;

// 내 업무 한 줄. subtaskOnly는 업무 담당자는 아니고 하위 작업만 맡은 경우
public record MyTaskResponse(
        Long id, String title, Long spaceId, String spaceName, String epicName,
        TaskStatus status, Integer progress, Importance importance, LocalDate dueDate, String dDay,
        boolean subtaskOnly
) {

    public static MyTaskResponse of(Task task, Long loginMemberId, LocalDate today) {
        return new MyTaskResponse(task.getId(), task.getTitle(), task.getSpace().getId(), task.getSpace().getName(),
                task.getEpic().getName(), task.getStatus(), task.getProgress(), task.getImportance(),
                task.getDueDate(), task.dDay(today), !task.getAssignee().getId().equals(loginMemberId));
    }
}
