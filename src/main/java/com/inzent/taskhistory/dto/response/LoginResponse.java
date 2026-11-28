package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Member;

public record LoginResponse(Long id, String name) {

    public static LoginResponse from(Member member) {
        return new LoginResponse(member.getId(), member.getName());
    }
}
