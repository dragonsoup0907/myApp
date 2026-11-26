package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskHistory;
import com.inzent.taskhistory.dto.TaskCreateRequest;
import com.inzent.taskhistory.repository.MemberRepository;
import com.inzent.taskhistory.repository.TaskHistoryRepository;
import com.inzent.taskhistory.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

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

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }
}