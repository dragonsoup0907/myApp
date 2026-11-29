package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Member;

// 로그인한 회원 번호. 세션에 넣는다
public record LoginResponse(Long id) {

    public static LoginResponse from(Member member) {
        return new LoginResponse(member.getId());
    }
}
