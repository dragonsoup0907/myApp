package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Epic;

// 에픽 한 줄. 진행률 = doneCount / taskCount
public record EpicResponse(Long id, String name, String description, long taskCount, long doneCount) {

    public static EpicResponse of(Epic epic, long taskCount, long doneCount) {
        return new EpicResponse(epic.getId(), epic.getName(), epic.getDescription(), taskCount, doneCount);
    }
}
