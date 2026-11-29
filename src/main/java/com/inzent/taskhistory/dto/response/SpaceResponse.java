package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Space;

// 스페이스 화면 머리, 삭제 경고창 건수
public record SpaceResponse(Long id, String name, boolean isOwner,
                            long epicCount, long taskCount, long subtaskCount) {

    public static SpaceResponse of(Space space, Long loginMemberId, long epicCount, long taskCount, long subtaskCount) {
        return new SpaceResponse(space.getId(), space.getName(),
                space.isOwner(loginMemberId), epicCount, taskCount, subtaskCount);
    }
}
