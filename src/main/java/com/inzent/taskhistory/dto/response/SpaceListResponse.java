package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Space;

// 스페이스 목록 카드 한 장
public record SpaceListResponse(Long id, String name, String ownerName, long memberCount, boolean isOwner) {

    public static SpaceListResponse of(Space space, long memberCount, Long loginMemberId) {
        return new SpaceListResponse(space.getId(), space.getName(), space.getOwner().getName(),
                memberCount, space.isOwner(loginMemberId));
    }
}
