package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.EmailNormalizer;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Epic;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Space;
import com.inzent.taskhistory.domain.SpaceMember;
import com.inzent.taskhistory.dto.response.SpaceListResponse;
import com.inzent.taskhistory.dto.response.SpaceMemberResponse;
import com.inzent.taskhistory.dto.response.SpaceResponse;
import com.inzent.taskhistory.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SpaceService {

    // 새 스페이스에 자동으로 만드는 에픽 (바로 업무를 등록할 수 있게)
    private static final String DEFAULT_EPIC_NAME = "기본";

    private final SpaceAccess spaceAccess;
    private final SpaceRepository spaceRepository;
    private final SpaceMemberRepository spaceMemberRepository;
    private final MemberRepository memberRepository;
    private final EpicRepository epicRepository;
    private final TaskRepository taskRepository;
    private final SubtaskRepository subtaskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final DeletionLogRepository deletionLogRepository;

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

    // 스페이스 만들기: 만든 사람이 주인이자 첫 멤버, 기본 에픽도 함께 만든다
    @Transactional
    public Long create(Member loginMember, String name) {
        Member owner = findMember(loginMember.getId());
        Space space = spaceRepository.save(new Space(name, owner));
        spaceMemberRepository.save(new SpaceMember(space, owner));
        epicRepository.save(new Epic(space, DEFAULT_EPIC_NAME, null));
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

    /**
     * 스페이스 영구 삭제 (주인). 스페이스에 속한 모든 것을 지운다
     * FK 때문에 삭제 기록 → 하위 작업 → 히스토리 → 업무 → 에픽 → 멤버 → 스페이스 순서로 지운다
     */
    @Transactional
    public void delete(Long spaceId, Member loginMember) {
        Space space = spaceAccess.requireOwner(spaceId, loginMember);
        String name = space.getName();

        deletionLogRepository.deleteBySpaceId(spaceId);
        subtaskRepository.deleteBySpaceId(spaceId);
        taskHistoryRepository.deleteBySpaceId(spaceId);
        taskRepository.deleteBySpaceId(spaceId);
        epicRepository.deleteBySpaceId(spaceId);
        spaceMemberRepository.deleteBySpaceId(spaceId);
        spaceRepository.delete(space);

        // 스페이스가 없어지므로 DB 기록 대신 서버 로그에만 남긴다
        log.info("스페이스 삭제: spaceId={}, name={}, memberId={}", spaceId, name, loginMember.getId());
    }

    // 멤버 목록
    @Transactional(readOnly = true)
    public List<SpaceMemberResponse> members(Long spaceId, Member loginMember) {
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        List<SpaceMemberResponse> result = new ArrayList<>();
        for (SpaceMember spaceMember : spaceMemberRepository.findWithMemberBySpaceId(spaceId)) {
            result.add(SpaceMemberResponse.of(spaceMember, space));
        }
        return result;
    }

    // 이메일로 초대 (주인). 수락 절차 없이 바로 멤버가 된다
    @Transactional
    public SpaceMemberResponse invite(Long spaceId, Member loginMember, String email) {
        Space space = spaceAccess.requireOwner(spaceId, loginMember);

        // 가입한 회원인지
        Member member = memberRepository.findByEmail(EmailNormalizer.normalize(email)).orElse(null);
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }

        // 이미 멤버인지
        if (spaceMemberRepository.existsBySpaceIdAndMemberId(spaceId, member.getId())) {
            throw new BusinessException(ErrorCode.ALREADY_SPACE_MEMBER);
        }
        return SpaceMemberResponse.of(spaceMemberRepository.save(new SpaceMember(space, member)), space);
    }

    // 내보내기 (주인). 그 사람이 쓴 업무·맡은 업무는 남는다
    @Transactional
    public void kick(Long spaceId, Long memberId, Member loginMember) {
        Space space = spaceAccess.requireOwner(spaceId, loginMember);

        // 주인은 내보낼 수 없다
        if (space.isOwner(memberId)) {
            throw new BusinessException(ErrorCode.OWNER_CANNOT_LEAVE);
        }
        spaceMemberRepository.delete(findSpaceMember(spaceId, memberId));
    }

    // 스스로 나가기. 주인은 주인을 넘긴 뒤에만
    @Transactional
    public void leave(Long spaceId, Member loginMember) {
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        if (space.isOwner(loginMember.getId())) {
            throw new BusinessException(ErrorCode.OWNER_CANNOT_LEAVE);
        }
        spaceMemberRepository.delete(findSpaceMember(spaceId, loginMember.getId()));
    }

    // 주인 넘기기 (주인). 멤버에게만 넘길 수 있다
    @Transactional
    public void changeOwner(Long spaceId, Member loginMember, Long newOwnerId) {
        Space space = spaceAccess.requireOwner(spaceId, loginMember);
        Member newOwner = spaceAccess.requireCurrentMember(spaceId, newOwnerId);
        space.changeOwner(newOwner);
    }

    // 스페이스 멤버 한 명. 멤버가 아니면 NOT_SPACE_MEMBER
    private SpaceMember findSpaceMember(Long spaceId, Long memberId) {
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
