package com.inzent.taskhistory.dto.response;

import com.inzent.taskhistory.domain.Member;

import java.util.Collection;

// 작성자·담당자 표시용. left가 true면 스페이스에서 나간 사람 ("(나감)" 표시)
public record PersonResponse(Long id, String name, boolean left) {

    // memberIds는 스페이스의 현재 멤버 id 목록
    public static PersonResponse of(Member member, Collection<Long> memberIds) {
        return new PersonResponse(member.getId(), member.getName(), !memberIds.contains(member.getId()));
    }
}
