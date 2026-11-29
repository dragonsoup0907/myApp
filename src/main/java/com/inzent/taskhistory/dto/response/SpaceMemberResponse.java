package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Space;
import com.inzent.taskhistory.domain.SpaceMember;

public record SpaceMemberResponse(Long memberId, String name, String email, boolean isOwner) {

    public static SpaceMemberResponse of(SpaceMember spaceMember, Space space) {
        return new SpaceMemberResponse(spaceMember.getMember().getId(), spaceMember.getMember().getName(),
                spaceMember.getMember().getEmail(), space.isOwner(spaceMember.getMember().getId()));
    }
}
