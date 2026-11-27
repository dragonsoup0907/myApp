package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.*;
import com.inzent.taskhistory.dto.request.*;
import com.inzent.taskhistory.dto.response.*;
import com.inzent.taskhistory.repository.MemberRepository;
import com.inzent.taskhistory.repository.TaskHistoryRepository;
import com.inzent.taskhistory.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final MemberRepository memberRepository;

    // 업무 등록
    @Transactional
    public Long create(Long memberId, TaskCreateRequest request) {
        // 마감일은 오늘 이후만 (오늘 포함)
        if (request.dueDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ErrorCode.INVALID_DUE_DATE);
        }
        Member writer = findMember(memberId);
        
        // 업무 등록
        Task task = taskRepository.save(new Task(writer, request.title(), request.content(),
                request.importance(), request.dueDate()));
        
        // 이력 등록
        taskHistoryRepository.save(TaskHistory.created(task, writer));
        return task.getId();
    }

    // 업무 상세
    @Transactional(readOnly = true)
    public TaskDetailResponse getDetail(Long taskId, Member loginMember) {
        Task task = findTask(taskId);

        // 같은 팀인지, 관리자인지 확인
        if (!loginMember.isAdmin() && task.getTeam() != loginMember.getTeam()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 업무 + 히스토리 조회
        return toDetail(task);
    }

    // 업무 수정
    @Transactional
    public TaskDetailResponse update(Long taskId, Member loginMember, TaskUpdateRequest request) {
        Task task = findTask(taskId);

        // 작성자인지, 관리자인지 확인
        if (!loginMember.isAdmin() && !task.getWriter().getId().equals(loginMember.getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 작성자 조회
        Member actor = findMember(loginMember.getId());

        // 바뀐 항목마다 history update
        List<FieldChange> changes = task.update(request.title(), request.content(), request.importance(),
                request.dueDate(), request.progress(), request.status(), request.reason());
        for (FieldChange change : changes) {
            taskHistoryRepository.save(TaskHistory.updated(task, actor, change.field(),
                    change.beforeValue(), change.afterValue(), request.reason()));
        }
        return toDetail(task);
    }

    // 업무 삭제 (소프트 삭제)
    @Transactional
    public void delete(Long taskId, Member loginMember) {
        // 업무 조회
        Task task = findTask(taskId);

        // 관리자인지이거나 작성자인지 확인
        boolean isWriter = task.getWriter().getId().equals(loginMember.getId());

        if (!loginMember.isAdmin() && !isWriter) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        
        // 업무 삭제
        task.delete(loginMember.isAdmin(), LocalDateTime.now());

        // 히스토리에 삭제 이력 추가
        taskHistoryRepository.save(TaskHistory.deleted(task, findMember(loginMember.getId())));
    }

    // 업무 상세 조회
    private Task findTask(Long taskId) {
        Task task = taskRepository.findWithWriterById(taskId).orElse(null);
        
        // 없음 또는 삭제 처리 된 경우
        if (task == null || task.isDeleted()) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        
        return task;
    }

    // 업무 + 히스토리 조회
    private TaskDetailResponse toDetail(Task task) {
        // 업무 히스토리 조회
        List<TaskHistory> histories = taskHistoryRepository.findVisibleByTaskId(task.getId());

        // 변환 업무+히스토리
        return TaskDetailResponse.of(task, histories, LocalDate.now());
    }
    
    // 회원 조회
    private Member findMember(Long memberId) {
        Member member = memberRepository.findById(memberId).orElse(null);
        // 없는 회원인 경우
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return member;
    }

    // 업무 목록
    @Transactional(readOnly = true)
    public PageResponse<TaskListResponse> list(Member loginMember, TaskSearchCondition condition, Pageable pageable) {
        // 관리자는 전체 팀(null), 일반 회원은 자기 팀만
        Team team = null;
        if (!loginMember.isAdmin()) {
            team = loginMember.getTeam();
        }

        // 검색어는 검색 종류에 따라 제목 또는 작성자 이름 중 한 곳에만 넣는다. 검색어가 없으면 둘 다 null
        String title = null;
        String writerName = null;
        String keyword = condition.keyword();
        if (keyword != null && !keyword.isBlank()) {
            if ("WRITER".equals(condition.searchType())) {
                writerName = keyword;
            } else {
                title = keyword;
            }
        }

        // 검색 후 페이지네이션
        Page<Task> tasks = taskRepository.search(team, condition.status(), condition.importance(),
                title, writerName, pageable);

        // 응답 DTO로 변환 (D-day는 오늘 날짜 기준으로 계산)
        LocalDate today = LocalDate.now();
        List<TaskListResponse> content = new ArrayList<>();
        for (Task task : tasks.getContent()) {
            content.add(TaskListResponse.from(task, today));
        }
        return PageResponse.of(content, tasks);
    }
}