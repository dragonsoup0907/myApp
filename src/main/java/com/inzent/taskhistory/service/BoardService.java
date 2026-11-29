package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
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
    // 마감 임박 = D-3 이내
    private static final long SOON_DAYS = 3;

    private final SpaceAccess spaceAccess;
    private final TaskRepository taskRepository;
    private final TaskService taskService;

    // 보드: 칸 3개(대기중 → 진행중 → 완료), 칸 안은 중요도 → 마감일 → 최근 수정 순
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public BoardResponse board(Long spaceId, Member loginMember, BoardSearchCondition condition) {
        spaceAccess.requireMember(spaceId, loginMember);
        LocalDate today = LocalDate.now();

        // 마감일 필터: 마감 임박은 오늘~3일 뒤, 지연은 어제까지
        LocalDate dueFrom = null;
        LocalDate dueTo = null;
        if ("SOON".equals(condition.due())) {
            dueFrom = today;
            dueTo = today.plusDays(SOON_DAYS);
        } else if ("DELAY".equals(condition.due())) {
            dueTo = today.minusDays(1);
        } else if (condition.due() != null && !condition.due().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }

        // 검색어가 비어 있으면 조건에서 뺀다
        String title = condition.keyword();
        if (title != null && title.isBlank()) {
            title = null;
        }
        Long mineId = Boolean.TRUE.equals(condition.mine()) ? loginMember.getId() : null;

        List<Task> tasks = taskRepository.findForBoard(spaceId, LocalDateTime.now().minusDays(DONE_DAYS),
                condition.importance(), condition.epicId(), title, mineId, dueFrom, dueTo);

        // 칸 안 정렬: 중요도(상→하), 마감일(빠른 순), 수정일(최신 순)
        // DB에서 중요도를 문자열로 정렬하면 HIGH, LOW, MEDIUM 순이 돼서 enum 순서로 자바에서 정렬한다
        tasks.sort(Comparator.comparing(Task::getImportance)
                .thenComparing(Task::getDueDate)
                .thenComparing(Task::getUpdatedAt, Comparator.reverseOrder()));

        // 하위 작업 건수, 현재 멤버를 한 번에 조회
        Map<Long, Long> totals = new HashMap<>();
        Map<Long, Long> dones = new HashMap<>();
        taskService.countSubtasks(tasks, totals, dones);
        Set<Long> memberIds = spaceAccess.memberIds(spaceId);

        // 상태별로 칸에 나눠 담는다
        Map<TaskStatus, List<BoardResponse.Card>> cards = new EnumMap<>(TaskStatus.class);
        for (TaskStatus status : TaskStatus.values()) {
            cards.put(status, new ArrayList<>());
        }
        for (Task task : tasks) {
            cards.get(task.getStatus()).add(BoardResponse.Card.of(task, dones.getOrDefault(task.getId(), 0L),
                    totals.getOrDefault(task.getId(), 0L), memberIds, today));
        }

        List<BoardResponse.Column> columns = new ArrayList<>();
        for (TaskStatus status : TaskStatus.values()) {
            columns.add(new BoardResponse.Column(status, cards.get(status)));
        }
        return new BoardResponse(columns);
    }
}
