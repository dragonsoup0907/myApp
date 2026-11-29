package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.*;
import com.inzent.taskhistory.dto.request.SubtaskCreateRequest;
import com.inzent.taskhistory.dto.request.SubtaskUpdateRequest;
import com.inzent.taskhistory.dto.response.SubtaskDetailResponse;
import com.inzent.taskhistory.dto.response.TaskDetailResponse;
import com.inzent.taskhistory.repository.SubtaskRepository;
import com.inzent.taskhistory.repository.TaskHistoryRepository;
import com.inzent.taskhistory.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// 하위 작업 추가·수정·삭제. 바뀔 때마다 업무의 진행도·상태를 다시 맞추고 업무 상세를 돌려준다
@Service
@RequiredArgsConstructor
public class SubtaskService {

    private final TaskService taskService;
    private final SpaceAccess spaceAccess;
    private final SubtaskRepository subtaskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final TaskRepository taskRepository;

    // 하위 작업 상세: 상위 업무 정보와 함께
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public SubtaskDetailResponse getDetail(Long taskId, Long subtaskId, Member loginMember) {
        Task task = taskService.findTask(taskId);
        spaceAccess.requireMember(task.getSpace().getId(), loginMember);
        Subtask subtask = findSubtask(subtaskId, taskId);
        return SubtaskDetailResponse.of(subtask, task, spaceAccess.memberIds(task.getSpace().getId()));
    }

    // 하위 작업 추가. 담당자를 고르지 않으면 추가하는 사람
    @Transactional
    public TaskDetailResponse add(Long taskId, Member loginMember, SubtaskCreateRequest request) {
        Task task = taskService.findTask(taskId);
        Long spaceId = task.getSpace().getId();
        spaceAccess.requireMember(spaceId, loginMember);
        Member actor = taskService.findMember(loginMember.getId());

        Member assignee = actor;
        if (request.assigneeId() != null) {
            assignee = spaceAccess.requireCurrentMember(spaceId, request.assigneeId());
        }

        subtaskRepository.save(new Subtask(task, assignee, request.title(), request.content()));
        taskHistoryRepository.save(TaskHistory.updated(task, actor, HistoryField.SUBTASK_ADD,
                null, request.title(), null));
        return recalculate(task, actor, SubtaskChange.ADDED);
    }

    // 하위 작업 수정: 제목, 담당자, 완료 여부 중 보낸 것만
    @Transactional
    public TaskDetailResponse update(Long taskId, Long subtaskId, Member loginMember, SubtaskUpdateRequest request) {
        Task task = taskService.findTask(taskId);
        Long spaceId = task.getSpace().getId();
        spaceAccess.requireMember(spaceId, loginMember);
        Member actor = taskService.findMember(loginMember.getId());
        Subtask subtask = findSubtask(subtaskId, taskId);

        // 제목·내용 수정은 히스토리에 남기지 않는다
        if (request.title() != null) {
            subtask.rename(request.title());
        }
        if (request.content() != null) {
            subtask.changeContent(request.content());
        }

        // 담당자 변경: "API 설계 (홍길동)" → "API 설계 (김철수)"
        if (request.assigneeId() != null && !request.assigneeId().equals(subtask.getAssignee().getId())) {
            Member assignee = spaceAccess.requireCurrentMember(spaceId, request.assigneeId());
            String before = subtask.getTitle() + " (" + subtask.getAssignee().getName() + ")";
            subtask.assign(assignee);
            taskHistoryRepository.save(TaskHistory.updated(task, actor, HistoryField.SUBTASK_ASSIGNEE,
                    before, subtask.getTitle() + " (" + assignee.getName() + ")", null));
        }

        // 완료 체크·해제가 실제로 바뀌었을 때만 진행도를 다시 계산
        if (request.done() != null && subtask.check(request.done(), LocalDateTime.now())) {
            HistoryField field = request.done() ? HistoryField.SUBTASK_DONE : HistoryField.SUBTASK_UNDONE;
            taskHistoryRepository.save(TaskHistory.updated(task, actor, field, null, subtask.getTitle(), null));
            return recalculate(task, actor, request.done() ? SubtaskChange.DONE : SubtaskChange.UNDONE);
        }

        taskRepository.flush();
        return taskService.toDetail(task);
    }

    // 하위 작업 삭제 (실제 삭제, 히스토리에 제목을 남긴다)
    @Transactional
    public TaskDetailResponse delete(Long taskId, Long subtaskId, Member loginMember) {
        Task task = taskService.findTask(taskId);
        spaceAccess.requireMember(task.getSpace().getId(), loginMember);
        Member actor = taskService.findMember(loginMember.getId());
        Subtask subtask = findSubtask(subtaskId, taskId);

        taskHistoryRepository.save(TaskHistory.updated(task, actor, HistoryField.SUBTASK_DELETE,
                subtask.getTitle(), null, null));
        subtaskRepository.delete(subtask);
        return recalculate(task, actor, SubtaskChange.DELETED);
    }

    // 하위 작업 건수로 진행도·상태를 다시 맞추고, 바뀐 것은 히스토리로 남긴 뒤 상세를 돌려준다
    private TaskDetailResponse recalculate(Task task, Member actor, SubtaskChange change) {
        // 건수를 세기 전에 하위 작업 변경을 DB에 쓴다
        subtaskRepository.flush();
        int total = (int) subtaskRepository.countByTaskId(task.getId());
        int done = (int) subtaskRepository.countByTaskIdAndDone(task.getId(), true);

        List<FieldChange> changes = task.applySubtaskChange(change, total, done);
        taskService.saveHistories(task, actor, changes, null);

        // 버전·수정일을 반영한 값을 돌려주기 위해 먼저 DB에 쓴다
        taskRepository.flush();
        return taskService.toDetail(task);
    }

    // 하위 작업 조회. 다른 업무의 하위 작업 id면 SUBTASK_NOT_FOUND
    private Subtask findSubtask(Long subtaskId, Long taskId) {
        Subtask subtask = subtaskRepository.findByIdAndTaskId(subtaskId, taskId).orElse(null);
        if (subtask == null) {
            throw new BusinessException(ErrorCode.SUBTASK_NOT_FOUND);
        }
        return subtask;
    }
}
