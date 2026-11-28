package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.common.PageResponse;
import com.inzent.taskhistory.domain.*;
import com.inzent.taskhistory.dto.request.TaskCreateRequest;
import com.inzent.taskhistory.dto.request.TaskSearchCondition;
import com.inzent.taskhistory.dto.request.TaskUpdateRequest;
import com.inzent.taskhistory.dto.response.MyTaskResponse;
import com.inzent.taskhistory.dto.response.TaskDetailResponse;
import com.inzent.taskhistory.dto.response.TaskListResponse;
import com.inzent.taskhistory.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {

    private final SpaceAccess spaceAccess;
    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final SubtaskRepository subtaskRepository;
    private final EpicRepository epicRepository;
    private final MemberRepository memberRepository;
    private final DeletionLogRepository deletionLogRepository;

    // 업무 등록 (하위 작업을 함께 등록할 수 있다)
    @Transactional
    public Long create(Long spaceId, Member loginMember, TaskCreateRequest request) {
        // 마감일은 오늘 이후만 (오늘 포함)
        if (request.dueDate().isBefore(LocalDate.now())) {
            throw new BusinessException(ErrorCode.INVALID_DUE_DATE);
        }
        Space space = spaceAccess.requireMember(spaceId, loginMember);
        Epic epic = findEpicInSpace(request.epicId(), spaceId);
        Member writer = findMember(loginMember.getId());

        // 담당자를 고르지 않으면 작성자
        Member assignee = writer;
        if (request.assigneeId() != null) {
            assignee = spaceAccess.requireCurrentMember(spaceId, request.assigneeId());
        }

        // 업무 등록 + 등록 히스토리
        Task task = taskRepository.save(new Task(space, epic, writer, assignee, request.title(),
                request.content(), request.importance(), request.dueDate()));
        taskHistoryRepository.save(TaskHistory.created(task, writer));

        // 하위 작업 등록 (담당자를 고르지 않으면 작성자)
        int subtaskCount = 0;
        if (request.subtasks() != null) {
            for (TaskCreateRequest.SubtaskItem item : request.subtasks()) {
                Member subtaskAssignee = writer;
                if (item.assigneeId() != null) {
                    subtaskAssignee = spaceAccess.requireCurrentMember(spaceId, item.assigneeId());
                }
                subtaskRepository.save(new Subtask(task, subtaskAssignee, item.title(), null));
                taskHistoryRepository.save(TaskHistory.updated(task, writer, HistoryField.SUBTASK_ADD,
                        null, item.title(), null));
                subtaskCount++;
            }
        }

        // 하위 작업이 있으면 진행도 0%부터 (등록 시점이라 히스토리는 남기지 않는다)
        if (subtaskCount > 0) {
            task.applySubtaskChange(SubtaskChange.ADDED, subtaskCount, 0);
        }
        return task.getId();
    }

    // 업무 상세
    @Transactional(readOnly = true)
    public TaskDetailResponse getDetail(Long taskId, Member loginMember) {
        Task task = findTask(taskId);
        spaceAccess.requireMember(task.getSpace().getId(), loginMember);
        return toDetail(task);
    }

    // 업무 수정 (멤버 누구나)
    @Transactional
    public TaskDetailResponse update(Long taskId, Member loginMember, TaskUpdateRequest request) {
        Task task = findTask(taskId);
        Long spaceId = task.getSpace().getId();
        spaceAccess.requireMember(spaceId, loginMember);

        // 화면이 본 뒤에 다른 사람이 먼저 바꿨으면 저장하지 않는다
        if (request.version() != task.getVersion()) {
            throw new BusinessException(ErrorCode.TASK_CONFLICT);
        }

        // 바꿀 에픽·담당자 확인 (같은 스페이스, 현재 멤버)
        Epic epic = null;
        if (request.epicId() != null) {
            epic = findEpicInSpace(request.epicId(), spaceId);
        }
        Member assignee = null;
        if (request.assigneeId() != null) {
            assignee = spaceAccess.requireCurrentMember(spaceId, request.assigneeId());
        }

        // 바뀐 항목마다 히스토리
        int total = (int) subtaskRepository.countByTaskId(taskId);
        int done = (int) subtaskRepository.countByTaskIdAndDone(taskId, true);
        List<FieldChange> changes = task.update(request.title(), request.content(), request.importance(),
                request.dueDate(), request.status(), epic, assignee, request.reason(), total, done);
        saveHistories(task, findMember(loginMember.getId()), changes, request.reason());

        // 버전·수정일을 반영한 값을 돌려주기 위해 먼저 DB에 쓴다
        taskRepository.flush();
        return toDetail(task);
    }

    // 업무 삭제: 상태와 상관없이 영구 삭제, 삭제 기록을 남긴다
    @Transactional
    public void delete(Long taskId, Member loginMember) {
        Task task = findTask(taskId);
        spaceAccess.requireMember(task.getSpace().getId(), loginMember);
        Member actor = findMember(loginMember.getId());

        // 누가 지웠는지 남기고, FK 때문에 하위 작업 → 히스토리 → 업무 순서로 지운다
        deletionLogRepository.save(DeletionLog.task(task, actor));
        subtaskRepository.deleteByTaskId(taskId);
        taskHistoryRepository.deleteByTaskId(taskId);
        taskRepository.delete(task);

        log.info("업무 삭제: taskId={}, spaceId={}, title={}, memberId={}",
                taskId, task.getSpace().getId(), task.getTitle(), actor.getId());
    }

    // 업무 목록 (스페이스 안)
    @Transactional(readOnly = true)
    public PageResponse<TaskListResponse> list(Long spaceId, Member loginMember, TaskSearchCondition condition,
                                               Pageable pageable) {
        spaceAccess.requireMember(spaceId, loginMember);

        // 검색어는 검색 종류에 따라 제목, 작성자, 담당자 중 한 곳에만 넣는다. 검색어가 없으면 모두 null
        String title = null;
        String writerName = null;
        String assigneeName = null;
        String keyword = condition.keyword();
        if (keyword != null && !keyword.isBlank()) {
            if ("WRITER".equals(condition.searchType())) {
                writerName = keyword;
            } else if ("ASSIGNEE".equals(condition.searchType())) {
                assigneeName = keyword;
            } else {
                title = keyword;
            }
        }

        // 내 업무만 보기
        Long mineId = null;
        if (Boolean.TRUE.equals(condition.mine())) {
            mineId = loginMember.getId();
        }

        // 검색 후 페이지네이션
        Page<Task> tasks = taskRepository.search(spaceId, condition.status(), condition.importance(),
                condition.epicId(), title, writerName, assigneeName, mineId, pageable);

        // 하위 작업 건수를 한 번에 센다
        Map<Long, Long> totals = new HashMap<>();
        Map<Long, Long> dones = new HashMap<>();
        countSubtasks(tasks.getContent(), totals, dones);

        // 응답 DTO로 변환 (D-day는 오늘 날짜 기준으로 계산)
        Set<Long> memberIds = spaceAccess.memberIds(spaceId);
        LocalDate today = LocalDate.now();
        List<TaskListResponse> content = new ArrayList<>();
        for (Task task : tasks.getContent()) {
            content.add(TaskListResponse.of(task, today, memberIds,
                    dones.getOrDefault(task.getId(), 0L), totals.getOrDefault(task.getId(), 0L)));
        }
        return PageResponse.of(content, tasks);
    }

    // 내 업무: 내가 멤버인 모든 스페이스에서 내가 담당자이거나 하위 작업을 맡은 업무
    @Transactional(readOnly = true)
    public PageResponse<MyTaskResponse> mine(Member loginMember, boolean includeDone, Pageable pageable) {
        Page<Task> tasks = taskRepository.findMine(loginMember.getId(), includeDone, pageable);
        LocalDate today = LocalDate.now();
        List<MyTaskResponse> content = new ArrayList<>();
        for (Task task : tasks.getContent()) {
            content.add(MyTaskResponse.of(task, loginMember.getId(), today));
        }
        return PageResponse.of(content, tasks);
    }

    // 바뀐 항목마다 히스토리 한 건. 진행도는 하위 작업·상태로 자동 계산되는 값이라 남기지 않는다
    void saveHistories(Task task, Member actor, List<FieldChange> changes, String reason) {
        for (FieldChange change : changes) {
            if (change.field() == HistoryField.PROGRESS) {
                continue;
            }
            taskHistoryRepository.save(TaskHistory.updated(task, actor, change.field(),
                    change.beforeValue(), change.afterValue(), reason));
        }
    }

    // 업무 조회 (하위 작업 서비스에서도 쓴다). 없으면 TASK_NOT_FOUND
    Task findTask(Long taskId) {
        Task task = taskRepository.findDetailById(taskId).orElse(null);
        if (task == null) {
            throw new BusinessException(ErrorCode.TASK_NOT_FOUND);
        }
        return task;
    }

    // 업무 + 하위 작업 + 히스토리 (하위 작업 서비스에서도 쓴다)
    TaskDetailResponse toDetail(Task task) {
        List<Subtask> subtasks = subtaskRepository.findByTaskId(task.getId());
        List<TaskHistory> histories = taskHistoryRepository.findByTaskId(task.getId());
        Set<Long> memberIds = spaceAccess.memberIds(task.getSpace().getId());
        return TaskDetailResponse.of(task, subtasks, histories, memberIds, LocalDate.now());
    }

    // 업무들의 하위 작업 전체 수, 완료 수 (보드에서도 쓴다)
    void countSubtasks(List<Task> tasks, Map<Long, Long> totals, Map<Long, Long> dones) {
        List<Long> taskIds = new ArrayList<>();
        for (Task task : tasks) {
            taskIds.add(task.getId());
        }
        if (taskIds.isEmpty()) {
            return;
        }
        for (IdCount row : subtaskRepository.countByTaskIds(taskIds)) {
            totals.put(row.id(), row.count());
        }
        for (IdCount row : subtaskRepository.countDoneByTaskIds(taskIds)) {
            dones.put(row.id(), row.count());
        }
    }

    // 회원 조회 (하위 작업 서비스에서도 쓴다)
    Member findMember(Long memberId) {
        Member member = memberRepository.findById(memberId).orElse(null);
        // 없는 회원인 경우
        if (member == null) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return member;
    }

    // 같은 스페이스의 에픽만 고를 수 있다
    private Epic findEpicInSpace(Long epicId, Long spaceId) {
        Epic epic = epicRepository.findWithSpaceById(epicId).orElse(null);
        if (epic == null || !epic.getSpace().getId().equals(spaceId)) {
            throw new BusinessException(ErrorCode.EPIC_NOT_FOUND);
        }
        return epic;
    }
}
