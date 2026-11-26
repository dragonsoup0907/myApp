package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Member;

public record MemberResponse(Long id, String employeeNo, String name, String email, String team, boolean isAdmin) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getEmployeeNo(), member.getName(),
                member.getEmail(), member.getTeam().name(), member.isAdmin());
    }
}