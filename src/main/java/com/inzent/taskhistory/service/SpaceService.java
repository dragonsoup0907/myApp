package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.EmailNormalizer;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Space;
import com.inzent.taskhistory.domain.SpaceMember;
import com.inzent.taskhistory.dto.response.SpaceListResponse;
import com.inzent.taskhistory.dto.response.SpaceMemberResponse;
import com.inzent.taskhistory.dto.response.SpaceResponse;
import com.inzent.taskhistory.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SpaceService {

    private final SpaceAccess spaceAccess;
    private final SpaceRepository spaceRepository;
    private final SpaceMemberRepository spaceMemberRepository;
    private final MemberRepository memberRepository;
    private final EpicRepository epicRepository;
    private final TaskRepository taskRepository;
    private final SubtaskRepository subtaskRepository;
    private final TaskHistoryRepository taskHistoryRepository;

    // 내 스페이스 목록
    @Transactional(readOnly = true)
    public List<SpaceListResponse> list(Member loginMember) {
        List<Space> spaces = spaceRepository.findByMemberId(loginMember.getId());

        // 스페이스별 멤버 수를 한 번에 센다
        List<Long> spaceIds = new ArrayList<>();
        for (Space space : spaces) {
            spaceIds.add(space.getId());
        }
        Map<Long, Long> memberCounts = new HashMap<>();
        if (!spaceIds.isEmpty()) {
            for (IdCount row : spaceMemberRepository.countBySpaceIds(spaceIds)) {
                memberCounts.put(row.id(), row.count());
            }
        }

        List<SpaceListResponse> result = new ArrayList<>();
        for (Space space : spaces) {
            result.add(SpaceListResponse.of(space, memberCounts.getOrDefault(space.getId(), 0L), loginMember.getId()));
        }
        return result;
    }

    // 스페이스 만들기: 만든 사람이 주인이자 첫 멤버. 에픽은 업무를 등록할 때 선택창에서 만든다
    @Transactional
    public Long create(Member loginMember, String name) {
        Member owner = findMember(loginMember.getId());
        Space space = spaceRepository.save(new Space(name, owner));
        spaceMemberRepository.save(new SpaceMember(space, owner));
        return space.getId();
    }

    // 스페이스 정보 (화면 머리, 삭제 경고창 건수)
    @Transactional(readOnly = true)
    public SpaceResponse get(Long spaceId, Member loginMember) {
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        return SpaceResponse.of(space, loginMember.getId(), epicRepository.countBySpaceId(spaceId),
                taskRepository.countBySpaceId(spaceId), subtaskRepository.countBySpaceId(spaceId));
    }

    // 이름 변경 (주인)
    @Transactional
    public void rename(Long spaceId, Member loginMember, String name) {
        Space space = spaceAccess.requireOwner(spaceId, loginMember);
        space.rename(name);
    }

 
    // 스페이스 삭제
    @Transactional
    public void delete(Long spaceId, Member loginMember) {
        // 주인인지 확인
        Space space = spaceAccess.requireOwner(spaceId, loginMember);

        subtaskRepository.deleteBySpaceId(spaceId); // 하위업무삭제
        taskHistoryRepository.deleteBySpaceId(spaceId); // 업무이력삭제
        taskRepository.deleteBySpaceId(spaceId); // 업무삭제
        epicRepository.deleteBySpaceId(spaceId); // 에픽삭제
        spaceMemberRepository.deleteBySpaceId(spaceId); // 스페이스멤버 삭제
        spaceRepository.delete(space); // 스페이스 삭제
    }

    // 스페이스 멤버 목록 조회
    @Transactional(readOnly = true)
    public List<SpaceMemberResponse> members(Long spaceId, Member loginMember) {
        // 멤버인지 확인
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        
        // 스페이스 멤버 목록 조회
        List<SpaceMemberResponse> result = new ArrayList<>();
        for (SpaceMember spaceMember : spaceMemberRepository.findWithMemberBySpaceId(spaceId)) {
            result.add(SpaceMemberResponse.of(spaceMember, space));
        }
        return result;
    }

    // 이메일로 초대 (주인). 수락 절차 없이 바로 멤버가 된다
    @Transactional
    public SpaceMemberResponse invite(Long spaceId, Member loginMember, String email) {
        // 요청한 사람이 주인인지 확인
        Space space = spaceAccess.requireOwner(spaceId, loginMember);
        
        // 초대한 사람이 회원인지 확인
        Member member = memberRepository.findByEmail(EmailNormalizer.normalize(email)).orElse(null);
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }

        // 초대한 사람이 이미 멤버인지 확인
        if (spaceMemberRepository.existsBySpaceIdAndMemberId(spaceId, member.getId())) {
            throw new BusinessException(ErrorCode.ALREADY_SPACE_MEMBER);
        }
        return SpaceMemberResponse.of(spaceMemberRepository.save(new SpaceMember(space, member)), space);
    }

    // 내보내기 (주인)
    @Transactional
    public void kick(Long spaceId, Long memberId, Member loginMember) {
        // 스페이스 주인인지 확인
        Space space = spaceAccess.requireOwner(spaceId, loginMember);

        // 주인은 내보낼 수 없음
        if (space.isOwner(memberId)) {
            throw new BusinessException(ErrorCode.OWNER_CANNOT_LEAVE);
        }
        
        // 내보내기
        spaceMemberRepository.delete(findSpaceMember(spaceId, memberId));
    }

    // 스스로 나가기. 주인은 주인을 넘긴 뒤에만
    @Transactional
    public void leave(Long spaceId, Member loginMember) {
        // 멤버인지 확인
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        
        // 주인은 못떠남
        if (space.isOwner(loginMember.getId())) {
            throw new BusinessException(ErrorCode.OWNER_CANNOT_LEAVE);
        }
        
        // 삭제
        spaceMemberRepository.delete(findSpaceMember(spaceId, loginMember.getId()));
    }

    // 주인 넘기기 (주인). 멤버에게만 넘길 수 있다
    @Transactional
    public void changeOwner(Long spaceId, Member loginMember, Long newOwnerId) {
        // 요청자가 주인인지 확인
        Space space = spaceAccess.requireOwner(spaceId, loginMember);
        
        // 주인을 받을 수 있는 대상인지 확인
        Member newOwner = spaceAccess.requireCurrentMember(spaceId, newOwnerId);
        
        // 주인 넘기기
        space.changeOwner(newOwner);
    }

    // 스페이스 멤버 한 명. 멤버가 아니면 NOT_SPACE_MEMBER
    private SpaceMember findSpaceMember(Long spaceId, Long memberId) {
        // 지정한 스페이스의 멤버가 맞는지 확인
        SpaceMember spaceMember = spaceMemberRepository.findBySpaceIdAndMemberId(spaceId, memberId).orElse(null);
        if (spaceMember == null) {
            throw new BusinessException(ErrorCode.NOT_SPACE_MEMBER);
        }
        return spaceMember;
    }

    // 회원 조회
    private Member findMember(Long memberId) {
        Member member = memberRepository.findById(memberId).orElse(null);
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return member;
    }
}
