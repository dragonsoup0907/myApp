package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.*;
import com.inzent.taskhistory.dto.response.WeeklyReportResponse;
import com.inzent.taskhistory.repository.SubtaskRepository;
import com.inzent.taskhistory.repository.TaskHistoryRepository;
import com.inzent.taskhistory.repository.TaskRepository;
import com.inzent.taskhistory.repository.TaskTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

// 주간보고: 그 주에 완료한 업무와 완료한 하위 작업을 모은다 (글자는 화면에서 만든다)
@Service
@RequiredArgsConstructor
public class WeeklyReportService {

    private final SpaceAccess spaceAccess;
    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final SubtaskRepository subtaskRepository;

    /**
     * 내 주간보고 데이터. weekStart는 월요일(없으면 이번 주)
     * 1) 내가 담당자인 업무 중 그 주에 마지막으로 완료된 업무 + 그 업무의 완료한 하위 작업
     * 2) 남의 업무 안에서 그 주에 완료한 내 하위 작업 + 그 업무 제목
     */
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public WeeklyReportResponse report(Long spaceId, Member loginMember, LocalDate weekStart) {
        spaceAccess.requireMember(spaceId, loginMember);

        // 주 범위: 월요일 00:00 ~ 다음 월요일 00:00. 월요일이 아니거나 미래 주면 안 된다
        LocalDate thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (weekStart == null) {
            weekStart = thisMonday;
        }
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY || weekStart.isAfter(thisMonday)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }
        LocalDateTime from = weekStart.atStartOfDay();
        LocalDateTime to = weekStart.plusDays(7).atStartOfDay();
        List<Line> lines = new ArrayList<>();

        // 1. 그 주에 완료된 내 담당 업무 (지금도 완료 상태인 것만)
        Map<Long, LocalDateTime> completedAt = new HashMap<>();
        for (TaskTime row : taskHistoryRepository.findLastCompletedBetween(spaceId, from, to)) {
            completedAt.put(row.taskId(), row.time());
        }
        Map<Long, Task> doneTasks = new HashMap<>();
        if (!completedAt.isEmpty()) {
            for (Task task : taskRepository.findWithAssigneeByIdIn(completedAt.keySet())) {
                if (task.getStatus() == TaskStatus.DONE
                        && task.getAssignee().getId().equals(loginMember.getId())) {
                    doneTasks.put(task.getId(), task);
                }
            }
        }

        // 그 업무들의 완료한 하위 작업 제목 (담당자 상관없이)
        Map<Long, List<String>> doneSubtaskTitles = new HashMap<>();
        if (!doneTasks.isEmpty()) {
            for (Subtask subtask : subtaskRepository.findDoneByTaskIds(doneTasks.keySet())) {
                doneSubtaskTitles.computeIfAbsent(subtask.getTask().getId(), id -> new ArrayList<>())
                        .add(subtask.getTitle());
            }
        }
        for (Task task : doneTasks.values()) {
            lines.add(new Line(completedAt.get(task.getId()), new WeeklyReportResponse.Item(task.getTitle(),
                    doneSubtaskTitles.getOrDefault(task.getId(), new ArrayList<>()))));
        }

        // 2. 남의 업무 안에서 그 주에 완료한 내 하위 작업: 업무별로 묶는다
        Map<Long, List<Subtask>> groups = new LinkedHashMap<>();
        for (Subtask subtask : subtaskRepository.findDoneBetween(spaceId, loginMember.getId(), from, to)) {
            // 내가 담당자인 업무의 하위 작업은 1번(업무 완료)에서만 다룬다
            if (subtask.getTask().getAssignee().getId().equals(loginMember.getId())) {
                continue;
            }
            groups.computeIfAbsent(subtask.getTask().getId(), id -> new ArrayList<>()).add(subtask);
        }
        for (List<Subtask> group : groups.values()) {
            Task task = group.get(0).getTask();
            LocalDateTime last = null;
            List<String> titles = new ArrayList<>();
            for (Subtask subtask : group) {
                titles.add(subtask.getTitle());
                if (last == null || subtask.getDoneAt().isAfter(last)) {
                    last = subtask.getDoneAt();
                }
            }
            lines.add(new Line(last, new WeeklyReportResponse.Item(task.getTitle(), titles)));
        }

        // 완료 시각 오래된 순 (먼저 끝낸 일이 위)
        lines.sort(Comparator.comparing(Line::completedAt));
        List<WeeklyReportResponse.Item> items = new ArrayList<>();
        for (Line line : lines) {
            items.add(line.item());
        }
        return new WeeklyReportResponse(weekStart, weekStart.plusDays(6), items);
    }

    // 정렬용: 보고서 한 줄과 그 줄의 완료 시각 (시각은 응답에 보내지 않는다)
    private record Line(LocalDateTime completedAt, WeeklyReportResponse.Item item) {
    }
}
