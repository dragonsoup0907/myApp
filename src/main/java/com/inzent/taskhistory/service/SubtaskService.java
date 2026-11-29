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

    // 하위 작업 상세 조회
    @Transactional(readOnly = true)
    public SubtaskDetailResponse getDetail(Long taskId, Long subtaskId, Member loginMember) {
        // 스페이스의 멤버인지 확인
        Task task = taskService.findTask(taskId);
        spaceAccess.requireMember(task.getSpace().getId(), loginMember);

        // 하위업무 조회
        Subtask subtask = findSubtask(subtaskId, taskId);
        return SubtaskDetailResponse.of(subtask, task, spaceAccess.memberIds(task.getSpace().getId()));
    }

    // 하위 작업 추가
    @Transactional
    public TaskDetailResponse add(Long taskId, Member loginMember, SubtaskCreateRequest request) {
        // 상위 업무 조회
        Task task = taskService.findTask(taskId);
        Long spaceId = task.getSpace().getId();

        // 그 업무가 있는 스페이스의 멤버인지 확인
        spaceAccess.requireMember(spaceId, loginMember);
        Member actor = taskService.findMember(loginMember.getId());
        
        // 담당자 처리 
        Member assignee = actor;
        // 담당자 없으면 작성자로 지정
        if (request.assigneeId() != null) { 
            assignee = spaceAccess.requireCurrentMember(spaceId, request.assigneeId());
        }
        
        // 하위작업 저장
        subtaskRepository.save(new Subtask(task, assignee, request.title()));
        
        // 업무이력 저장
        taskHistoryRepository.save(TaskHistory.updated(task, actor, HistoryField.SUBTASK_ADD,
                null, request.title(), null));

        // 진행도 다시 계산
        return recalculate(task, actor, SubtaskChange.ADDED);
    }

    // 하위 작업 수정
    @Transactional
    public TaskDetailResponse update(Long taskId, Long subtaskId, Member loginMember, SubtaskUpdateRequest request) {
        // 상위 업무 조회
        Task task = taskService.findTask(taskId);
        Long spaceId = task.getSpace().getId();

        // 그 스페이스의 멤버인지 확인
        spaceAccess.requireMember(spaceId, loginMember);
        Member actor = taskService.findMember(loginMember.getId());

        // 하위작업 데이터 조회
        Subtask subtask = findSubtask(subtaskId, taskId);

        // 제목·내용 수정은 히스토리에 남기지 않는다
        if (request.title() != null) {
            subtask.rename(request.title());
        }
        if (request.content() != null) {
            subtask.changeContent(request.content());
        }

        // 담당자 변경된 경우
        if (request.assigneeId() != null && !request.assigneeId().equals(subtask.getAssignee().getId())) {
            // 하위작업 당담장 권한 확인
            Member assignee = spaceAccess.requireCurrentMember(spaceId, request.assigneeId());
            // 이전 업무이력
            String before = subtask.getTitle() + " (" + subtask.getAssignee().getName() + ")";
            // 하위업무 담당자 수정
            subtask.assign(assignee);
            // 업무이력에 저장
            taskHistoryRepository.save(TaskHistory.updated(task, actor, HistoryField.SUBTASK_ASSIGNEE,
                    before, subtask.getTitle() + " (" + assignee.getName() + ")", null));
        }

        // 완료 체크·해제가 실제로 바뀌었을 때만 진행도를 다시 계산
        if (request.done() != null && subtask.check(request.done(), LocalDateTime.now())) {
            HistoryField field = request.done() ? HistoryField.SUBTASK_DONE : HistoryField.SUBTASK_UNDONE; // 완료여부
            taskHistoryRepository.save(TaskHistory.updated(task, actor, field, null, subtask.getTitle(), null)); // 업무 이력에 추가
            return recalculate(task, actor, request.done() ? SubtaskChange.DONE : SubtaskChange.UNDONE); // 진행도 재계산
        }
        
        // 업무 상세 조회
        return taskService.toDetail(task);
    }

    // 하위 작업 삭제 (실제 삭제, 히스토리에 제목을 남긴다)
    @Transactional
    public TaskDetailResponse delete(Long taskId, Long subtaskId, Member loginMember) {
        // 상위업무 조회
        Task task = taskService.findTask(taskId);

        // 스페이스 멤버인지 확인
        spaceAccess.requireMember(task.getSpace().getId(), loginMember);

        // 하위업무 조회
        Subtask subtask = findSubtask(subtaskId, taskId);

        // 업무이력에 하위업무 삭제 이력 추가
        taskHistoryRepository.save(TaskHistory.updated(task, loginMember, HistoryField.SUBTASK_DELETE,
                subtask.getTitle(), null, null));
        
        // 하위업무 삭제
        subtaskRepository.delete(subtask);
        
        // 업무 진행도 재계산
        return recalculate(task, loginMember, SubtaskChange.DELETED);
    }

    // 업무 상태 변경시 하위업무 상태 변경 및 업무 이력 추가
    private TaskDetailResponse recalculate(Task task, Member actor, SubtaskChange change) {
        int total = (int) subtaskRepository.countByTaskId(task.getId()); // 업무의 전체 하위업무 수
        int done = (int) subtaskRepository.countByTaskIdAndDone(task.getId(), true); // 완료처리된 하위업무 수

        // 하위 업무 상태 변경 확인
        List<FieldChange> changes = task.applySubtaskChange(change, total, done);

        // 상태 변경 히스토리 저장
        taskService.saveHistories(task, actor, changes, null);

        // DB에 저장
        taskRepository.flush();
        
        // 업무 상세 조회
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
