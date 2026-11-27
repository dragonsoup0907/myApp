package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Request;
import com.inzent.taskhistory.domain.RequestStatus;
import com.inzent.taskhistory.domain.RequestType;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskHistory;
import com.inzent.taskhistory.domain.Team;
import com.inzent.taskhistory.dto.request.*;
import com.inzent.taskhistory.dto.response.*;
import com.inzent.taskhistory.repository.MemberRepository;
import com.inzent.taskhistory.repository.RequestRepository;
import com.inzent.taskhistory.repository.TaskHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestService {

    private final RequestRepository requestRepository;
    private final MemberRepository memberRepository;
    private final TaskHistoryRepository taskHistoryRepository;

    // 관리자 권한 요청: 관리자가 아니면 부여, 관리자면 해제 요청
    @Transactional
    public RoleRequestResponse requestRole(Long memberId, RoleRequestCreateRequest request) {
        Member member = findMember(memberId);

        // 대기중인 관리자 권한 요청이 있는 경우
        if (requestRepository.existsByRequesterIdAndTypeInAndStatus(memberId,
                List.of(RequestType.ROLE_GRANT, RequestType.ROLE_REVOKE), RequestStatus.PENDING)) {
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_PENDING);
        }

        // 관리자면 해제 관리자가 아니면 부여
        RequestType type = RequestType.ROLE_GRANT;
        if (member.isAdmin()) {
            type = RequestType.ROLE_REVOKE;
        }
        
        // 관리자 권한 요청 저장
        Request saved = requestRepository.save(Request.role(member, type, request.reason()));
        return new RoleRequestResponse(saved.getId(), saved.getType());
    }

    // 팀 변경 요청
    @Transactional
    public RequestIdResponse requestTeamChange(Long memberId, TeamRequestCreateRequest request) {
        Member member = findMember(memberId);
        Team team = Team.from(request.team());

        // 현재 팀과 같은 경우
        if (team == member.getTeam()) {
            throw new BusinessException(ErrorCode.SAME_TEAM);
        }

        // 대기중인 팀 변경 요청이 있는 경우
        if (requestRepository.existsByRequesterIdAndTypeInAndStatus(memberId,
                List.of(RequestType.TEAM_CHANGE), RequestStatus.PENDING)) {
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_PENDING);
        }

        // 팀 변경 요청 저장
        Request saved = requestRepository.save(Request.teamChange(member, team, request.reason()));
        return new RequestIdResponse(saved.getId());
    }

    // 히스토리 삭제 요청
    @Transactional
    public RequestIdResponse requestHistoryDelete(Long memberId, Long taskId, Long historyId,
                                                  HistoryDeleteRequestCreateRequest request) {
        // 업무의 히스토리 조회
        TaskHistory history = taskHistoryRepository.findById(historyId).orElse(null);

        // 히스토리가 없음 or 삭제처리되거나 히스토리 or 히스토리의 업무 id가 일치하지 않는 경우
        if (history == null || history.isHidden() || !history.getTask().getId().equals(taskId)) {
            throw new BusinessException(ErrorCode.HISTORY_NOT_FOUND);
        }

        Task task = history.getTask();
        // 이미 삭제 처리된 업무인 경우
        if (task.isDeleted()) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        
        // 작성자가 아닌 경우
        if (!task.getWriter().getId().equals(memberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        
        // 대기중 히스토리 삭제 요청이 있는 경우
        if (requestRepository.existsByHistoryIdAndStatus(historyId, RequestStatus.PENDING)) {
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_PENDING);
        }
        
        // 히스토리 삭제 요청
        Request saved = requestRepository.save(Request.historyDelete(findMember(memberId), history, request.reason()));
        return new RequestIdResponse(saved.getId());
    }

    // 내 요청 내역
    @Transactional(readOnly = true)
    public PageResponse<MyRequestResponse> myRequests(Long memberId, Pageable pageable) {
        Page<Request> requests = requestRepository.findMyRequests(memberId, pageable);
        List<MyRequestResponse> content = new ArrayList<>();
        for (Request request : requests.getContent()) {
            content.add(MyRequestResponse.from(request));
        }
        return PageResponse.of(content, requests);
    }

    // 요청 목록 (관리자)
    @Transactional(readOnly = true)
    public PageResponse<RequestListResponse> list(RequestSearchCondition condition, Pageable pageable) {
        Page<Request> requests = requestRepository.search(condition.status(), condition.type(), pageable);
        List<RequestListResponse> content = new ArrayList<>();
        for (Request request : requests.getContent()) {
            content.add(RequestListResponse.from(request));
        }
        return PageResponse.of(content, requests);
    }

    // 요청 상세 (관리자)
    @Transactional(readOnly = true)
    public RequestDetailResponse getDetail(Long requestId) {
        return RequestDetailResponse.from(findRequest(requestId));
    }

    // 요청 승인
    @Transactional
    public RequestDecisionResponse approve(Long requestId, Long adminId) {
        decide(requestId, RequestStatus.APPROVED, adminId, null);
        
        // 요청별 승인
        Request request = findRequest(requestId);
        Member requester = request.getRequester();
        switch (request.getType()) {
            case ROLE_GRANT -> requester.grantAdmin(); // 관리자 권한 부여
            case ROLE_REVOKE -> { // 관리자 권한 해제
                // 마지막 남은 관리자는 해제할 수 없다. 
                if (requester.isAdmin() && memberRepository.countByAdmin(true) <= 1) {
                    throw new BusinessException(ErrorCode.LAST_ADMIN);
                }
                requester.revokeAdmin();
            }
            case TEAM_CHANGE -> requester.changeTeam(request.getRequestedTeam()); // 팀 변경 요청
            case HISTORY_DELETE -> request.getHistory().hide(); // 히스토리 삭제 요청
        }
        return RequestDecisionResponse.from(request);
    }

    // 요청 거절
    @Transactional
    public RequestDecisionResponse reject(Long requestId, Long adminId, RejectRequest rejectRequest) {
        decide(requestId, RequestStatus.REJECTED, adminId, rejectRequest.rejectReason());
        return RequestDecisionResponse.from(findRequest(requestId));
    }

    // PENDING일 때만 요청 상태를 바꾼다.
    private void decide(Long requestId, RequestStatus status, Long adminId, String rejectReason) {
        // 관리자 조회
        Member admin = findMember(adminId);
        
        // PENDING 상태인 경우에만 상태를 바꿈
        int updated = requestRepository.decide(requestId, status, admin, LocalDateTime.now(),
                rejectReason, RequestStatus.PENDING);
        
        // 바뀐게 없는 경우
        if (updated == 0) {
            // 없는 요청id인 경우
            if (!requestRepository.existsById(requestId)) {
                throw new BusinessException(ErrorCode.REQUEST_NOT_FOUND);
            }
            // 이미 처리된 요청인 경우
            throw new BusinessException(ErrorCode.REQUEST_ALREADY_DECIDED);
        }
    }
    
    // 요청 조회
    private Request findRequest(Long requestId) {
        Request request = requestRepository.findDetailById(requestId).orElse(null);
        if (request == null) {
            throw new BusinessException(ErrorCode.REQUEST_NOT_FOUND);
        }
        return request;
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