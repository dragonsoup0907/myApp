package com.inzent.taskhistory.service;

import com.inzent.taskhistory.common.BusinessException;
import com.inzent.taskhistory.common.ErrorCode;
import com.inzent.taskhistory.domain.*;
import com.inzent.taskhistory.dto.response.ActivityResponse;
import com.inzent.taskhistory.dto.response.NextWeekPlanResponse;
import com.inzent.taskhistory.dto.response.SummaryResponse;
import com.inzent.taskhistory.dto.response.WeeklyReportResponse;
import com.inzent.taskhistory.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

// 요약 탭: 요약 화면 데이터와 주간보고
@Service
@RequiredArgsConstructor
public class SummaryService {

    // 맨 위 카드의 기간 (지난 7일, 다음 7일)
    private static final int DAYS = 7;
    // 최근 활동 한 번에 보여 줄 개수
    private static final int ACTIVITY_SIZE = 20;

    private final SpaceAccess spaceAccess;
    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;
    private final MemberRepository memberRepository;
    private final SubtaskRepository subtaskRepository;

    // 요약 화면 데이터 한 번에
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public SummaryResponse summary(Long spaceId, Member loginMember) {
        // 스페이스 멤버만 조회 가능
        spaceAccess.requireMember(spaceId, loginMember);

        // 오늘부터 7일 뒤까지
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDateTime since = now.minusDays(DAYS);

        // 1. 맨 위 카드 4개 : 지난 7일 동안 만든 업무 수, 수정된 업무 수, 완료된 업무 수, 앞으로 7일 안에 마감인 업무 수
        SummaryResponse.Recent recent = new SummaryResponse.Recent(
                taskRepository.countBySpaceIdAndCreatedAtGreaterThanEqual(spaceId, since),
                taskRepository.countBySpaceIdAndUpdatedAtGreaterThanEqual(spaceId, since),
                taskHistoryRepository.countCompletedSince(spaceId, since),
                taskRepository.countDueBetween(spaceId, today, today.plusDays(DAYS)));

        // 2. 상태 개요: 상태별 업무 수
        Map<TaskStatus, Long> statusMap = new EnumMap<>(TaskStatus.class);
        for (StatusCount row : taskRepository.countByStatus(spaceId)) {
            statusMap.put(row.status(), row.count());
        }
        List<SummaryResponse.StatusItem> statusCounts = new ArrayList<>();
        for (TaskStatus status : TaskStatus.values()) {
            statusCounts.add(new SummaryResponse.StatusItem(status, statusMap.getOrDefault(status, 0L)));
        }

        // 3. 주간 보고카드
        WeeklyReportResponse weekly = buildReport(spaceId, loginMember.getId(), null);
        List<String> titles = new ArrayList<>();
        for (WeeklyReportResponse.Item item : weekly.tasks()) {
            titles.add(item.title());
        }

        // 4. 차주 계획 카드
        NextWeekPlanResponse plan = buildNextWeekPlan(spaceId, loginMember.getId());
        List<String> planTitles = new ArrayList<>();
        for (NextWeekPlanResponse.Item item : plan.tasks()) {
            planTitles.add(item.title());
        }

        // 5. 팀 업무량(담당자별 미완료 업무 비율)
        // 6. 최근 활동
        return new SummaryResponse(recent, statusCounts, workload(spaceId),
                activities(spaceId, null),
                new SummaryResponse.Weekly(weekly.weekStart(), weekly.weekEnd(), titles),
                new SummaryResponse.NextWeek(plan.weekStart(), plan.weekEnd(), planTitles));
    }

    // 최근 활동 더 불러오기
    @Transactional(readOnly = true)
    public List<ActivityResponse> moreActivities(Long spaceId, Member loginMember, Long beforeId) {
        spaceAccess.requireMember(spaceId, loginMember); // 스페이스 멤버인지 확인
        return activities(spaceId, beforeId);  // 다음 20개 이력 조회
    }

    // 담당자별 미완료 업무 건수와 비율, 많은 순
    private List<SummaryResponse.WorkloadItem> workload(Long spaceId) {
        List<IdCount> rows = taskRepository.countOpenByAssignee(spaceId);
        long total = 0;
        List<Long> memberIds = new ArrayList<>();
        for (IdCount row : rows) {
            total += row.count();
            memberIds.add(row.id());
        }

        // 이름은 한 번에 조회
        Map<Long, String> names = new HashMap<>();
        for (Member member : memberRepository.findAllById(memberIds)) {
            names.put(member.getId(), member.getName());
        }
        Set<Long> current = spaceAccess.memberIds(spaceId);

        List<SummaryResponse.WorkloadItem> result = new ArrayList<>();
        for (IdCount row : rows) {
            int percent = (int) Math.round(row.count() * 100.0 / total);
            result.add(new SummaryResponse.WorkloadItem(names.get(row.id()),
                    !current.contains(row.id()), row.count(), percent));
        }
        result.sort(Comparator.comparingLong(SummaryResponse.WorkloadItem::count).reversed()
                .thenComparing(SummaryResponse.WorkloadItem::name));
        return result;
    }

