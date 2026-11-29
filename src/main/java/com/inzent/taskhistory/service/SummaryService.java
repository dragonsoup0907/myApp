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

// 요약 탭: 요약 화면 데이터, 주간보고, 차주 계획 (보고서 글자는 화면에서 만든다)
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
    private final SubtaskRepository subtaskRepository;

    // 요약 화면: 카드마다 만든 데이터를 모아서 한 번에 돌려준다 (카드 계산은 아래 카드별 메서드)
    @Transactional(readOnly = true) // 조회만 하므로 변경 감지를 하지 않아 가볍다
    public SummaryResponse summary(Long spaceId, Member loginMember) {
        // 스페이스 멤버만 볼 수 있다 (아래 카드 메서드들은 다시 확인하지 않는다)
        spaceAccess.requireMember(spaceId, loginMember);

        return new SummaryResponse(
                recentCard(spaceId),                          // 1. 맨 위 카드 4개
                statusCard(spaceId),                          // 2. 상태 개요
                activities(spaceId, null),                    // 3. 최근 활동 (처음 20건)
                workloadCard(spaceId),                        // 4. 팀 업무량
                weeklyCard(spaceId, loginMember.getId()),     // 5. 주간보고
                nextWeekCard(spaceId, loginMember.getId()));  // 6. 차주 계획
    }

    // 1. 맨 위 카드 4개: 지난 7일 동안 만든 업무 수, 수정된 업무 수, 완료된 업무 수, 앞으로 7일 안에 마감인 업무 수
    private SummaryResponse.Recent recentCard(Long spaceId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDateTime since = now.minusDays(DAYS);
        return new SummaryResponse.Recent(
                taskRepository.countBySpaceIdAndCreatedAtGreaterThanEqual(spaceId, since),
                taskRepository.countBySpaceIdAndUpdatedAtGreaterThanEqual(spaceId, since),
                taskHistoryRepository.countCompletedSince(spaceId, since),   // 완료로 바뀐 히스토리로 센다
                taskRepository.countDueBetween(spaceId, today, today.plusDays(DAYS)));
    }

    // 2. 상태 개요(도넛): 상태별 업무 수. group by 결과에는 0건인 상태가 없어서 없으면 0으로 넣는다
    private List<SummaryResponse.StatusItem> statusCard(Long spaceId) {
        Map<TaskStatus, Long> counts = new EnumMap<>(TaskStatus.class);
        for (StatusCount row : taskRepository.countByStatus(spaceId)) {
            counts.put(row.status(), row.count());
        }
        List<SummaryResponse.StatusItem> result = new ArrayList<>();
        for (TaskStatus status : TaskStatus.values()) {
            result.add(new SummaryResponse.StatusItem(status, counts.getOrDefault(status, 0L)));
        }
        return result;
    }

    // 3. 최근 활동: 히스토리 최신순 20건. beforeId가 있으면 그보다 오래된 20건 (더 불러오기)
    private List<ActivityResponse> activities(Long spaceId, Long beforeId) {
        List<ActivityResponse> result = new ArrayList<>();
        for (TaskHistory history : taskHistoryRepository.findRecent(spaceId, beforeId, PageRequest.of(0, ACTIVITY_SIZE))) {
            result.add(ActivityResponse.from(history));
        }
        return result;
    }

    // 3. 최근 활동 더 불러오기 (스크롤해서 끝에 닿으면)
    @Transactional(readOnly = true)
    public List<ActivityResponse> moreActivities(Long spaceId, Member loginMember, Long beforeId) {
        spaceAccess.requireMember(spaceId, loginMember); // 스페이스 멤버인지 확인
        return activities(spaceId, beforeId);  // 다음 20개 이력 조회
    }

    // 4. 팀 업무량: 담당자별 미완료 업무 건수와 비율 (순서는 쿼리에서 많은 순, 같으면 이름순)
    private List<SummaryResponse.WorkloadItem> workloadCard(Long spaceId) {
        List<AssigneeCount> rows = taskRepository.countOpenByAssignee(spaceId);

        // 비율을 구하려고 전체 미완료 업무 수를 더한다 (업무가 없으면 아래 반복이 돌지 않아 0으로 나누지 않는다)
        long total = 0;
        for (AssigneeCount row : rows) {
            total += row.count();
        }

        // 나간 담당자는 "(나감)" 표시
        Set<Long> current = spaceAccess.memberIds(spaceId);
        List<SummaryResponse.WorkloadItem> result = new ArrayList<>();
        for (AssigneeCount row : rows) {
            int percent = (int) Math.round(row.count() * 100.0 / total);
            result.add(new SummaryResponse.WorkloadItem(row.name(), !current.contains(row.id()), row.count(), percent));
        }
        return result;
    }

    // 5. 주간보고 카드: 이번 주 내 주간보고의 업무 제목만 (전체는 [주간보고 작성]을 누르면 report로 따로 부른다)
    private SummaryResponse.Weekly weeklyCard(Long spaceId, Long memberId) {
        WeeklyReportResponse report = buildReport(spaceId, memberId, null);
        List<String> titles = new ArrayList<>();
        for (WeeklyReportResponse.Item item : report.tasks()) {
            titles.add(item.title());
        }
        return new SummaryResponse.Weekly(report.weekStart(), report.weekEnd(), titles);
    }

    // 5. 내 주간보고 데이터 (주간보고 창). weekStart는 보고할 주의 월요일, 없으면 이번 주
    @Transactional(readOnly = true)
    public WeeklyReportResponse report(Long spaceId, Member loginMember, LocalDate weekStart) {
        spaceAccess.requireMember(spaceId, loginMember);
        return buildReport(spaceId, loginMember.getId(), weekStart);
    }

    /**
     * 주간보고 만들기 (요약 카드와 주간보고 창이 같이 쓴다. 멤버 확인은 부르는 쪽에서 한다)
     * 보고서에 넣는 것
     * 1) 그 주에 완료한 내 업무 + 그 업무의 완료한 하위 작업
     * 2) 아직 완료 안 된 내 업무 + 그 주에 완료된 하위 작업 (누가 했든)
     * 3) 남의 업무 + 그 안에서 그 주에 내가 완료한 하위 작업
     */
    private WeeklyReportResponse buildReport(Long spaceId, Long memberId, LocalDate weekStart) {
        // 보고할 주: 월요일 0시 ~ 다음 월요일 0시 전. 월요일이 아니거나 아직 오지 않은 주는 안 된다
        LocalDate thisMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (weekStart == null) {
            weekStart = thisMonday;
        }
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY || weekStart.isAfter(thisMonday)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED);
        }
        LocalDateTime from = weekStart.atStartOfDay();
        LocalDateTime to = weekStart.plusDays(7).atStartOfDay();

        // 보고서 줄: 업무 번호 → 업무 제목, 그 아래 적을 하위 작업 제목들. 넣은 순서대로 보고서에 나온다
        Map<Long, String> taskTitles = new LinkedHashMap<>();
        Map<Long, List<String>> subtaskTitles = new HashMap<>();

        // 1. 그 주에 완료한 내 업무 (완료한 순서대로)
        for (TaskTitle row : taskHistoryRepository.findMyCompletedBetween(spaceId, memberId, from, to)) {
            taskTitles.put(row.taskId(), row.title());
            subtaskTitles.put(row.taskId(), new ArrayList<>());
        }
        Set<Long> completedTaskIds = new HashSet<>(taskTitles.keySet());

        //    그 업무들의 완료한 하위 작업 (누가 했든)
        if (!completedTaskIds.isEmpty()) {
            for (Subtask subtask : subtaskRepository.findDoneByTaskIds(completedTaskIds)) {
                subtaskTitles.get(subtask.getTask().getId()).add(subtask.getTitle());
            }
        }

        // 2, 3. 그 주에 완료된 하위 작업 (완료한 순서대로): 내 업무 안의 것은 누가 했든, 남의 업무 안의 것은 내가 한 것만
        for (Subtask subtask : subtaskRepository.findDoneBetween(spaceId, memberId, from, to)) {
            Task task = subtask.getTask();
            // 1번 업무의 하위 작업은 위에서 이미 넣었다
            if (completedTaskIds.contains(task.getId())) {
                continue;
            }
            // 업무 줄이 아직 없으면 만든다
            if (!taskTitles.containsKey(task.getId())) {
                taskTitles.put(task.getId(), task.getTitle());
                subtaskTitles.put(task.getId(), new ArrayList<>());
            }
            subtaskTitles.get(task.getId()).add(subtask.getTitle());
        }

        List<WeeklyReportResponse.Item> items = new ArrayList<>();
        for (Long taskId : taskTitles.keySet()) {
            items.add(new WeeklyReportResponse.Item(taskTitles.get(taskId), subtaskTitles.get(taskId)));
        }
        return new WeeklyReportResponse(weekStart, weekStart.plusDays(6), items);
    }

    // 6. 차주 계획 카드: 다음 주 내 계획의 업무 제목만 (전체는 [차주 계획 작성]을 누르면 nextWeekPlan으로 따로 부른다)
    private SummaryResponse.NextWeek nextWeekCard(Long spaceId, Long memberId) {
        NextWeekPlanResponse plan = buildNextWeekPlan(spaceId, memberId);
        List<String> titles = new ArrayList<>();
        for (NextWeekPlanResponse.Item item : plan.tasks()) {
            titles.add(item.title());
        }
        return new SummaryResponse.NextWeek(plan.weekStart(), plan.weekEnd(), titles);
    }

    // 6. 내 차주 계획 데이터 (차주 계획 창)
    @Transactional(readOnly = true)
    public NextWeekPlanResponse nextWeekPlan(Long spaceId, Member loginMember) {
        spaceAccess.requireMember(spaceId, loginMember);
        return buildNextWeekPlan(spaceId, loginMember.getId());
    }

    /**
     * 차주 계획 만들기 (요약 카드와 차주 계획 창이 같이 쓴다. 멤버 확인은 부르는 쪽에서 한다)
     * 다음 주(다음 월요일 ~ 그 주 일요일)가 마감인, 아직 완료 안 된 업무를 모은다
     * 1) 내 업무 + 그 업무의 남은 하위 작업 (누가 맡았든)
     * 2) 남의 업무 + 그 안에서 내가 맡은 남은 하위 작업
     */
    private NextWeekPlanResponse buildNextWeekPlan(Long spaceId, Long memberId) {
        LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);

        // 계획 줄: 업무 번호 → 업무 제목, 그 아래 적을 하위 작업 제목들. 넣은 순서대로 계획에 나온다
        Map<Long, String> taskTitles = new LinkedHashMap<>();
        Map<Long, List<String>> subtaskTitles = new HashMap<>();

        // 1. 내 업무 (마감일 빠른 순)
        for (Task task : taskRepository.findOpenDueBetween(spaceId, memberId, weekStart, weekEnd)) {
            taskTitles.put(task.getId(), task.getTitle());
            subtaskTitles.put(task.getId(), new ArrayList<>());
        }
        //    그 업무들의 남은 하위 작업
        if (!taskTitles.isEmpty()) {
            for (Subtask subtask : subtaskRepository.findOpenByTaskIds(taskTitles.keySet())) {
                subtaskTitles.get(subtask.getTask().getId()).add(subtask.getTitle());
            }
        }

        // 2. 남의 업무 안에서 내가 맡은 남은 하위 작업 (마감일 빠른 순)
        for (Subtask subtask : subtaskRepository.findOpenInOthersTasks(spaceId, memberId, weekStart, weekEnd)) {
            Task task = subtask.getTask();
            // 업무 줄이 아직 없으면 만든다
            if (!taskTitles.containsKey(task.getId())) {
                taskTitles.put(task.getId(), task.getTitle());
                subtaskTitles.put(task.getId(), new ArrayList<>());
            }
            subtaskTitles.get(task.getId()).add(subtask.getTitle());
        }

        List<NextWeekPlanResponse.Item> items = new ArrayList<>();
        for (Long taskId : taskTitles.keySet()) {
            items.add(new NextWeekPlanResponse.Item(taskTitles.get(taskId), subtaskTitles.get(taskId)));
        }
        return new NextWeekPlanResponse(weekStart, weekEnd, items);
    }
}
