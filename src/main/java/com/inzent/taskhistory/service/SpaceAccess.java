package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Space;
import com.inzent.taskhistory.repository.MemberRepository;
import com.inzent.taskhistory.repository.SpaceMemberRepository;
import com.inzent.taskhistory.repository.SpaceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

// 스페이스 권한 검사. 멤버·주인 확인을 서비스마다 따로 쓰지 않고 여기서만 한다
// 서비스에서만 쓰고, RootConfig가 service 패키지를 읽기 때문에 여기에 둔다
@Component
@RequiredArgsConstructor
public class SpaceAccess {

    private final SpaceRepository spaceRepository;
    private final SpaceMemberRepository spaceMemberRepository;
    private final MemberRepository memberRepository;

    // 멤버 확인
    public Space requireMember(Long spaceId, Member member) {
        Space space = spaceRepository.findWithOwnerById(spaceId).orElse(null);
        // 없는 스페이인 경우 404
        if (space == null) {
            throw new BusinessException(ErrorCode.SPACE_NOT_FOUND);
        }
        // 멤버가 아니면 403
        if (!spaceMemberRepository.existsBySpaceIdAndMemberId(spaceId, member.getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return space;
    }

    // 주인이 아니면 403
    public Space requireOwner(Long spaceId, Member member) {
        Space space = requireMember(spaceId, member);
        if (!space.isOwner(member.getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return space;
    }

    // 주인 넘길수 있는지 확인
    public Member requireCurrentMember(Long spaceId, Long memberId) {
        // 현재 멤버인지 확인
        if (!spaceMemberRepository.existsBySpaceIdAndMemberId(spaceId, memberId)) {
            throw new BusinessException(ErrorCode.NOT_SPACE_MEMBER);
        }
        return memberRepository.findById(memberId).orElse(null);
    }

    // 현재 멤버 id 목록. 작성자·담당자의 "(나감)" 표시에 씀
    public Set<Long> memberIds(Long spaceId) {
        return new HashSet<>(spaceMemberRepository.findMemberIdsBySpaceId(spaceId));
    }
}