    // 최근 활동: beforeId가 있으면 그보다 오래된 것 20개 더 불러오기
    private List<ActivityResponse> activities(Long spaceId, Long beforeId) {
        List<ActivityResponse> result = new ArrayList<>();
        for (TaskHistory history : taskHistoryRepository.findRecent(spaceId, beforeId, PageRequest.of(0, ACTIVITY_SIZE))) {
            result.add(ActivityResponse.from(history));
        }
        return result;
    }

    // 주간보고: 그 주에 완료한 업무와 완료한 하위 작업을 모은다 (글자는 화면에서 만든다)
    /**
     * 내 주간보고 데이터. weekStart는 월요일(없으면 이번 주)
     * 1) 내가 담당자인 업무 중 그 주에 마지막으로 완료된 업무 + 그 업무의 완료한 하위 작업
     * 2) 아직 완료 안 된 내 업무에서 그 주에 완료한 하위 작업 (담당자 상관없이) + 그 업무 제목
     * 3) 남의 업무 안에서 그 주에 완료한 내 하위 작업 + 그 업무 제목
     */
    @Transactional(readOnly = true)
    public WeeklyReportResponse report(Long spaceId, Member loginMember, LocalDate weekStart) {
        spaceAccess.requireMember(spaceId, loginMember);
        return buildReport(spaceId, loginMember.getId(), weekStart);
    }

    // 주간보고 계산 (멤버 확인은 부르는 쪽에서 이미 했다)
    private WeeklyReportResponse buildReport(Long spaceId, Long memberId, LocalDate weekStart) {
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
                        && task.getAssignee().getId().equals(memberId)) {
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

        // 2. 1번에 없는 업무에서 그 주에 완료한 하위 작업: 업무별로 묶는다
        //    (아직 완료 안 된 내 업무는 하위 작업 담당자 상관없이, 남의 업무는 내가 맡은 하위 작업만)
        Map<Long, List<Subtask>> groups = new LinkedHashMap<>();
        for (Subtask subtask : subtaskRepository.findDoneBetween(spaceId, memberId, from, to)) {
            // 그 주에 완료된 내 업무는 1번에서 하위 작업까지 다뤘다
            if (doneTasks.containsKey(subtask.getTask().getId())) {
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

    // 차주 계획: 다음 주가 마감인 내 미완료 업무와 남은 하위 작업을 모은다 (글자는 화면에서 만든다)
    @Transactional(readOnly = true)
    public NextWeekPlanResponse nextWeekPlan(Long spaceId, Member loginMember) {
        spaceAccess.requireMember(spaceId, loginMember);
        return buildNextWeekPlan(spaceId, loginMember.getId());
    }

    /**
     * 차주 계획 계산 (멤버 확인은 부르는 쪽에서 이미 했다). 다음 주 = 다음 월요일 ~ 그 주 일요일
     * 1) 다음 주가 마감인 내 담당 미완료 업무 + 그 업무의 미완료 하위 작업 (담당자 상관없이)
     * 2) 다음 주가 마감인 남의 미완료 업무 안에서 내가 맡은 미완료 하위 작업 + 그 업무 제목
     */
    private NextWeekPlanResponse buildNextWeekPlan(Long spaceId, Long memberId) {
        LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        List<Task> tasks = new ArrayList<>();
        Map<Long, List<String>> subtaskTitles = new HashMap<>();

        // 1. 내 담당 업무와 그 업무의 미완료 하위 작업
        for (Task task : taskRepository.findOpenDueBetween(spaceId, memberId, weekStart, weekEnd)) {
            tasks.add(task);
            subtaskTitles.put(task.getId(), new ArrayList<>());
        }
        if (!tasks.isEmpty()) {
            for (Subtask subtask : subtaskRepository.findOpenByTaskIds(subtaskTitles.keySet())) {
                subtaskTitles.get(subtask.getTask().getId()).add(subtask.getTitle());
            }
        }

        // 2. 남의 업무 안에서 내가 맡은 미완료 하위 작업: 업무별로 묶는다
        for (Subtask subtask : subtaskRepository.findOpenInOthersTasks(spaceId, memberId, weekStart, weekEnd)) {
            Task task = subtask.getTask();
            if (!subtaskTitles.containsKey(task.getId())) {
                tasks.add(task);
                subtaskTitles.put(task.getId(), new ArrayList<>());
            }
            subtaskTitles.get(task.getId()).add(subtask.getTitle());
        }

        // 마감일 빠른 순 (급한 일이 위)
        tasks.sort(Comparator.comparing(Task::getDueDate).thenComparing(Task::getId));
        List<NextWeekPlanResponse.Item> items = new ArrayList<>();
        for (Task task : tasks) {
            items.add(new NextWeekPlanResponse.Item(task.getTitle(), subtaskTitles.get(task.getId())));
        }
        return new NextWeekPlanResponse(weekStart, weekEnd, items);
    }
}
