package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Member;

public record LoginResponse(Long id, String employeeNo, String name, String team, boolean isAdmin) {

    public static LoginResponse from(Member member) {
        return new LoginResponse(member.getId(), member.getEmployeeNo(), member.getName(),
                member.getTeam().name(), member.isAdmin());
    }
}