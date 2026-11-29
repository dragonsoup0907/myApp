package com.inzent.taskhistory.service;

import com.inzent.taskhistory.domain.Member;
import com.inzent.taskhistory.domain.Task;
import com.inzent.taskhistory.domain.TaskStatus;
import com.inzent.taskhistory.dto.request.BoardSearchCondition;
import com.inzent.taskhistory.dto.response.BoardResponse;
import com.inzent.taskhistory.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BoardService {

    // 완료 칸은 최근 14일 안에 수정된 업무만 보여 준다
    private static final long DONE_DAYS = 14;

    private final SpaceAccess spaceAccess;
    private final TaskRepository taskRepository;
    private final TaskService taskService;

    // 보드: 칸 3개(대기중 → 진행중 → 완료), 칸 안은 마감일 → 중요도 → 최근 수정 순
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public BoardResponse board(Long spaceId, Member loginMember, BoardSearchCondition condition) {
        spaceAccess.requireMember(spaceId, loginMember);
        LocalDate today = LocalDate.now();

        // 검색어가 비어 있으면 조건에서 뺀다
        String title = condition.keyword();
        if (title != null && title.isBlank()) {
            title = null;
        }
        Long mineId = Boolean.TRUE.equals(condition.mine()) ? loginMember.getId() : null;

        List<Task> tasks = taskRepository.findForBoard(spaceId, LocalDateTime.now().minusDays(DONE_DAYS),
                condition.importance(), condition.epicId(), title, mineId);

        // 칸 안 정렬: 마감일(빠른 순), 중요도(상→하), 수정일(최신 순)
        // DB에서 중요도를 문자열로 정렬하면 HIGH, LOW, MEDIUM 순이 돼서 enum 순서로 자바에서 정렬한다
        tasks.sort(
                Comparator.comparing(Task::getDueDate)
                .thenComparing(Task::getImportance)
                .thenComparing(Task::getUpdatedAt, Comparator.reverseOrder()));

        // 하위 작업 건수, 현재 멤버를 한 번에 조회
        Map<Long, Long> totals = new HashMap<>();
        Map<Long, Long> dones = new HashMap<>();
        taskService.countSubtasks(tasks, totals, dones);
        Set<Long> memberIds = spaceAccess.memberIds(spaceId);

        // 진행 상태별(대기중, 진행중, 완료) 칸. 업무가 없는 칸도 보여야 해서 세 칸을 미리 만든다
        Map<TaskStatus, List<BoardResponse.Card>> columns = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            columns.put(status, new ArrayList<>());
        }

        // 조회한 업무를 카드로 만들어 자기 상태 칸에 담는다 (정렬한 순서 그대로)
        for (Task task : tasks) {
            columns.get(task.getStatus()).add(BoardResponse.Card.of(task, dones.getOrDefault(task.getId(), 0L),
                    totals.getOrDefault(task.getId(), 0L), memberIds, today));
        }
        return new BoardResponse(columns);
    }
}
