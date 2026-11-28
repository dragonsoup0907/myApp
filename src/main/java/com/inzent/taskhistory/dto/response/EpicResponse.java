package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Epic;

// 에픽 한 줄 (업무 수 포함)
public record EpicResponse(Long id, String name, String description, long taskCount) {

    public static EpicResponse of(Epic epic, long taskCount) {
        return new EpicResponse(epic.getId(), epic.getName(), epic.getDescription(), taskCount);
    }
}
