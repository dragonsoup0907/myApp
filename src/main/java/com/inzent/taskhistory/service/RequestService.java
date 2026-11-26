package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;
import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.RequestIdResponse;
import com.inzent.taskhistory.dto.RoleRequestCreateRequest;
import com.inzent.taskhistory.dto.RoleRequestResponse;
import com.inzent.taskhistory.dto.TeamRequestCreateRequest;
import com.inzent.taskhistory.repository.MemberRepository;
import com.inzent.taskhistory.repository.RequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestService {

    private final RequestRepository requestRepository;
    private final MemberRepository memberRepository;

    // 관리자 권한 요청: 관리자가 아니면 부여, 관리자면 해제 요청
    @Transactional
    public RoleRequestResponse requestRole(Long memberId, RoleRequestCreateRequest request) {
        Member member = findMember(memberId);
        if (requestRepository.existsByRequesterIdAndTypeInAndStatus(memberId,
                List.of(RequestType.ROLE_GRANT, RequestType.ROLE_REVOKE), RequestStatus.PENDING)) {
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_PENDING);
        }
        RequestType type = member.isAdmin() ? RequestType.ROLE_REVOKE : RequestType.ROLE_GRANT;

        Request saved = requestRepository.save(Request.role(member, type, request.reason()));
        return new RoleRequestResponse(saved.getId(), saved.getType());
    }

    // 팀 변경 요청: 현재 팀과 같으면 불가, 대기 중인 팀 변경 요청이 있으면 불가
    @Transactional
    public RequestIdResponse requestTeamChange(Long memberId, TeamRequestCreateRequest request) {
        Member member = findMember(memberId);
        Team team = Team.from(request.team());
        if (team == member.getTeam()) {
            throw new BusinessException(ErrorCode.SAME_TEAM);
        }
        if (requestRepository.existsByRequesterIdAndTypeInAndStatus(memberId,
                List.of(RequestType.TEAM_CHANGE), RequestStatus.PENDING)) {
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_PENDING);
        }

        Request saved = requestRepository.save(Request.teamChange(member, team, request.reason()));
        return new RequestIdResponse(saved.getId());
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }
}