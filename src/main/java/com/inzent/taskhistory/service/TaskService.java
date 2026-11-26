package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.*;
import com.inzent.taskhistory.dto.*;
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
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final MemberRepository memberRepository;

    // 업무 등록: 작성자와 팀은 로그인한 사용자, 등록 기록을 같은 트랜잭션으로 남긴다
    @Transactional
    public Long create(Long memberId, TaskCreateRequest request) {
        // 마감일은 오늘 이후만 (오늘 포함)
        if (request.dueDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ErrorCode.INVALID_DUE_DATE);
        }
        Member writer = findMember(memberId);

        Task task = taskRepository.save(new Task(writer, request.title(), request.content(),
                request.importance(), request.dueDate()));
        taskHistoryRepository.save(TaskHistory.created(task, writer));
        return task.getId();
    }

    // API-12 업무 상세: 같은 팀만, 관리자는 전체 (TSK-03, COM-03)
    @Transactional(readOnly = true)
    public TaskDetailResponse getDetail(Long taskId, Member loginMember) {
        Task task = findTask(taskId);
        if (!loginMember.isAdmin() && task.getTeam() != loginMember.getTeam()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return toDetail(task);
    }

    // 업무 수정: 작성자와 관리자만, 바뀐 항목마다 히스토리
    @Transactional
    public TaskDetailResponse update(Long taskId, Member loginMember, TaskUpdateRequest request) {
        Task task = findTask(taskId);
        if (!loginMember.isAdmin() && !task.getWriter().getId().equals(loginMember.getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        Member actor = findMember(loginMember.getId());

        List<FieldChange> changes = task.update(request.title(), request.content(), request.importance(),
                request.dueDate(), request.progress(), request.status(), request.reason());
        for (FieldChange change : changes) {
            taskHistoryRepository.save(TaskHistory.updated(task, actor, change.field(),
                    change.beforeValue(), change.afterValue(), request.reason()));
        }
        return toDetail(task);
    }

    // 업무 삭제: 소프트 삭제 + 삭제 기록을 같은 트랜잭션으로
    @Transactional
    public void delete(Long taskId, Member loginMember) {
        Task task = findTask(taskId);
        boolean isWriter = task.getWriter().getId().equals(loginMember.getId());
        if (!loginMember.isAdmin() && !isWriter) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        task.delete(loginMember.isAdmin(), LocalDateTime.now());
        taskHistoryRepository.save(TaskHistory.deleted(task, findMember(loginMember.getId())));
    }

    // 삭제된 업무는 없는 것과 같다 (404)
    private Task findTask(Long taskId) {
        return taskRepository.findWithWriterById(taskId)
                .filter(task -> !task.isDeleted())
                .orElseThrow(() -> new BusinessException(ErrorCode.TASK_NOT_FOUND));
    }

    // 히스토리 조회 쿼리가 실행되기 전에 변경 내용이 DB에 반영되어 수정일·새 히스토리가 함께 나온다
    private TaskDetailResponse toDetail(Task task) {
        List<TaskHistory> histories = taskHistoryRepository.findVisibleByTaskId(task.getId());
        return TaskDetailResponse.of(task, histories, LocalDate.now());
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }

    // API-11 업무 목록: 회원은 같은 팀만, 관리자는 전체 (TSK-01, COM-03)
    @Transactional(readOnly = true)
    public PageResponse<TaskListResponse> list(Member loginMember, TaskSearchCondition condition, Pageable pageable) {
        Team team = loginMember.isAdmin() ? null : loginMember.getTeam();
        Page<Task> tasks = taskRepository.search(condition, team, pageable);

        LocalDate today = LocalDate.now();
        return PageResponse.of(tasks.map(task -> TaskListResponse.from(task, today)));
    }
}