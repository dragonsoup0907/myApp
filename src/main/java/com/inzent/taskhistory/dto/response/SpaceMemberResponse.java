package com.inzent.taskhistory.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inzent.taskhistory.domain.Space;
import com.inzent.taskhistory.domain.SpaceMember;

import java.time.LocalDateTime;

public record SpaceMemberResponse(
        Long memberId, String name, String email, boolean isOwner,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime joinedAt
) {

    public static SpaceMemberResponse of(SpaceMember spaceMember, Space space) {
        return new SpaceMemberResponse(spaceMember.getMember().getId(), spaceMember.getMember().getName(),
                spaceMember.getMember().getEmail(), space.isOwner(spaceMember.getMember().getId()),
                spaceMember.getJoinedAt());
    }
}
